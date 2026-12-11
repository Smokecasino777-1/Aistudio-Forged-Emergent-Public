const crypto = require('crypto');
const express = require('express');
const admin = require('firebase-admin');
const { onRequest } = require('firebase-functions/v2/https');
const { defineSecret } = require('firebase-functions/params');

admin.initializeApp();
const { enableFirebaseTelemetry } = require('@genkit-ai/firebase');
enableFirebaseTelemetry();
const db = admin.firestore();

// Firebase Functions v2 Secrets (never shipped in client APK)
const SUPABASE_URL_SECRET = defineSecret('SUPABASE_URL');
const SUPABASE_ANON_KEY_SECRET = defineSecret('SUPABASE_ANON_KEY');
const GEMINI_API_KEY_SECRET = defineSecret('GEMINI_API_KEY');
const OLLAMA_API_KEY_SECRET = defineSecret('OLLAMA_API_KEY');
const NVIDIA_API_KEY_SECRET = defineSecret('NVIDIA_API_KEY');
const HUGGINGFACE_API_KEY_SECRET = defineSecret('HUGGINGFACE_API_KEY');

function readSecret(secretParam, envName) {
  try {
    const val = secretParam.value();
    if (val && String(val).trim()) return String(val).trim();
  } catch {
    // Allow local test/emulator fallback when secret runtime isn't bound
  }
  return String(process.env[envName] || '').trim();
}

const GEMINI_API_BASE = 'https://generativelanguage.googleapis.com/v1beta';
const INTERACTIONS_API_BASE = `${GEMINI_API_BASE}/interactions`;
const NVIDIA_CHAT_COMPLETIONS_URL = 'https://integrate.api.nvidia.com/v1/chat/completions';
const OLLAMA_CHAT_URL = 'https://ollama.com/api/chat';

const NVIDIA_DEFAULT_MODEL = 'mistralai/mistral-large-4-1t-a52b';
const NVIDIA_VISION_MODEL = 'nvidia/nemotron-3.5-super-vl-120b-a12b';
const NVIDIA_ALLOWED_MODELS = new Set([
  'mistralai/mistral-large-4-1t-a52b',
  'nvidia/nemotron-3-ultra-550b-a55b',
  'nvidia/nemotron-3.5-super-vl-120b-a12b',
  'minimaxai/minimax-m3.1-flash',
  'poolside/laguna-xs-2.1',
]);

const OLLAMA_DEFAULT_MODEL = 'kimi-k3.1-pro';
const OLLAMA_ALLOWED_MODELS = new Set([
  'kimi-k3.1-pro',
  'glm-5.3',
  'deepseek-v4.1-flash',
]);

const ALLOWED_IMAGE_MIME_TYPES = new Set([
  'image/jpeg',
  'image/png',
  'image/webp',
]);

const ALLOWED_IMAGE_ASPECTS = new Set(['1:1', '16:9', '9:16', '4:3', '3:4']);

const ALLOWED_GOOGLE_DOWNLOAD_HOSTS = new Set([
  'generativelanguage.googleapis.com',
  'storage.googleapis.com',
]);

const GEMINI_IMAGE_MODELS = [
  'gemini-2.5-flash-image',
  'gemini-2.5-flash-image-preview',
  'gemini-2.0-flash-exp-image-generation',
];

const IMAGEN_MODELS = [
  'imagen-4.0-fast-generate-001',
  'imagen-4.0-generate-001',
  'imagen-3.0-generate-002',
];

const VEO_FAST_MODELS = [
  'veo-3.0-fast-generate-001',
  'veo-3.1-fast-generate-preview',
  'veo-2.0-generate-001',
];

const GEMINI_3D_DESIGN_MODELS = [
  'gemini-2.5-flash',
  'gemini-2.5-flash-lite',
  'gemini-2.0-flash',
];

const HF_TEXT_TO_3D_MODELS = [
  'openai/shap-e',
  'dylanebert/LGM-full',
];

function sleep(ms) {
  return new Promise((resolve) => setTimeout(resolve, ms));
}

function normalizeChatHistory(history) {
  if (!Array.isArray(history)) return [];
  return history
    .slice(-20)
    .map((h) => ({
      role: h?.role === 'model' || h?.role === 'assistant' ? 'assistant' : 'user',
      content: String(h?.text || h?.content || '').slice(0, 12000),
    }))
    .filter((h) => h.content.trim().length > 0);
}

function extractOpenAiContent(choiceMessage) {
  const raw = choiceMessage?.content;
  if (typeof raw === 'string') return raw.trim();
  if (Array.isArray(raw)) {
    return raw
      .map((part) => (typeof part === 'string' ? part : String(part?.text || '')))
      .join('')
      .trim();
  }
  return '';
}

function validateOptionalBase64Image(imageBase64, imageMimeType) {
  if (!imageBase64) return { ok: true, cleanBase64: '', mimeType: 'image/jpeg' };
  const cleanMime = String(imageMimeType || 'image/jpeg').trim().toLowerCase();
  if (!ALLOWED_IMAGE_MIME_TYPES.has(cleanMime)) {
    return { ok: false, error: 'Unsupported image MIME type' };
  }
  const cleanBase64 = String(imageBase64).replace(/\s+/g, '');
  if (cleanBase64.length > 12_000_000 || !/^[A-Za-z0-9+/=]+$/.test(cleanBase64)) {
    return { ok: false, error: 'Invalid reference image payload' };
  }
  return { ok: true, cleanBase64, mimeType: cleanMime };
}

async function fetchAllowlistedGoogleMedia(fileUri, geminiKey) {
  let parsedUrl;
  try {
    parsedUrl = new URL(fileUri);
  } catch {
    throw new Error('Invalid media file URI returned by upstream service');
  }
  if (parsedUrl.protocol !== 'https:' || !ALLOWED_GOOGLE_DOWNLOAD_HOSTS.has(parsedUrl.hostname)) {
    throw new Error('Blocked media download from untrusted host');
  }
  const headers = {};
  if (parsedUrl.hostname === 'generativelanguage.googleapis.com') {
    headers['x-goog-api-key'] = geminiKey;
  }
  const dlResp = await fetch(parsedUrl.toString(), { headers });
  if (!dlResp.ok) {
    throw new Error(`Failed to download generated media (HTTP ${dlResp.status})`);
  }
  const buf = Buffer.from(await dlResp.arrayBuffer());
  if (!buf.length) {
    throw new Error('Downloaded media payload was empty');
  }
  return buf;
}

// ───────── Binary STL Compiler & Geometry Helpers (Server-Side) ─────────

function isValidBinaryStl(buf) {
  if (!Buffer.isBuffer(buf) || buf.length < 84) return false;
  const triCount = buf.readUInt32LE(80);
  return triCount > 0 && triCount <= 2_000_000 && 84 + triCount * 50 === buf.length;
}

function parseAsciiStlToTriangles(text) {
  const triangles = [];
  const vertexRegex = /vertex\s+([-+]?\d*\.?\d+(?:[eE][-+]?\d+)?)\s+([-+]?\d*\.?\d+(?:[eE][-+]?\d+)?)\s+([-+]?\d*\.?\d+(?:[eE][-+]?\d+)?)/g;
  const verts = [];
  let match;
  while ((match = vertexRegex.exec(text)) !== null) {
    verts.push([parseFloat(match[1]), parseFloat(match[2]), parseFloat(match[3])]);
    if (verts.length === 3) {
      triangles.push([verts[0], verts[1], verts[2]]);
      verts.length = 0;
    }
  }
  return triangles;
}

function parseObjToTriangles(text) {
  const vertices = [];
  const triangles = [];
  const lines = text.split(/\r?\n/);
  for (const rawLine of lines) {
    const line = rawLine.trim();
    if (line.startsWith('v ')) {
      const parts = line.split(/\s+/);
      if (parts.length >= 4) {
        const x = parseFloat(parts[1]);
        const y = parseFloat(parts[2]);
        const z = parseFloat(parts[3]);
        if (Number.isFinite(x) && Number.isFinite(y) && Number.isFinite(z)) {
          vertices.push([x, y, z]);
        }
      }
    } else if (line.startsWith('f ')) {
      const parts = line.split(/\s+/).slice(1);
      const idxs = parts
        .map((p) => parseInt(p.split('/')[0], 10))
        .filter((idx) => Number.isFinite(idx) && idx !== 0)
        .map((idx) => (idx < 0 ? vertices.length + idx : idx - 1))
        .filter((idx) => idx >= 0 && idx < vertices.length);
      for (let i = 1; i + 1 < idxs.length; i++) {
        triangles.push([vertices[idxs[0]], vertices[idxs[i]], vertices[idxs[i + 1]]]);
      }
    }
  }
  return triangles;
}

function serializeTrianglesToBinaryStl(triangles, headerLabel = 'AiForge Binary STL') {
  const validTris = [];
  let minX = Infinity;
  let minY = Infinity;
  let minZ = Infinity;
  let maxX = -Infinity;
  let maxY = -Infinity;
  let maxZ = -Infinity;

  for (const [v1, v2, v3] of triangles) {
    if (!v1 || !v2 || !v3) continue;
    const ux = v2[0] - v1[0];
    const uy = v2[1] - v1[1];
    const uz = v2[2] - v1[2];
    const vx = v3[0] - v1[0];
    const vy = v3[1] - v1[1];
    const vz = v3[2] - v1[2];
    const nx = uy * vz - uz * vy;
    const ny = uz * vx - ux * vz;
    const nz = ux * vy - uy * vx;
    const len = Math.hypot(nx, ny, nz);
    if (!Number.isFinite(len) || len < 1e-7) continue;

    for (const v of [v1, v2, v3]) {
      if (v[0] < minX) minX = v[0];
      if (v[1] < minY) minY = v[1];
      if (v[2] < minZ) minZ = v[2];
      if (v[0] > maxX) maxX = v[0];
      if (v[1] > maxY) maxY = v[1];
      if (v[2] > maxZ) maxZ = v[2];
    }
    validTris.push({
      n: [nx / len, ny / len, nz / len],
      v1,
      v2,
      v3,
    });
  }

  // Ground cleanly onto print bed Z = 0
  const zShift = Number.isFinite(minZ) ? -minZ : 0;
  const buf = Buffer.alloc(84 + validTris.length * 50);
  const safeHeader = `AiForge Binary STL | ${String(headerLabel || 'Model').replace(/[^\x20-\x7E]/g, '')}`.slice(0, 80);
  buf.write(safeHeader, 0, 'ascii');
  buf.writeUInt32LE(validTris.length, 80);

  let offset = 84;
  for (const t of validTris) {
    buf.writeFloatLE(t.n[0], offset);
    buf.writeFloatLE(t.n[1], offset + 4);
    buf.writeFloatLE(t.n[2], offset + 8);

    buf.writeFloatLE(t.v1[0], offset + 12);
    buf.writeFloatLE(t.v1[1], offset + 16);
    buf.writeFloatLE(t.v1[2] + zShift, offset + 20);

    buf.writeFloatLE(t.v2[0], offset + 24);
    buf.writeFloatLE(t.v2[1], offset + 28);
    buf.writeFloatLE(t.v2[2] + zShift, offset + 32);

    buf.writeFloatLE(t.v3[0], offset + 36);
    buf.writeFloatLE(t.v3[1], offset + 40);
    buf.writeFloatLE(t.v3[2] + zShift, offset + 44);

    buf.writeUInt16LE(0, offset + 48);
    offset += 50;
  }

  const dx = Number.isFinite(maxX - minX) ? Math.max(0.1, maxX - minX) : 0;
  const dy = Number.isFinite(maxY - minY) ? Math.max(0.1, maxY - minY) : 0;
  const dz = Number.isFinite(maxZ - minZ) ? Math.max(0.1, maxZ - minZ) : 0;
  return {
    buffer: buf,
    triangleCount: validTris.length,
    dimensionsMm: `${dx.toFixed(1)} x ${dy.toFixed(1)} x ${dz.toFixed(1)} mm`,
  };
}

function buildUnitPrimitiveTriangles(shape, segs, topRatio = 1, tubeRatio = 0.28) {
  const tris = [];
  const s = String(shape || 'box').toLowerCase();

  if (s === 'box' || s === 'cube') {
    const h = 0.5;
    const p = [
      [-h, -h, -h], [h, -h, -h], [h, h, -h], [-h, h, -h],
      [-h, -h, h], [h, -h, h], [h, h, h], [-h, h, h],
    ];
    const quads = [
      [4, 5, 6, 7], // +Z
      [0, 3, 2, 1], // -Z
      [0, 1, 5, 4], // -Y
      [2, 3, 7, 6], // +Y
      [0, 4, 7, 3], // -X
      [1, 2, 6, 5], // +X
    ];
    for (const [a, b, c, d] of quads) {
      tris.push([p[a], p[b], p[c]]);
      tris.push([p[a], p[c], p[d]]);
    }
    return tris;
  }

  if (s === 'sphere' || s === 'ellipsoid' || s === 'dome') {
    const stacks = Math.max(8, Math.min(20, Math.round(segs * 0.75)));
    const slices = Math.max(12, Math.min(32, segs));
    const maxPhi = s === 'dome' ? Math.PI * 0.5 : Math.PI;
    const rings = [];
    for (let i = 0; i <= stacks; i++) {
      const phi = (maxPhi * i) / stacks;
      const z = 0.5 * Math.cos(phi);
      const r = 0.5 * Math.sin(phi);
      const ring = [];
      for (let j = 0; j < slices; j++) {
        const theta = (2 * Math.PI * j) / slices;
        ring.push([r * Math.cos(theta), r * Math.sin(theta), z]);
      }
      rings.push(ring);
    }
    for (let i = 0; i < stacks; i++) {
      for (let j = 0; j < slices; j++) {
        const jn = (j + 1) % slices;
        const a = rings[i][j];
        const b = rings[i + 1][j];
        const c = rings[i + 1][jn];
        const d = rings[i][jn];
        if (i > 0) tris.push([a, b, d]);
        if (i < stacks - 1 || s === 'dome') tris.push([b, c, d]);
      }
    }
    if (s === 'dome') {
      const botCenter = [0, 0, 0];
      const botRing = rings[stacks];
      for (let j = 0; j < slices; j++) {
        const jn = (j + 1) % slices;
        tris.push([botCenter, botRing[jn], botRing[j]]);
      }
    }
    return tris;
  }

  if (s === 'torus' || s === 'ring') {
    const majorSegs = Math.max(14, Math.min(32, segs));
    const minorSegs = Math.max(10, Math.min(20, Math.round(segs * 0.65)));
    const minorR = Math.max(0.06, Math.min(0.42, Number(tubeRatio) || 0.25)) * 0.5;
    const majorR = 0.5 - minorR;
    const grid = [];
    for (let i = 0; i < majorSegs; i++) {
      const u = (2 * Math.PI * i) / majorSegs;
      const cu = Math.cos(u);
      const su = Math.sin(u);
      const ring = [];
      for (let j = 0; j < minorSegs; j++) {
        const v = (2 * Math.PI * j) / minorSegs;
        const cv = Math.cos(v);
        const sv = Math.sin(v);
        const rad = majorR + minorR * cv;
        ring.push([rad * cu, rad * su, minorR * sv]);
      }
      grid.push(ring);
    }
    for (let i = 0; i < majorSegs; i++) {
      const inx = (i + 1) % majorSegs;
      for (let j = 0; j < minorSegs; j++) {
        const jnx = (j + 1) % minorSegs;
        const a = grid[i][j];
        const b = grid[inx][j];
        const c = grid[inx][jnx];
        const d = grid[i][jnx];
        tris.push([a, b, c]);
        tris.push([a, c, d]);
      }
    }
    return tris;
  }

  // Cylinder, cone, frustum, prism
  const n = s === 'prism' ? 6 : Math.max(12, Math.min(36, segs));
  const rBot = 0.5;
  const rTop = s === 'cone' ? 0 : Math.max(0, Math.min(1.5, Number(topRatio) || 1)) * 0.5;
  const zBot = -0.5;
  const zTop = 0.5;
  const botCenter = [0, 0, zBot];
  const topCenter = [0, 0, zTop];

  for (let i = 0; i < n; i++) {
    const a1 = (2 * Math.PI * i) / n;
    const a2 = (2 * Math.PI * ((i + 1) % n)) / n;
    const b1 = [rBot * Math.cos(a1), rBot * Math.sin(a1), zBot];
    const b2 = [rBot * Math.cos(a2), rBot * Math.sin(a2), zBot];
    // Bottom cap (normal -Z)
    tris.push([botCenter, b2, b1]);
    if (rTop <= 0.001) {
      // Cone side
      tris.push([b1, b2, topCenter]);
    } else {
      const t1 = [rTop * Math.cos(a1), rTop * Math.sin(a1), zTop];
      const t2 = [rTop * Math.cos(a2), rTop * Math.sin(a2), zTop];
      tris.push([b1, b2, t2]);
      tris.push([b1, t2, t1]);
      // Top cap (normal +Z)
      tris.push([topCenter, t1, t2]);
    }
  }
  return tris;
}

function transformPoint(pt, part) {
  let x = pt[0] * part.sx;
  let y = pt[1] * part.sy;
  let z = pt[2] * part.sz;

  const rx = (part.rx * Math.PI) / 180;
  const ry = (part.ry * Math.PI) / 180;
  const rz = (part.rz * Math.PI) / 180;

  if (rx !== 0) {
    const c = Math.cos(rx);
    const s = Math.sin(rx);
    const ny = y * c - z * s;
    const nz = y * s + z * c;
    y = ny;
    z = nz;
  }
  if (ry !== 0) {
    const c = Math.cos(ry);
    const s = Math.sin(ry);
    const nx = x * c + z * s;
    const nz = -x * s + z * c;
    x = nx;
    z = nz;
  }
  if (rz !== 0) {
    const c = Math.cos(rz);
    const s = Math.sin(rz);
    const nx = x * c - y * s;
    const ny = x * s + y * c;
    x = nx;
    y = ny;
  }

  return [x + part.x, y + part.y, z + part.z];
}

function sanitizeParametricParts(rawParts) {
  if (!Array.isArray(rawParts)) return [];
  const clamp = (v, min, max, def) => {
    const num = Number(v);
    if (!Number.isFinite(num)) return def;
    return Math.max(min, Math.min(max, num));
  };
  return rawParts.slice(0, 48).map((p) => ({
    shape: String(p?.shape || 'box').toLowerCase(),
    x: clamp(p?.x, -250, 250, 0),
    y: clamp(p?.y, -250, 250, 0),
    z: clamp(p?.z, 0, 250, 10),
    sx: clamp(p?.sx, 1, 200, 20),
    sy: clamp(p?.sy, 1, 200, 20),
    sz: clamp(p?.sz, 1, 200, 20),
    rx: clamp(p?.rx, -360, 360, 0),
    ry: clamp(p?.ry, -360, 360, 0),
    rz: clamp(p?.rz, -360, 360, 0),
    topRatio: clamp(p?.topRatio, 0, 1.5, 1),
    tubeRatio: clamp(p?.tubeRatio, 0.08, 0.42, 0.25),
  }));
}

function compileParametricPartsToBinaryStl(parts, title, meshDensity = 'Medium Mesh') {
  const segs = /high/i.test(meshDensity) ? 28 : /low/i.test(meshDensity) ? 14 : 20;
  const allTris = [];
  for (const part of parts) {
    const unitTris = buildUnitPrimitiveTriangles(part.shape, segs, part.topRatio, part.tubeRatio);
    for (const [a, b, c] of unitTris) {
      allTris.push([
        transformPoint(a, part),
        transformPoint(b, part),
        transformPoint(c, part),
      ]);
    }
  }
  return serializeTrianglesToBinaryStl(allTris, title);
}

function buildScadFromParts(title, parts) {
  const lines = [
    `// AiForge Parametric OpenSCAD Model: ${String(title || '3D Model').replace(/[\r\n]/g, ' ')}`,
    '$fn = 48;',
    'union() {',
  ];
  for (const p of parts) {
    lines.push(
      `  translate([${p.x.toFixed(2)}, ${p.y.toFixed(2)}, ${p.z.toFixed(2)}]) rotate([${p.rx.toFixed(1)}, ${p.ry.toFixed(1)}, ${p.rz.toFixed(1)}]) {`
    );
    if (p.shape === 'sphere' || p.shape === 'ellipsoid') {
      lines.push(`    scale([${p.sx.toFixed(2)}, ${p.sy.toFixed(2)}, ${p.sz.toFixed(2)}]) sphere(d=1);`);
    } else if (p.shape === 'cylinder' || p.shape === 'cone' || p.shape === 'frustum') {
      const r2 = p.shape === 'cone' ? 0 : (0.5 * p.topRatio);
      lines.push(
        `    scale([${p.sx.toFixed(2)}, ${p.sy.toFixed(2)}, ${p.sz.toFixed(2)}]) cylinder(h=1, r1=0.5, r2=${r2.toFixed(3)}, center=true);`
      );
    } else if (p.shape === 'torus' || p.shape === 'ring') {
      const minor = (0.5 * p.tubeRatio).toFixed(3);
      const major = (0.5 - 0.5 * p.tubeRatio).toFixed(3);
      lines.push(
        `    scale([${p.sx.toFixed(2)}, ${p.sy.toFixed(2)}, ${p.sz.toFixed(2)}]) rotate_extrude() translate([${major}, 0, 0]) circle(r=${minor});`
      );
    } else {
      lines.push(`    cube([${p.sx.toFixed(2)}, ${p.sy.toFixed(2)}, ${p.sz.toFixed(2)}], center=true);`);
    }
    lines.push('  }');
  }
  lines.push('}');
  return lines.join('\n');
}

const app = express();
app.use(express.json({ limit: '20mb' }));

app.get('/health', (req, res) => {
  res.json({
    status: 'ok',
    service: 'aiforge-api',
    project: 'aiforge-15b38',
    runtime: 'nodejs22',
    timestamp: Date.now()
  });
});

app.get('/', (req, res) => {
  res.json({
    name: 'AiForge Cloud API',
    tagline: 'Forged With Intelligence, Made By AI',
    project: 'aiforge-15b38',
    status: 'online',
    healthCheck: '/health'
  });
});

const { getFirestore } = require('firebase-admin/firestore');

const AUTH_ADMIN_EMAIL = 'jraycwalker@gmail.com';
const AUTH_NAMED_DATABASE_ID =
  process.env.FIRESTORE_DATABASE_ID ||
  'ai-studio-android-aiforge-e7020b5a-f2f8-443c-9cd1-8469aea9fe7e';
const AUTH_EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/;
const AUTH_RATE_LIMIT_WINDOW_MS = 15 * 60 * 1000;
const AUTH_RATE_LIMIT_MAX = 20;
const authRateLimitBuckets = new Map();

function checkAuthRateLimit(req, key) {
  const ip =
    String(req.headers['x-forwarded-for'] || req.ip || 'unknown')
      .split(',')[0]
      .trim() || 'unknown';
  const bucketKey = `${ip}|${key}`;
  const now = Date.now();
  const entry = authRateLimitBuckets.get(bucketKey);
  if (!entry || now > entry.resetAt) {
    if (authRateLimitBuckets.size > 5000) {
      authRateLimitBuckets.clear();
    }
    authRateLimitBuckets.set(bucketKey, { count: 1, resetAt: now + AUTH_RATE_LIMIT_WINDOW_MS });
    return true;
  }
  entry.count += 1;
  return entry.count <= AUTH_RATE_LIMIT_MAX;
}

function hashUserPassword(password) {
  const salt = crypto.randomBytes(16).toString('hex');
  const derived = crypto.scryptSync(password, salt, 64).toString('hex');
  return `${salt}:${derived}`;
}

function verifyUserPassword(password, storedHash) {
  if (typeof password !== 'string' || typeof storedHash !== 'string') return false;
  const parts = storedHash.split(':');
  if (parts.length !== 2) return false;
  const [salt, expectedHex] = parts;
  if (!salt || !expectedHex || expectedHex.length !== 128) return false;
  try {
    const derivedBuf = crypto.scryptSync(password, salt, 64);
    const expectedBuf = Buffer.from(expectedHex, 'hex');
    if (derivedBuf.length !== expectedBuf.length) return false;
    return crypto.timingSafeEqual(derivedBuf, expectedBuf);
  } catch {
    return false;
  }
}

function matchesConfiguredAdminPassword(password) {
  const configured = String(process.env.ADMIN_PASSWORD || '').trim();
  if (!configured || typeof password !== 'string') return false;
  const a = crypto.createHash('sha256').update(password).digest();
  const b = crypto.createHash('sha256').update(configured).digest();
  return crypto.timingSafeEqual(a, b);
}

function authAccountDocId(normalizedEmail) {
  return crypto.createHash('sha256').update(`aiforge_acct:${normalizedEmail}`).digest('hex');
}

async function withAuthFirestore(fn) {
  const namedDb = getFirestore(admin.app(), AUTH_NAMED_DATABASE_ID);
  try {
    return await fn(namedDb);
  } catch (err) {
    const code = err?.code;
    const msg = String(err?.message || '');
    if (code === 5 || msg.includes('NOT_FOUND') || msg.includes('does not exist')) {
      return await fn(db);
    }
    throw err;
  }
}

async function ensureFirebaseAuthSession(normalizedEmail, isAdmin, displayNameOverride) {
  const defaultDisplayName = isAdmin
    ? 'Jray Walker (Owner)'
    : normalizedEmail.split('@')[0].replace(/^./, (c) => c.toUpperCase());
  const cleanName = String(displayNameOverride || '').trim().slice(0, 80) || defaultDisplayName;

  let userRecord;
  try {
    userRecord = await admin.auth().getUserByEmail(normalizedEmail);
    if (isAdmin && !userRecord.emailVerified) {
      userRecord = await admin.auth().updateUser(userRecord.uid, { emailVerified: true });
    }
  } catch (err) {
    if (err?.code === 'auth/user-not-found') {
      userRecord = await admin.auth().createUser({
        email: normalizedEmail,
        displayName: cleanName,
        emailVerified: isAdmin,
      });
    } else {
      throw err;
    }
  }

  const customToken = await admin.auth().createCustomToken(
    userRecord.uid,
    isAdmin ? { admin: true, role: 'owner' } : { admin: false, role: 'user' }
  );

  return {
    customToken,
    uid: userRecord.uid,
    email: normalizedEmail,
    displayName: userRecord.displayName || cleanName,
    isAdmin,
  };
}

async function auth(req, res, next) {
  const m = /^Bearer\s+(.+)$/i.exec(req.headers.authorization || '');
  if (!m) return res.status(401).json({ error: 'Sign in required to use AiForge AI.' });
  try {
    const decoded = await admin.auth().verifyIdToken(m[1]);
    req.uid = decoded.uid;
    req.tokenClaims = decoded;
    next();
  } catch {
    res.status(401).json({ error: 'Invalid or expired sign-in token. Please sign in again.' });
  }
}

// ───────── Regular & Admin Email + Password Authentication ─────────

app.post('/auth/register', async (req, res) => {
  const rawEmail = typeof req.body?.email === 'string' ? req.body.email.trim() : '';
  const password = typeof req.body?.password === 'string' ? req.body.password : '';
  const displayName = typeof req.body?.displayName === 'string' ? req.body.displayName.trim().slice(0, 80) : '';
  const normalizedEmail = rawEmail.toLowerCase();

  if (!normalizedEmail || normalizedEmail.length > 160 || !AUTH_EMAIL_REGEX.test(normalizedEmail)) {
    return res.status(400).json({ error: 'Please enter a valid email address.' });
  }
  if (password.length < 6 || password.length > 128) {
    return res.status(400).json({ error: 'Password must be between 6 and 128 characters.' });
  }
  if (!checkAuthRateLimit(req, `reg:${normalizedEmail}`)) {
    return res.status(429).json({ error: 'Too many authentication attempts. Please try again later.' });
  }

  const isAdmin = normalizedEmail === AUTH_ADMIN_EMAIL;
  if (isAdmin && String(process.env.ADMIN_PASSWORD || '').trim().length > 0) {
    return res.status(409).json({
      error: 'Owner account is already configured. Switch to Sign In and enter your email and password.',
    });
  }

  const docId = authAccountDocId(normalizedEmail);
  const passwordHash = hashUserPassword(password);

  try {
    const created = await withAuthFirestore(async (targetDb) => {
      const ref = targetDb.collection('auth_accounts').doc(docId);
      return await targetDb.runTransaction(async (tx) => {
        const snap = await tx.get(ref);
        if (snap.exists) {
          return false;
        }
        tx.set(ref, {
          email: normalizedEmail,
          displayName: displayName || null,
          passwordHash,
          role: isAdmin ? 'owner' : 'user',
          createdAt: admin.firestore.FieldValue.serverTimestamp(),
          updatedAt: admin.firestore.FieldValue.serverTimestamp(),
        });
        return true;
      });
    });

    if (!created) {
      return res.status(409).json({
        error: 'An account for this email already exists. Switch to Sign In and enter your password.',
      });
    }

    const session = await ensureFirebaseAuthSession(normalizedEmail, isAdmin, displayName);
    return res.status(201).json(session);
  } catch (err) {
    console.error('Auth register failed:', err?.message || err);
    return res.status(500).json({ error: 'Unable to create account right now. Please try again.' });
  }
});

app.post('/auth/login', async (req, res) => {
  const rawEmail = typeof req.body?.email === 'string' ? req.body.email.trim() : '';
  const password = typeof req.body?.password === 'string' ? req.body.password : '';
  const normalizedEmail = rawEmail.toLowerCase();

  if (!normalizedEmail || normalizedEmail.length > 160 || !AUTH_EMAIL_REGEX.test(normalizedEmail)) {
    return res.status(400).json({ error: 'Please enter a valid email address.' });
  }
  if (!password || password.length > 128) {
    return res.status(400).json({ error: 'Please enter your password.' });
  }
  if (!checkAuthRateLimit(req, `login:${normalizedEmail}`)) {
    return res.status(429).json({ error: 'Too many sign-in attempts. Please wait and try again.' });
  }

  const isAdmin = normalizedEmail === AUTH_ADMIN_EMAIL;
  const docId = authAccountDocId(normalizedEmail);

  try {
    if (isAdmin && String(process.env.ADMIN_PASSWORD || '').trim().length > 0) {
      if (!matchesConfiguredAdminPassword(password)) {
        return res.status(401).json({ error: 'Invalid email or password.' });
      }
      const session = await ensureFirebaseAuthSession(normalizedEmail, true, 'Jray Walker (Owner)');
      return res.json(session);
    }

    const record = await withAuthFirestore(async (targetDb) => {
      const snap = await targetDb.collection('auth_accounts').doc(docId).get();
      return snap.exists ? snap.data() : null;
    });

    if (!record) {
      if (isAdmin) {
        return res.status(401).json({
          error: 'Admin email/password is not set up yet. Tap Create Account to register your password.',
        });
      }
      return res.status(401).json({ error: 'Invalid email or password.' });
    }

    if (!verifyUserPassword(password, record.passwordHash)) {
      return res.status(401).json({ error: 'Invalid email or password.' });
    }

    const session = await ensureFirebaseAuthSession(normalizedEmail, isAdmin, record.displayName);
    return res.json(session);
  } catch (err) {
    console.error('Auth login failed:', err?.message || err);
    return res.status(500).json({ error: 'Unable to sign in right now. Please try again.' });
  }
});

app.post('/auth/change-password', auth, async (req, res) => {
  const currentPassword = typeof req.body?.currentPassword === 'string' ? req.body.currentPassword : '';
  const newPassword = typeof req.body?.newPassword === 'string' ? req.body.newPassword : '';

  if (newPassword.length < 6 || newPassword.length > 128) {
    return res.status(400).json({ error: 'New password must be between 6 and 128 characters.' });
  }

  try {
    const fbUser = await admin.auth().getUser(req.uid);
    const normalizedEmail = String(fbUser.email || '').trim().toLowerCase();
    if (!normalizedEmail || !AUTH_EMAIL_REGEX.test(normalizedEmail)) {
      return res.status(400).json({ error: 'Signed-in account has no valid email address.' });
    }
    const isAdmin = normalizedEmail === AUTH_ADMIN_EMAIL;
    const isGoogleSignedIn = req.tokenClaims?.firebase?.sign_in_provider === 'google.com';
    const docId = authAccountDocId(normalizedEmail);

    const existing = await withAuthFirestore(async (targetDb) => {
      const snap = await targetDb.collection('auth_accounts').doc(docId).get();
      return snap.exists ? snap.data() : null;
    });

    if (existing && !isGoogleSignedIn) {
      if (!verifyUserPassword(currentPassword, existing.passwordHash)) {
        return res.status(401).json({ error: 'Current password is incorrect.' });
      }
    }

    const nextHash = hashUserPassword(newPassword);
    await withAuthFirestore(async (targetDb) => {
      await targetDb.collection('auth_accounts').doc(docId).set(
        {
          email: normalizedEmail,
          displayName: fbUser.displayName || null,
          passwordHash: nextHash,
          role: isAdmin ? 'owner' : 'user',
          updatedAt: admin.firestore.FieldValue.serverTimestamp(),
        },
        { merge: true }
      );
    });

    return res.json({ ok: true, email: normalizedEmail });
  } catch (err) {
    console.error('Auth change-password failed:', err?.message || err);
    return res.status(500).json({ error: 'Unable to update password right now.' });
  }
});

// ───────── (a) Images: Gemini Image / Imagen Generation ─────────

app.post('/ai/images/generate', auth, async (req, res) => {
  const prompt = String(req.body?.prompt || '').trim().slice(0, 4000);
  const rawAspect = String(req.body?.aspectRatio || '1:1').split(' ')[0].trim();
  const aspectRatio = ALLOWED_IMAGE_ASPECTS.has(rawAspect) ? rawAspect : '1:1';
  const imgCheck = validateOptionalBase64Image(req.body?.imageBase64, req.body?.imageMimeType);

  if (!imgCheck.ok) {
    return res.status(400).json({ error: imgCheck.error });
  }
  if (!prompt && !imgCheck.cleanBase64) {
    return res.status(400).json({ error: 'prompt or reference image required' });
  }

  const geminiKey = readSecret(GEMINI_API_KEY_SECRET, 'GEMINI_API_KEY');
  if (!geminiKey) {
    return res.status(503).json({ error: 'GEMINI_API_KEY secret is not configured on the server.' });
  }

  const effectivePrompt = prompt || 'Enhance and restore this photograph with crisp natural lighting and detail.';
  const parts = [];
  if (imgCheck.cleanBase64) {
    parts.push({
      inline_data: {
        mime_type: imgCheck.mimeType,
        data: imgCheck.cleanBase64,
      },
    });
  }
  parts.push({ text: effectivePrompt });

  let lastStatus = 502;
  let lastError = 'No Gemini image model returned an image.';

  // 1. Try newest native Gemini image generation models first
  for (const model of GEMINI_IMAGE_MODELS) {
    for (const includeImageConfig of [true, false]) {
      try {
        const generationConfig = includeImageConfig
          ? { responseModalities: ['IMAGE', 'TEXT'], imageConfig: { aspectRatio } }
          : { responseModalities: ['IMAGE', 'TEXT'] };

        const resp = await fetch(`${GEMINI_API_BASE}/models/${encodeURIComponent(model)}:generateContent`, {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json',
            'x-goog-api-key': geminiKey,
          },
          body: JSON.stringify({
            contents: [{ role: 'user', parts }],
            generationConfig,
          }),
        });
        const data = await resp.json().catch(() => ({}));
        if (!resp.ok) {
          lastStatus = resp.status;
          lastError = data?.error?.message || `Model ${model} rejected request (HTTP ${resp.status})`;
          if (includeImageConfig && resp.status === 400 && /imageConfig|aspectRatio/i.test(lastError)) {
            continue;
          }
          break;
        }

        const candidateParts = data?.candidates?.[0]?.content?.parts || [];
        const imgPart = candidateParts.find((p) => {
          const inline = p?.inlineData || p?.inline_data;
          return inline?.data && String(inline.mimeType || inline.mime_type || '').startsWith('image/');
        });

        if (imgPart) {
          const inline = imgPart.inlineData || imgPart.inline_data;
          return res.json({
            status: 'completed',
            model,
            aspectRatio,
            mimeType: inline.mimeType || inline.mime_type || 'image/png',
            imageBase64: inline.data,
          });
        }

        const blockReason = data?.promptFeedback?.blockReason || data?.candidates?.[0]?.finishReason;
        lastError = blockReason
          ? `Image generation blocked by safety filter (${blockReason}).`
          : `Model ${model} returned text without an image.`;
        break;
      } catch (err) {
        lastStatus = 502;
        lastError = err?.message || `Error calling ${model}`;
        break;
      }
    }
  }

  // 2. Fallback to Imagen models for text-to-image if Gemini image models aren't enabled on the key
  if (!imgCheck.cleanBase64) {
    for (const model of IMAGEN_MODELS) {
      try {
        const resp = await fetch(`${GEMINI_API_BASE}/models/${encodeURIComponent(model)}:predict`, {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json',
            'x-goog-api-key': geminiKey,
          },
          body: JSON.stringify({
            instances: [{ prompt: effectivePrompt }],
            parameters: {
              sampleCount: 1,
              aspectRatio,
            },
          }),
        });
        const data = await resp.json().catch(() => ({}));
        if (!resp.ok) {
          lastStatus = resp.status;
          lastError = data?.error?.message || `Model ${model} rejected request (HTTP ${resp.status})`;
          continue;
        }
        const pred = Array.isArray(data?.predictions) ? data.predictions[0] : null;
        const b64 = pred?.bytesBase64Encoded || '';
        if (b64) {
          return res.json({
            status: 'completed',
            model,
            aspectRatio,
            mimeType: pred?.mimeType || 'image/png',
            imageBase64: b64,
          });
        }
      } catch (err) {
        lastStatus = 502;
        lastError = err?.message || `Error calling ${model}`;
      }
    }
  }

  return res.status(lastStatus >= 400 && lastStatus < 600 ? lastStatus : 502).json({
    error: lastError,
  });
});

// ───────── (b) Video: Veo (Fastest/Cheapest, 4–8s clips, LRO poll -> MP4) ─────────

app.post('/ai/videos/generate', auth, async (req, res) => {
  const prompt = String(req.body?.prompt || '').trim().slice(0, 4000);
  const rawAspect = String(req.body?.aspectRatio || '16:9').split(' ')[0].trim();
  const aspectRatio = rawAspect === '9:16' ? '9:16' : '16:9';
  const requestedDuration = Math.round(Number(req.body?.durationSeconds || 6));
  const clampedDuration = Number.isFinite(requestedDuration)
    ? Math.max(4, Math.min(8, requestedDuration))
    : 6;

  const imgCheck = validateOptionalBase64Image(req.body?.imageBase64, req.body?.imageMimeType);
  if (!imgCheck.ok) {
    return res.status(400).json({ error: imgCheck.error });
  }
  if (!prompt && !imgCheck.cleanBase64) {
    return res.status(400).json({ error: 'prompt or reference image required' });
  }

  const geminiKey = readSecret(GEMINI_API_KEY_SECRET, 'GEMINI_API_KEY');
  if (!geminiKey) {
    return res.status(503).json({ error: 'GEMINI_API_KEY secret is not configured on the server.' });
  }

  const effectivePrompt = prompt || 'Animate this scene with smooth cinematic camera motion and realistic lighting.';
  const instance = { prompt: effectivePrompt };
  if (imgCheck.cleanBase64) {
    instance.image = {
      bytesBase64Encoded: imgCheck.cleanBase64,
      mimeType: imgCheck.mimeType,
    };
  }

  let startedOp = null;
  let activeModel = VEO_FAST_MODELS[0];
  let effectiveDuration = clampedDuration;
  let lastStatus = 502;
  let lastError = 'Veo video generation request failed.';

  for (const model of VEO_FAST_MODELS) {
    const modelDuration = model.startsWith('veo-2')
      ? Math.max(5, Math.min(8, clampedDuration))
      : clampedDuration <= 5
        ? 4
        : clampedDuration <= 7
          ? 6
          : 8;

    const paramVariants = [
      { aspectRatio, durationSeconds: modelDuration },
      { aspectRatio },
    ];

    for (const parameters of paramVariants) {
      try {
        const startResp = await fetch(
          `${GEMINI_API_BASE}/models/${encodeURIComponent(model)}:predictLongRunning`,
          {
            method: 'POST',
            headers: {
              'Content-Type': 'application/json',
              'x-goog-api-key': geminiKey,
            },
            body: JSON.stringify({
              instances: [instance],
              parameters,
            }),
          }
        );
        const startData = await startResp.json().catch(() => ({}));
        if (!startResp.ok) {
          lastStatus = startResp.status;
          lastError = startData?.error?.message || `Veo ${model} rejected request (HTTP ${startResp.status})`;
          if (startResp.status === 400 && /duration|parameter/i.test(lastError)) {
            continue;
          }
          break;
        }
        if (startData?.name) {
          startedOp = startData;
          activeModel = model;
          effectiveDuration = modelDuration;
          break;
        }
      } catch (err) {
        lastStatus = 502;
        lastError = err?.message || `Network error starting Veo ${model}`;
        break;
      }
    }
    if (startedOp) break;
  }

  if (!startedOp?.name) {
    return res.status(lastStatus >= 400 && lastStatus < 600 ? lastStatus : 502).json({
      error: lastError,
    });
  }

  const opName = String(startedOp.name).replace(/^\/+/, '');
  if (!/^[a-zA-Z0-9_./-]+$/.test(opName)) {
    return res.status(502).json({ error: 'Invalid operation name returned by Veo.' });
  }

  try {
    let op = startedOp;
    const maxPolls = 65; // ~4.3 min max wait within 540s Cloud Function timeout
    for (let attempt = 0; attempt < maxPolls && !op.done; attempt += 1) {
      await sleep(4000);
      const pollResp = await fetch(`${GEMINI_API_BASE}/${opName}`, {
        headers: { 'x-goog-api-key': geminiKey },
      });
      const pollData = await pollResp.json().catch(() => ({}));
      if (!pollResp.ok) {
        return res.status(pollResp.status).json({
          error: pollData?.error?.message || `Failed polling Veo operation (HTTP ${pollResp.status})`,
        });
      }
      op = pollData;
    }

    if (!op.done) {
      return res.status(504).json({ error: 'Veo video generation timed out before completion. Please try again.' });
    }
    if (op.error) {
      return res.status(502).json({ error: op.error?.message || 'Veo video generation failed.' });
    }

    const respBody = op.response || {};
    const sampleVideo =
      respBody?.generateVideoResponse?.generatedSamples?.[0]?.video ||
      respBody?.generatedSamples?.[0]?.video ||
      respBody?.videos?.[0] ||
      respBody?.predictions?.[0] ||
      null;

    if (!sampleVideo) {
      const raiReasons = respBody?.generateVideoResponse?.raiMediaFilteredReasons;
      const reasonMsg = Array.isArray(raiReasons) && raiReasons.length
        ? `Video filtered by safety policy: ${raiReasons.join('; ')}`
        : 'Veo completed without returning a video sample.';
      return res.status(502).json({ error: reasonMsg });
    }

    let videoBase64 = sampleVideo.bytesBase64Encoded || sampleVideo.data || '';
    const videoUri = sampleVideo.uri || sampleVideo.fileUri || '';
    if (!videoBase64 && videoUri) {
      const mp4Buf = await fetchAllowlistedGoogleMedia(videoUri, geminiKey);
      videoBase64 = mp4Buf.toString('base64');
    }

    if (!videoBase64) {
      return res.status(502).json({ error: 'Veo returned an empty MP4 payload.' });
    }

    return res.json({
      status: 'completed',
      model: activeModel,
      aspectRatio,
      durationSeconds: effectiveDuration,
      mimeType: sampleVideo.mimeType || 'video/mp4',
      videoBase64,
    });
  } catch (err) {
    return res.status(500).json({ error: err?.message || 'Veo video generation failed.' });
  }
});

// ───────── (c) Music: Lyria via Gemini API (~30s clip -> playable audio) ─────────

app.post('/ai/music/generate', auth, async (req, res) => {
  const prompt = String(req.body?.prompt || '').trim().slice(0, 3000);
  const requestedModel = String(req.body?.model || '').trim();
  const bpm = Number(req.body?.bpm || 0);
  const genre = String(req.body?.genre || '').trim().slice(0, 80);
  const mood = String(req.body?.mood || '').trim().slice(0, 80);

  if (!prompt) return res.status(400).json({ error: 'prompt required' });

  const geminiKey = readSecret(GEMINI_API_KEY_SECRET, 'GEMINI_API_KEY');
  if (!geminiKey) {
    return res.status(503).json({ error: 'GEMINI_API_KEY secret is not configured on the server.' });
  }

  const enrichedPrompt = [
    prompt,
    genre ? `Genre: ${genre}` : '',
    mood ? `Mood: ${mood}` : '',
    bpm >= 50 && bpm <= 220 ? `Tempo: ${Math.round(bpm)} BPM` : '',
  ]
    .filter(Boolean)
    .join('. ');

  const interactionModels =
    requestedModel === 'lyria-3-pro-preview'
      ? ['lyria-3-pro-preview', 'lyria-3-clip-preview']
      : ['lyria-3-clip-preview', 'lyria-3-pro-preview'];

  let lastStatus = 502;
  let lastError = 'Lyria music generation failed.';

  // 1. Try Lyria 3 via Gemini Interactions API (~30s clip)
  for (const model of interactionModels) {
    try {
      const resp = await fetch(INTERACTIONS_API_BASE, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'x-goog-api-key': geminiKey,
        },
        body: JSON.stringify({
          model,
          input: enrichedPrompt,
          response_modalities: ['audio'],
        }),
      });
      let interaction = await resp.json().catch(() => ({}));
      if (!resp.ok) {
        lastStatus = resp.status;
        lastError = interaction?.error?.message || `Lyria (${model}) rejected request (HTTP ${resp.status})`;
        continue;
      }

      const id = interaction.id || interaction.name?.split('/').pop();
      let attempts = 0;
      while (
        id &&
        interaction.status &&
        interaction.status !== 'completed' &&
        interaction.status !== 'failed' &&
        attempts < 30
      ) {
        await sleep(2500);
        const pollResp = await fetch(`${INTERACTIONS_API_BASE}/${encodeURIComponent(id)}`, {
          headers: { 'x-goog-api-key': geminiKey },
        });
        interaction = await pollResp.json().catch(() => ({}));
        attempts += 1;
      }

      if (interaction.status === 'failed') {
        lastStatus = 502;
        lastError = interaction?.error?.message || `Lyria (${model}) generation failed`;
        continue;
      }

      const audioOut = (interaction.outputs || []).find(
        (o) => o?.type === 'audio' || String(o?.mime_type || o?.mimeType || '').startsWith('audio/')
      );
      let audioBase64 = audioOut?.data || audioOut?.inlineData?.data || '';
      const audioUri = audioOut?.uri || audioOut?.fileData?.fileUri || '';
      if (!audioBase64 && audioUri) {
        const audioBuf = await fetchAllowlistedGoogleMedia(audioUri, geminiKey);
        audioBase64 = audioBuf.toString('base64');
      }

      if (audioBase64) {
        return res.json({
          status: 'completed',
          model,
          durationSeconds: 30,
          mimeType: audioOut?.mime_type || audioOut?.mimeType || 'audio/mpeg',
          audioBase64,
        });
      }
      lastError = `Lyria (${model}) returned an empty audio output.`;
    } catch (err) {
      lastStatus = 502;
      lastError = err?.message || `Error calling Lyria (${model})`;
    }
  }

  // 2. Fallback to Lyria 2 predict endpoint (lyria-002, ~30s stereo WAV)
  try {
    const resp = await fetch(`${GEMINI_API_BASE}/models/lyria-002:predict`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'x-goog-api-key': geminiKey,
      },
      body: JSON.stringify({
        instances: [{ prompt: enrichedPrompt }],
        parameters: { sample_count: 1 },
      }),
    });
    const data = await resp.json().catch(() => ({}));
    if (resp.ok) {
      const pred = Array.isArray(data?.predictions) ? data.predictions[0] : null;
      const b64 = pred?.bytesBase64Encoded || pred?.audioContent || '';
      if (b64) {
        return res.json({
          status: 'completed',
          model: 'lyria-002',
          durationSeconds: 30,
          mimeType: pred?.mimeType || 'audio/wav',
          audioBase64: b64,
        });
      }
    } else {
      lastStatus = resp.status;
      lastError = data?.error?.message || lastError;
    }
  } catch (err) {
    lastError = err?.message || lastError;
  }

  return res.status(lastStatus >= 400 && lastStatus < 600 ? lastStatus : 502).json({
    error: lastError,
  });
});

// ───────── (d) 3D STL: Hugging Face Text-to-3D + Gemini Parametric Binary STL Fallback ─────────

async function tryHuggingFaceTextTo3d(prompt, hfKey) {
  if (!hfKey) return { ok: false, reason: 'HUGGINGFACE_API_KEY not configured' };

  const configuredModel = String(process.env.HF_TEXT_TO_3D_MODEL || '').trim();
  const candidates = configuredModel
    ? [configuredModel, ...HF_TEXT_TO_3D_MODELS.filter((m) => m !== configuredModel)]
    : HF_TEXT_TO_3D_MODELS;

  let lastReason = 'Hugging Face text-to-3D model unavailable';
  for (const model of candidates) {
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), 25_000);
    try {
      const resp = await fetch(`https://router.huggingface.co/hf-inference/models/${model}`, {
        method: 'POST',
        headers: {
          Authorization: `Bearer ${hfKey}`,
          'Content-Type': 'application/json',
          Accept: 'application/octet-stream, model/stl, text/plain',
        },
        body: JSON.stringify({
          inputs: prompt,
          options: { wait_for_model: false },
        }),
        signal: controller.signal,
      });

      if (!resp.ok) {
        const errJson = await resp.json().catch(() => ({}));
        lastReason = errJson?.error || `Hugging Face ${model} returned HTTP ${resp.status}`;
        continue;
      }

      const contentType = String(resp.headers.get('content-type') || '').toLowerCase();
      const rawBuf = Buffer.from(await resp.arrayBuffer());
      if (rawBuf.length < 84) {
        lastReason = `Hugging Face ${model} returned insufficient mesh data`;
        continue;
      }

      if (isValidBinaryStl(rawBuf)) {
        const triCount = rawBuf.readUInt32LE(80);
        return {
          ok: true,
          model,
          stlBuffer: rawBuf,
          triangleCount: triCount,
          dimensionsMm: 'Auto-scaled STL',
        };
      }

      if (!contentType.includes('json')) {
        const textSample = rawBuf.toString('utf8');
        if (/^\s*solid\b/i.test(textSample) && /facet\s+normal/i.test(textSample)) {
          const tris = parseAsciiStlToTriangles(textSample);
          if (tris.length > 0) {
            const compiled = serializeTrianglesToBinaryStl(tris, prompt.slice(0, 32));
            return {
              ok: true,
              model,
              stlBuffer: compiled.buffer,
              triangleCount: compiled.triangleCount,
              dimensionsMm: compiled.dimensionsMm,
            };
          }
        }
        if (/^v\s+[-+]?\d/m.test(textSample) && /^f\s+\d/m.test(textSample)) {
          const tris = parseObjToTriangles(textSample);
          if (tris.length > 0) {
            const compiled = serializeTrianglesToBinaryStl(tris, prompt.slice(0, 32));
            return {
              ok: true,
              model,
              stlBuffer: compiled.buffer,
              triangleCount: compiled.triangleCount,
              dimensionsMm: compiled.dimensionsMm,
            };
          }
        }
      }
      lastReason = `Hugging Face ${model} returned unsupported format (${contentType || 'unknown'})`;
    } catch (err) {
      lastReason = err?.name === 'AbortError'
        ? `Hugging Face ${model} timed out`
        : (err?.message || `Hugging Face ${model} error`);
    } finally {
      clearTimeout(timer);
    }
  }

  return { ok: false, reason: lastReason };
}

app.post('/ai/3d/generate', auth, async (req, res) => {
  const prompt = String(req.body?.prompt || '').trim().slice(0, 2000);
  const printerProfile = String(req.body?.printerProfile || 'FDM Filament').trim().slice(0, 60);
  const meshDensity = String(req.body?.meshDensity || 'Medium Mesh').trim().slice(0, 40);

  if (!prompt) {
    return res.status(400).json({ error: '3D model prompt is required.' });
  }

  const hfKey = readSecret(HUGGINGFACE_API_KEY_SECRET, 'HUGGINGFACE_API_KEY');
  const geminiKey = readSecret(GEMINI_API_KEY_SECRET, 'GEMINI_API_KEY');

  // Step 1: Attempt Hugging Face text-to-3D if HUGGINGFACE_API_KEY is available
  const hfAttempt = await tryHuggingFaceTextTo3d(prompt, hfKey);
  if (hfAttempt.ok) {
    return res.json({
      status: 'completed',
      source: 'huggingface',
      model: hfAttempt.model,
      title: `3D Model: ${prompt.slice(0, 28)}`,
      triangleCount: hfAttempt.triangleCount,
      dimensionsMm: hfAttempt.dimensionsMm,
      mimeType: 'model/stl',
      stlBase64: hfAttempt.stlBuffer.toString('base64'),
      scadCode: '',
    });
  }

  // Step 2: Gemini parametric geometry -> real Binary .stl fallback
  if (!geminiKey) {
    return res.status(503).json({
      error: `3D generation unavailable: Hugging Face failed (${hfAttempt.reason}) and GEMINI_API_KEY is not configured on the server.`,
    });
  }

  const cadSystemPrompt = [
    'You are a precision 3D CAD geometry architect designing watertight, 3D-printable parametric assemblies.',
    'Given a user description, design a recognizable, structurally connected 3D object built from 8 to 32 overlapping solid primitives.',
    'Allowed shapes: "box", "cylinder", "cone", "frustum", "sphere", "dome", "torus", "prism".',
    'Coordinate rules: units are millimeters, Z is up, build plate is Z=0, every part must overlap at least one neighbor so it prints as one solid piece, total object fits inside 140mm x 140mm x 140mm.',
    'Return ONLY valid JSON with this exact schema:',
    '{"title":"Short 3D model title","parts":[{"shape":"box|cylinder|cone|frustum|sphere|dome|torus|prism","x":0,"y":0,"z":15,"sx":40,"sy":40,"sz":30,"rx":0,"ry":0,"rz":0,"topRatio":0.7,"tubeRatio":0.25}]}',
    `Printer profile: ${printerProfile}. Mesh density: ${meshDensity}.`,
    `Design this 3D object: ${prompt}`,
  ].join('\n');

  let lastStatus = 502;
  let lastError = `3D generation failed (HF: ${hfAttempt.reason})`;

  for (const model of GEMINI_3D_DESIGN_MODELS) {
    try {
      const resp = await fetch(
        `${GEMINI_API_BASE}/models/${encodeURIComponent(model)}:generateContent`,
        {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json',
            'x-goog-api-key': geminiKey,
          },
          body: JSON.stringify({
            contents: [{ role: 'user', parts: [{ text: cadSystemPrompt }] }],
            generationConfig: {
              responseMimeType: 'application/json',
              temperature: 0.4,
            },
          }),
        }
      );
      const data = await resp.json().catch(() => ({}));
      if (!resp.ok) {
        lastStatus = resp.status;
        lastError = data?.error?.message || `Gemini ${model} failed (HTTP ${resp.status})`;
        continue;
      }

      const rawText = (data?.candidates?.[0]?.content?.parts || [])
        .map((p) => p.text || '')
        .join('')
        .trim();
      const cleaned = rawText
        .replace(/^```(?:json)?/i, '')
        .replace(/```$/i, '')
        .trim();

      const parsed = JSON.parse(cleaned);
      const parts = sanitizeParametricParts(parsed?.parts);
      if (!parts.length) {
        lastError = `Gemini ${model} returned no parametric geometry parts.`;
        continue;
      }

      const title = String(parsed?.title || `3D Print: ${prompt.slice(0, 26)}`).trim().slice(0, 44);
      const compiled = compileParametricPartsToBinaryStl(parts, title, meshDensity);
      if (compiled.triangleCount <= 0) {
        lastError = 'Parametric compiler produced zero valid triangles.';
        continue;
      }

      const scadCode = buildScadFromParts(title, parts);
      return res.json({
        status: 'completed',
        source: 'gemini-parametric',
        model: `${model} (Binary STL)`,
        title,
        triangleCount: compiled.triangleCount,
        dimensionsMm: compiled.dimensionsMm,
        mimeType: 'model/stl',
        stlBase64: compiled.buffer.toString('base64'),
        scadCode,
        hfNote: hfAttempt.reason,
      });
    } catch (err) {
      lastStatus = 502;
      lastError = err?.message || `Error compiling 3D geometry with ${model}`;
    }
  }

  return res.status(lastStatus >= 400 && lastStatus < 600 ? lastStatus : 502).json({
    error: lastError,
  });
});

// ───────── Chat & Audio Transcribe Routes (Preserved + defineSecret) ─────────

app.post('/ai/chat', auth, async (req, res) => {
  const message = String(req.body?.message || '').trim();
  const model = String(req.body?.model || 'gemini-4-hydrogen').trim();
  const systemInstruction = String(req.body?.systemInstruction || '').trim();
  const useGoogleSearch = Boolean(req.body?.useGoogleSearch);
  const useGoogleMaps = Boolean(req.body?.useGoogleMaps);
  const history = Array.isArray(req.body?.history) ? req.body.history : [];

  const geminiKey = readSecret(GEMINI_API_KEY_SECRET, 'GEMINI_API_KEY');
  if (!message) return res.status(400).json({ error: 'message required' });
  if (!geminiKey) return res.status(503).json({ error: 'GEMINI_API_KEY not configured' });

  const contents = [
    ...history.map((h) => ({
      role: h.role === 'model' ? 'model' : 'user',
      parts: [{ text: String(h.text || '') }],
    })),
    { role: 'user', parts: [{ text: message }] },
  ];

  const tools = [];
  if (useGoogleSearch) tools.push({ google_search: {} });
  if (useGoogleMaps) tools.push({ google_maps: {} });

  const effectiveModel = tools.length > 0 ? 'gemini-4-hydrogen' : model;
  try {
    const resp = await fetch(
      `${GEMINI_API_BASE}/models/${encodeURIComponent(effectiveModel)}:generateContent`,
      {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', 'x-goog-api-key': geminiKey },
        body: JSON.stringify({
          contents,
          ...(systemInstruction ? { system_instruction: { parts: [{ text: systemInstruction }] } } : {}),
          ...(tools.length > 0 ? { tools } : {}),
        }),
      }
    );
    const data = await resp.json();
    if (!resp.ok) {
      return res.status(resp.status).json({ error: data?.error?.message || 'Chat request failed' });
    }
    const text = (data?.candidates?.[0]?.content?.parts || [])
      .map((p) => p.text || '')
      .join('')
      .trim();
    return res.json({ model: effectiveModel, text });
  } catch (err) {
    return res.status(500).json({ error: err?.message || 'Chat error' });
  }
});

app.post('/ai/audio/transcribe', auth, async (req, res) => {
  const audioBase64 = String(req.body?.audioBase64 || '').trim();
  const mimeType = String(req.body?.mimeType || 'audio/wav').trim();
  const model = 'gemini-3.5-transcribe';
  const geminiKey = readSecret(GEMINI_API_KEY_SECRET, 'GEMINI_API_KEY');

  if (!audioBase64) return res.status(400).json({ error: 'audioBase64 required' });
  if (!geminiKey) return res.status(503).json({ error: 'GEMINI_API_KEY not configured' });

  try {
    const resp = await fetch(
      `${GEMINI_API_BASE}/models/${model}:generateContent`,
      {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', 'x-goog-api-key': geminiKey },
        body: JSON.stringify({
          contents: [
            {
              role: 'user',
              parts: [
                { inline_data: { mime_type: mimeType, data: audioBase64 } },
                { text: 'Transcribe this audio accurately.' },
              ],
            },
          ],
        }),
      }
    );
    const data = await resp.json();
    if (!resp.ok) {
      return res.status(resp.status).json({ error: data?.error?.message || 'Transcribe failed' });
    }
    const transcript = (data?.candidates?.[0]?.content?.parts || [])
      .map((p) => p.text || '')
      .join('')
      .trim();
    return res.json({ model, transcript });
  } catch (err) {
    return res.status(500).json({ error: err?.message || 'Transcribe error' });
  }
});

app.post('/ai/nvidia/chat', auth, async (req, res) => {
  const message = String(req.body?.message || '').trim().slice(0, 16000);
  const requestedModel = String(req.body?.model || NVIDIA_DEFAULT_MODEL).trim() || NVIDIA_DEFAULT_MODEL;
  const systemInstruction = String(req.body?.systemInstruction || '').trim().slice(0, 4000);
  const history = normalizeChatHistory(req.body?.history);
  const imageBase64 = String(req.body?.imageBase64 || '').trim();
  const imageMimeType = String(req.body?.imageMimeType || 'image/jpeg').trim().toLowerCase();

  if (!NVIDIA_ALLOWED_MODELS.has(requestedModel)) {
    return res.status(400).json({ error: 'Unsupported NVIDIA model requested' });
  }
  if (!message && !imageBase64) {
    return res.status(400).json({ error: 'message or image required' });
  }
  if (imageBase64 && requestedModel !== NVIDIA_VISION_MODEL) {
    return res.status(400).json({ error: 'Image attachments are only supported by Nemotron 3.5 Super VL' });
  }
  if (imageBase64) {
    if (!ALLOWED_IMAGE_MIME_TYPES.has(imageMimeType)) {
      return res.status(400).json({ error: 'Unsupported image MIME type' });
    }
    if (imageBase64.length > 10_000_000 || !/^[A-Za-z0-9+/=\r\n]+$/.test(imageBase64)) {
      return res.status(400).json({ error: 'Invalid image payload' });
    }
  }

  const nvidiaKey = readSecret(NVIDIA_API_KEY_SECRET, 'NVIDIA_API_KEY');
  if (!nvidiaKey) {
    return res.status(503).json({ error: 'NVIDIA_API_KEY not configured on server' });
  }

  const userContent = imageBase64
    ? [
        { type: 'text', text: message || 'Analyze this image and describe what you see.' },
        {
          type: 'image_url',
          image_url: { url: `data:${imageMimeType};base64,${imageBase64.replace(/\s+/g, '')}` },
        },
      ]
    : message;

  const messages = [
    ...(systemInstruction ? [{ role: 'system', content: systemInstruction }] : []),
    ...history,
    { role: 'user', content: userContent },
  ];

  try {
    const upstream = await fetch(NVIDIA_CHAT_COMPLETIONS_URL, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${nvidiaKey}`,
      },
      body: JSON.stringify({
        model: requestedModel,
        messages,
        temperature: 0.7,
        max_tokens: 2048,
        stream: false,
      }),
    });

    const data = await upstream.json().catch(() => ({}));
    if (!upstream.ok) {
      const upstreamMsg = data?.error?.message || data?.detail || data?.message || 'NVIDIA chat request failed';
      return res.status(upstream.status).json({ error: String(upstreamMsg) });
    }

    const text = extractOpenAiContent(data?.choices?.[0]?.message);
    if (!text) {
      return res.status(502).json({ error: 'NVIDIA endpoint returned an empty response' });
    }

    return res.json({ model: requestedModel, provider: 'nvidia', text });
  } catch (err) {
    return res.status(500).json({ error: err?.message || 'NVIDIA chat error' });
  }
});

app.post('/ai/ollama/chat', auth, async (req, res) => {
  const message = String(req.body?.message || '').trim().slice(0, 16000);
  const requestedModel = String(req.body?.model || OLLAMA_DEFAULT_MODEL).trim() || OLLAMA_DEFAULT_MODEL;
  const systemInstruction = String(req.body?.systemInstruction || '').trim().slice(0, 4000);
  const history = normalizeChatHistory(req.body?.history);

  if (!OLLAMA_ALLOWED_MODELS.has(requestedModel)) {
    return res.status(400).json({ error: 'Unsupported Ollama Cloud model requested' });
  }
  if (!message) return res.status(400).json({ error: 'message required' });

  const ollamaKey = readSecret(OLLAMA_API_KEY_SECRET, 'OLLAMA_API_KEY');
  if (!ollamaKey) {
    return res.status(503).json({ error: 'OLLAMA_API_KEY not configured on server' });
  }

  const messages = [
    ...(systemInstruction ? [{ role: 'system', content: systemInstruction }] : []),
    ...history,
    { role: 'user', content: message },
  ];

  try {
    const upstream = await fetch(OLLAMA_CHAT_URL, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${ollamaKey}`,
      },
      body: JSON.stringify({
        model: requestedModel,
        messages,
        stream: false,
      }),
    });

    const data = await upstream.json().catch(() => ({}));
    if (!upstream.ok) {
      const upstreamMsg = data?.error || data?.message || 'Ollama Cloud chat request failed';
      return res.status(upstream.status).json({ error: String(upstreamMsg) });
    }

    const text = String(data?.message?.content || data?.response || '').trim();
    if (!text) {
      return res.status(502).json({ error: 'Ollama Cloud returned an empty response' });
    }
    return res.json({ model: requestedModel, provider: 'ollama', text });
  } catch (err) {
    return res.status(500).json({ error: err?.message || 'Ollama chat error' });
  }
});

exports.api = onRequest(
  {
    timeoutSeconds: 540,
    memory: '1GiB',
    secrets: [
      SUPABASE_URL_SECRET,
      SUPABASE_ANON_KEY_SECRET,
      GEMINI_API_KEY_SECRET,
      OLLAMA_API_KEY_SECRET,
      NVIDIA_API_KEY_SECRET,
      HUGGINGFACE_API_KEY_SECRET,
    ],
  },
  app
);
