package com.example.aiforge

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.ServerAiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.*

// ───────── data ─────────
class Mesh(val v: FloatArray) // triangle soup, 9 floats per triangle, counter-clockwise seen from outside

data class CObj(
    val name: String, val mesh: Mesh, val color: Int,
    val px: Float = 0f, val py: Float = 0f, val pz: Float = 0f,
    val rx: Float = 0f, val ry: Float = 0f, val rz: Float = 0f,   // degrees
    val sx: Float = 1f, val sy: Float = 1f, val sz: Float = 1f    // millimetres for unit primitives
)

private val DEG = (PI / 180.0).toFloat()

private fun CObj.rot(): FloatArray {
    val a = rx * DEG; val b = ry * DEG; val c = rz * DEG
    val ca = cos(a); val sa = sin(a); val cb = cos(b); val sb = sin(b); val cc = cos(c); val sc = sin(c)
    return floatArrayOf(cc * cb, cc * sb * sa - sc * ca, cc * sb * ca + sc * sa,
        sc * cb, sc * sb * sa + cc * ca, sc * sb * ca - cc * sa, -sb, cb * sa, cb * ca)
}

/** Calls f with the 9 world-space floats of every triangle. The array is reused, so copy what you keep. */
private fun CObj.forTris(f: (FloatArray) -> Unit) {
    val m = rot(); val o = FloatArray(9); val v = mesh.v
    var i = 0
    while (i + 8 < v.size) {
        for (k in 0..2) {
            val x = v[i + k * 3] * sx; val y = v[i + k * 3 + 1] * sy; val z = v[i + k * 3 + 2] * sz
            o[k * 3] = m[0] * x + m[1] * y + m[2] * z + px
            o[k * 3 + 1] = m[3] * x + m[4] * y + m[5] * z + py
            o[k * 3 + 2] = m[6] * x + m[7] * y + m[8] * z + pz
        }
        f(o); i += 9
    }
}

class CadState {
    var objs by mutableStateOf(listOf<CObj>())
    var sel by mutableIntStateOf(-1)
    var ver by mutableIntStateOf(0)
    private val undoS = ArrayList<List<CObj>>(); private val redoS = ArrayList<List<CObj>>()
    val canUndo get() = ver >= 0 && undoS.isNotEmpty()
    val canRedo get() = ver >= 0 && redoS.isNotEmpty()
    fun snap() { undoS.add(objs); if (undoS.size > 60) undoS.removeAt(0); redoS.clear(); ver++ }
    fun undo() { if (undoS.isEmpty()) return; redoS.add(objs); objs = undoS.removeAt(undoS.lastIndex); sel = min(sel, objs.lastIndex); ver++ }
    fun redo() { if (redoS.isEmpty()) return; undoS.add(objs); objs = redoS.removeAt(redoS.lastIndex); sel = min(sel, objs.lastIndex); ver++ }
    fun add(o: CObj) { objs = objs + o; sel = objs.lastIndex }
    fun update(f: (CObj) -> CObj) { if (sel in objs.indices) objs = objs.mapIndexed { i, o -> if (i == sel) f(o) else o } }
}

// ───────── primitives (unit size: cube side 1, others 1 wide and 1 tall, centred on the origin) ─────────
private fun p3(x: Float, y: Float, z: Float) = floatArrayOf(x, y, z)
private fun MutableList<Float>.tri(a: FloatArray, b: FloatArray, c: FloatArray) {
    if (a.contentEquals(b) || b.contentEquals(c) || a.contentEquals(c)) return
    for (p in arrayOf(a, b, c)) { add(p[0]); add(p[1]); add(p[2]) }
}
private fun MutableList<Float>.quad(a: FloatArray, b: FloatArray, c: FloatArray, d: FloatArray) { tri(a, b, c); tri(a, c, d) }

private fun cubeMesh(): Mesh {
    val l = ArrayList<Float>(); val h = .5f
    val X = p3(1f, 0f, 0f); val Y = p3(0f, 1f, 0f); val Z = p3(0f, 0f, 1f)
    fun neg(a: FloatArray) = p3(-a[0], -a[1], -a[2])
    fun at(n: FloatArray, u: FloatArray, v: FloatArray, su: Float, sv: Float) =
        p3((n[0] + su * u[0] + sv * v[0]) * h, (n[1] + su * u[1] + sv * v[1]) * h, (n[2] + su * u[2] + sv * v[2]) * h)
    for ((n, uv) in listOf(X to (Y to Z), Y to (Z to X), Z to (X to Y), neg(X) to (Z to Y), neg(Y) to (X to Z), neg(Z) to (Y to X))) {
        val (u, v) = uv
        l.quad(at(n, u, v, -1f, -1f), at(n, u, v, 1f, -1f), at(n, u, v, 1f, 1f), at(n, u, v, -1f, 1f))
    }
    return Mesh(l.toFloatArray())
}

private fun sphereMesh(): Mesh {
    val l = ArrayList<Float>(); val rings = 14; val segs = 28; val r = .5f
    val pts = Array(rings + 1) { i ->
        Array(segs + 1) { j ->
            val th = PI.toFloat() * i / rings; val ph = 2f * PI.toFloat() * (j % segs) / segs
            if (i == 0) p3(0f, 0f, r) else if (i == rings) p3(0f, 0f, -r)
            else p3(r * sin(th) * cos(ph), r * sin(th) * sin(ph), r * cos(th))
        }
    }
    for (i in 0 until rings) for (j in 0 until segs) l.quad(pts[i][j], pts[i + 1][j], pts[i + 1][j + 1], pts[i][j + 1])
    return Mesh(l.toFloatArray())
}

private fun roundMesh(cone: Boolean): Mesh {
    val l = ArrayList<Float>(); val segs = 32; val r = .5f
    fun ring(j: Int, z: Float) = p3(r * cos(2f * PI.toFloat() * j / segs), r * sin(2f * PI.toFloat() * j / segs), z)
    val top = p3(0f, 0f, .5f); val bot = p3(0f, 0f, -.5f)
    for (j in 0 until segs) {
        val a = ring(j, -.5f); val b = ring(j + 1, -.5f)
        if (cone) l.tri(a, b, top) else l.quad(a, b, ring(j + 1, .5f), ring(j, .5f))
        if (!cone) l.tri(top, ring(j, .5f), ring(j + 1, .5f))
        l.tri(bot, b, a)
    }
    return Mesh(l.toFloatArray())
}

val CadCube = cubeMesh(); val CadSphere = sphereMesh(); val CadCyl = roundMesh(false); val CadCone = roundMesh(true)
private val palette = listOf(0xFF9AA7B5, 0xFF3EE05A, 0xFF2F7BFF, 0xFFFF6B6B, 0xFFFFC53D, 0xFFB86BFF, 0xFFFFFFFF).map { it.toInt() }

private fun prim(name: String, m: Mesh, size: Float, flat: Boolean = false) =
    CObj(name, m, palette[0], pz = size / 2f, sx = size, sy = size, sz = size)

// ───────── file import / export ─────────
private fun parseStl(b: ByteArray): FloatArray? {
    if (b.size > 84) {
        val bb = ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN)
        val n = bb.getInt(80)
        if (n > 0 && 84L + 50L * n == b.size.toLong()) {
            val out = FloatArray(n * 9)
            for (i in 0 until n) { val base = 84 + i * 50 + 12; for (k in 0 until 9) out[i * 9 + k] = bb.getFloat(base + k * 4) }
            return out
        }
    }
    val out = ArrayList<Float>()
    for (line in String(b).lineSequence()) {
        val t = line.trim()
        if (t.startsWith("vertex")) { val p = t.split(Regex("\\s+")); if (p.size >= 4) { out.add(p[1].toFloat()); out.add(p[2].toFloat()); out.add(p[3].toFloat()) } }
    }
    return if (out.size >= 9 && out.size % 9 == 0) out.toFloatArray() else null
}

private fun parseObj(text: String): FloatArray? {
    val vs = ArrayList<Float>(); val out = ArrayList<Float>()
    for (line in text.lineSequence()) {
        val p = line.trim().split(Regex("\\s+"))
        if (p.isNotEmpty() && p[0] == "v" && p.size >= 4) { vs.add(p[1].toFloat()); vs.add(p[2].toFloat()); vs.add(p[3].toFloat()) }
        else if (p.isNotEmpty() && p[0] == "f" && p.size >= 4) {
            val n = vs.size / 3
            val idx = p.drop(1).map { s -> val i = s.substringBefore('/').toInt(); if (i < 0) n + i else i - 1 }
            for (k in 1 until idx.size - 1) for (j in intArrayOf(idx[0], idx[k], idx[k + 1])) { out.add(vs[j * 3]); out.add(vs[j * 3 + 1]); out.add(vs[j * 3 + 2]) }
        }
    }
    return if (out.size >= 9) out.toFloatArray() else null
}

/** centre on the bed: middle of X and Y at zero, lowest point at Z = 0 */
private fun settle(v: FloatArray): FloatArray {
    var x0 = Float.MAX_VALUE; var x1 = -Float.MAX_VALUE; var y0 = x0; var y1 = x1; var z0 = x0
    for (i in v.indices step 3) { x0 = min(x0, v[i]); x1 = max(x1, v[i]); y0 = min(y0, v[i + 1]); y1 = max(y1, v[i + 1]); z0 = min(z0, v[i + 2]) }
    val cx = (x0 + x1) / 2f; val cy = (y0 + y1) / 2f
    return FloatArray(v.size) { i -> when (i % 3) { 0 -> v[i] - cx; 1 -> v[i] - cy; else -> v[i] - z0 } }
}

private fun stlBytes(objs: List<CObj>): ByteArray {
    var n = 0; objs.forEach { n += it.mesh.v.size / 9 }
    val bb = ByteBuffer.allocate(84 + 50 * n).order(ByteOrder.LITTLE_ENDIAN)
    bb.position(80); bb.putInt(n)
    objs.forEach { o -> o.forTris { t ->
        val ux = t[3] - t[0]; val uy = t[4] - t[1]; val uz = t[5] - t[2]
        val vx = t[6] - t[0]; val vy = t[7] - t[1]; val vz = t[8] - t[2]
        var nx = uy * vz - uz * vy; var ny = uz * vx - ux * vz; var nz = ux * vy - uy * vx
        val ln = sqrt(nx * nx + ny * ny + nz * nz).let { if (it < 1e-12f) 1f else it }
        nx /= ln; ny /= ln; nz /= ln
        bb.putFloat(nx); bb.putFloat(ny); bb.putFloat(nz)
        for (k in 0 until 9) bb.putFloat(t[k])
        bb.putShort(0)
    } }
    return bb.array()
}

// ───────── print check and measurements ─────────
private fun analyze(objs: List<CObj>): String {
    if (objs.isEmpty()) return "Nothing in the scene yet."
    val ids = HashMap<Long, Int>(); val dir = HashMap<Long, Int>()
    var vol = 0.0; var tris = 0
    var x0 = Float.MAX_VALUE; var y0 = x0; var z0 = x0; var x1 = -x0; var y1 = -x0; var z1 = -x0
    fun id(x: Float, y: Float, z: Float): Int {
        val k = ((x * 1000).roundToLong() * 73856093L) xor ((y * 1000).roundToLong() * 19349663L) xor ((z * 1000).roundToLong() * 83492791L)
        return ids.getOrPut(k) { ids.size }
    }
    for (o in objs) o.forTris { t ->
        tris++
        for (k in 0..2) { x0 = min(x0, t[k * 3]); x1 = max(x1, t[k * 3]); y0 = min(y0, t[k * 3 + 1]); y1 = max(y1, t[k * 3 + 1]); z0 = min(z0, t[k * 3 + 2]); z1 = max(z1, t[k * 3 + 2]) }
        vol += (t[0] * (t[4] * t[8] - t[5] * t[7]) + t[1] * (t[5] * t[6] - t[3] * t[8]) + t[2] * (t[3] * t[7] - t[4] * t[6])) / 6.0
        val a = id(t[0], t[1], t[2]); val b = id(t[3], t[4], t[5]); val c = id(t[6], t[7], t[8])
        for ((p, q) in listOf(a to b, b to c, c to a)) dir.merge((p.toLong() shl 32) or q.toLong(), 1, Int::plus)
    }
    var open = 0; var nonMan = 0
    for ((k, c) in dir) {
        val rev = ((k and 0xFFFFFFFFL) shl 32) or (k shr 32)
        if (!dir.containsKey(rev)) open++
        if (c > 1) nonMan++
    }
    val cm3 = abs(vol) / 1000.0
    val sb = StringBuilder()
    sb.append("Size  %.1f x %.1f x %.1f mm\n".format(x1 - x0, y1 - y0, z1 - z0))
    sb.append("Triangles  $tris   Volume  %.2f cm3\n".format(cm3))
    sb.append("Solid PLA weight  about %.1f g (real prints weigh less with infill)\n".format(cm3 * 1.24))
    sb.append(if (open == 0 && nonMan == 0) "Watertight: yes\n" else "Watertight: NO ($open open edges, $nonMan shared edges). Slicers may fail or leave gaps.\n")
    if (vol < 0) sb.append("Normals look inverted (negative volume).\n")
    if (z0 > .1f) sb.append("Floating %.1f mm above the bed. Use Ground.\n".format(z0))
    if (z0 < -.1f) sb.append("%.1f mm below the bed. Use Ground.\n".format(-z0))
    if (max(x1 - x0, y1 - y0) > 256f || z1 - z0 > 256f) sb.append("Bigger than a typical 256 mm print bed.\n")
    if (objs.size > 1) sb.append("Note: overlapping parts are counted separately, not merged.\n")
    return sb.toString().trim()
}

// ───────── AI builder: assembles basic shapes from a description ─────────
private object CadAi {
    data class BuildResult(
        val parts: List<CObj>,
        val diagnosticNote: String? = null
    )

    suspend fun build(desc: String): BuildResult {
        val mode = com.example.ai.AiProviderManager.currentRoutingMode()
        if (mode == com.example.ai.AiRoutingMode.LOCAL_ENGINE || ServerAiClient.isRobolectricRuntime()) {
            return BuildResult(
                parts = buildParametricLocalAssembly(desc),
                diagnosticNote = "Built via Local CAD Engine"
            )
        }

        val serverRes = ServerAiClient.generate3dStl(prompt = desc)
        val parsedVerts = parseStl(serverRes.stlBytes)
            ?: throw IllegalStateException("Server returned invalid STL geometry (${serverRes.stlBytes.size} bytes).")
        val settledVerts = settle(parsedVerts)
        val generatedObj = CObj(
            name = serverRes.title.ifBlank { "AI 3D Model" },
            mesh = Mesh(settledVerts),
            color = palette[1],
            sx = 1f,
            sy = 1f,
            sz = 1f
        )
        val sourceLabel = if (serverRes.source == "huggingface") "Hugging Face 3D" else serverRes.modelUsed
        return BuildResult(
            parts = listOf(generatedObj),
            diagnosticNote = "Generated ${serverRes.triangleCount} triangles (${serverRes.dimensionsMm}) via $sourceLabel"
        )
    }

    private fun buildParametricLocalAssembly(desc: String): List<CObj> {
        val lower = desc.lowercase()
        return when {
            lower.contains("rocket") || lower.contains("tower") -> listOf(
                CObj("Core Fuselage", CadCyl, palette[2], pz = 30f, sx = 20f, sy = 20f, sz = 55f),
                CObj("Nose Cone", CadCone, palette[3], pz = 66f, sx = 20f, sy = 20f, sz = 18f),
                CObj("Fin Port", CadCube, palette[4], px = -14f, pz = 10f, ry = 15f, sx = 12f, sy = 3f, sz = 20f),
                CObj("Fin Starboard", CadCube, palette[4], px = 14f, pz = 10f, ry = -15f, sx = 12f, sy = 3f, sz = 20f),
                CObj("Base Ring", CadCyl, palette[0], pz = 3f, sx = 26f, sy = 26f, sz = 6f)
            )
            lower.contains("helmet") || lower.contains("head") || lower.contains("mech") -> listOf(
                CObj("Cranium Dome", CadSphere, palette[0], pz = 28f, sx = 36f, sy = 40f, sz = 36f),
                CObj("Visor Shield", CadCube, palette[2], py = 17f, pz = 26f, sx = 28f, sy = 8f, sz = 12f),
                CObj("Jaw Collar", CadCyl, palette[1], pz = 10f, sx = 32f, sy = 34f, sz = 14f),
                CObj("Antenna L", CadCyl, palette[4], px = -20f, pz = 32f, sx = 4f, sy = 4f, sz = 20f),
                CObj("Antenna R", CadCyl, palette[4], px = 20f, pz = 32f, sx = 4f, sy = 4f, sz = 20f)
            )
            else -> listOf(
                CObj("Drone Chassis", CadCube, palette[0], pz = 14f, sx = 34f, sy = 26f, sz = 12f),
                CObj("Sensor Core", CadSphere, palette[2], pz = 22f, sx = 14f, sy = 14f, sz = 10f),
                CObj("Arm FL", CadCyl, palette[1], px = -22f, py = 18f, pz = 16f, sx = 6f, sy = 6f, sz = 18f),
                CObj("Arm FR", CadCyl, palette[1], px = 22f, py = 18f, pz = 16f, sx = 6f, sy = 6f, sz = 18f),
                CObj("Arm RL", CadCyl, palette[1], px = -22f, py = -18f, pz = 16f, sx = 6f, sy = 6f, sz = 18f),
                CObj("Arm RR", CadCyl, palette[1], px = 22f, py = -18f, pz = 16f, sx = 6f, sy = 6f, sz = 18f)
            )
        }
    }
}

// ───────── camera and software renderer ─────────
private class Cam(yaw: Float, pitch: Float, val dist: Float, val tz: Float) {
    val cp = cos(pitch)
    val ex = dist * cp * cos(yaw); val ey = dist * cp * sin(yaw); val ez = tz + dist * sin(pitch)
    val fx = -cp * cos(yaw); val fy = -cp * sin(yaw); val fz = -sin(pitch)
    val rx = -sin(yaw); val ry = cos(yaw)                       // right vector (z is 0)
    val ux = ry * fz; val uy = -rx * fz; val uz = rx * fy - ry * fx // right x forward
    fun proj(x: Float, y: Float, z: Float, cx: Float, cy: Float, focal: Float, out: FloatArray): Boolean {
        val dx = x - ex; val dy = y - ey; val dz = z - ez
        val zc = dx * fx + dy * fy + dz * fz
        if (zc < 2f) return false
        out[0] = cx + (dx * rx + dy * ry) / zc * focal
        out[1] = cy - (dx * ux + dy * uy + dz * uz) / zc * focal
        return true
    }
}

private fun DrawScope.drawScene(objs: List<CObj>, sel: Int, cam: Cam, gizmo: Boolean) {
    val focal = size.width * 1.2f; val cx = size.width / 2f; val cy = size.height / 2f
    val o = FloatArray(2)
    fun line(ax: Float, ay: Float, az: Float, bx: Float, by: Float, bz: Float, c: Color, w: Float) {
        if (!cam.proj(ax, ay, az, cx, cy, focal, o)) return
        val x1 = o[0]; val y1 = o[1]
        if (cam.proj(bx, by, bz, cx, cy, focal, o)) drawLine(c, Offset(x1, y1), Offset(o[0], o[1]), w)
    }
    for (i in -5..5) {
        val c = if (i == 0) Color(0x66FFFFFF) else Color(0x33FFFFFF)
        line(i * 25f, -125f, 0f, i * 25f, 125f, 0f, c, 1.2f); line(-125f, i * 25f, 0f, 125f, i * 25f, 0f, c, 1.2f)
    }
    line(0f, 0f, 0f, 60f, 0f, 0f, Color(0xFFFF5A5A), 3f)
    line(0f, 0f, 0f, 0f, 60f, 0f, Color(0xFF5AFF7A), 3f)
    line(0f, 0f, 0f, 0f, 0f, 60f, Color(0xFF5A9BFF), 3f)

    val total = objs.sumOf { it.mesh.v.size / 9 }
    val step = max(1, ceil(total / 7000f).toInt())
    val cap = total / step + objs.size + 2
    val dep = FloatArray(cap); val sp = FloatArray(cap * 6); val col = IntArray(cap)
    var n = 0
    val lx = -cam.fx * .8f + cam.ux * .5f - cam.rx * .4f
    val ly = -cam.fy * .8f + cam.uy * .5f - cam.ry * .4f
    val lz = -cam.fz * .8f + cam.uz * .5f
    val ll = sqrt(lx * lx + ly * ly + lz * lz)
    for ((oi, ob) in objs.withIndex()) {
        val r0 = (ob.color shr 16) and 255; val g0 = (ob.color shr 8) and 255; val b0 = ob.color and 255
        val isSel = oi == sel
        var ti = 0
        ob.forTris { t ->
            if (ti++ % step == 0 && n < cap) {
                val ux = t[3] - t[0]; val uy = t[4] - t[1]; val uz = t[5] - t[2]
                val vx = t[6] - t[0]; val vy = t[7] - t[1]; val vz = t[8] - t[2]
                var nx = uy * vz - uz * vy; var ny = uz * vx - ux * vz; var nz = ux * vy - uy * vx
                val ln = sqrt(nx * nx + ny * ny + nz * nz)
                if (ln > 1e-9f) {
                    nx /= ln; ny /= ln; nz /= ln
                    if (nx * (cam.ex - t[0]) + ny * (cam.ey - t[1]) + nz * (cam.ez - t[2]) > 0f &&
                        cam.proj(t[0], t[1], t[2], cx, cy, focal, o)) {
                        sp[n * 6] = o[0]; sp[n * 6 + 1] = o[1]
                        if (cam.proj(t[3], t[4], t[5], cx, cy, focal, o)) {
                            sp[n * 6 + 2] = o[0]; sp[n * 6 + 3] = o[1]
                            if (cam.proj(t[6], t[7], t[8], cx, cy, focal, o)) {
                                sp[n * 6 + 4] = o[0]; sp[n * 6 + 5] = o[1]
                                val bucket = ((.22f + .78f * max(0f, (nx * lx + ny * ly + nz * lz) / ll)) * 10f).toInt()
                                val k = bucket / 10f + .05f
                                var r = (r0 * k); var g = (g0 * k); var b = (b0 * k)
                                if (isSel) { r = r * .7f + 0x4D * .3f; g = g * .7f + 0xF3 * .3f; b = b * .7f + 0xFF * .3f }
                                col[n] = (0xFF shl 24) or (r.toInt().coerceIn(0, 255) shl 16) or (g.toInt().coerceIn(0, 255) shl 8) or b.toInt().coerceIn(0, 255)
                                dep[n] = ((t[0] + t[3] + t[6]) / 3f - cam.ex) * cam.fx + ((t[1] + t[4] + t[7]) / 3f - cam.ey) * cam.fy + ((t[2] + t[5] + t[8]) / 3f - cam.ez) * cam.fz
                                n++
                            }
                        }
                    }
                }
            }
        }
    }
    val order = (0 until n).sortedByDescending { dep[it] }
    val path = Path(); var cur = 0; var has = false
    fun flush() { if (has) { drawPath(path, Color(cur)); drawPath(path, Color(cur), style = Stroke(.8f)); path.reset() } }
    for (i in order) {
        if (has && col[i] != cur) flush()
        cur = col[i]; has = true
        path.moveTo(sp[i * 6], sp[i * 6 + 1]); path.lineTo(sp[i * 6 + 2], sp[i * 6 + 3]); path.lineTo(sp[i * 6 + 4], sp[i * 6 + 5]); path.close()
    }
    flush()
    if (gizmo && sel in objs.indices) {
        val s = objs[sel]
        line(s.px, s.py, s.pz, s.px + 40f, s.py, s.pz, Color(0xFFFF5A5A), 4f)
        line(s.px, s.py, s.pz, s.px, s.py + 40f, s.pz, Color(0xFF5AFF7A), 4f)
        line(s.px, s.py, s.pz, s.px, s.py, s.pz + 40f, Color(0xFF5A9BFF), 4f)
    }
}

// ───────── screen ─────────
@Composable
fun CadScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state = remember { CadState() }
    var yaw by remember { mutableFloatStateOf(0.8f) }
    var pitch by remember { mutableFloatStateOf(0.6f) }
    var dist by remember { mutableFloatStateOf(250f) }
    var tz by remember { mutableFloatStateOf(20f) }
    var aiPrompt by remember { mutableStateOf("") }
    var isAiBusy by remember { mutableStateOf(false) }
    var analysisText by remember { mutableStateOf("") }
    var cadStatusMessage by remember { mutableStateOf<String?>(null) }
    var cadErrorMessage by remember { mutableStateOf<String?>(null) }
    var showExportDialog by remember { mutableStateOf(false) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            scope.launch(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        val bytes = stream.readBytes()
                        val v = parseStl(bytes) ?: parseObj(String(bytes))
                        if (v != null) {
                            val settled = settle(v)
                            withContext(Dispatchers.Main) {
                                state.snap()
                                state.add(CObj("Imported Model", Mesh(settled), palette[1], sx = 50f, sy = 50f, sz = 50f))
                                cadStatusMessage = "Imported 3D model (${settled.size / 9} triangles)"
                                cadErrorMessage = null
                            }
                        } else {
                            withContext(Dispatchers.Main) {
                                cadErrorMessage = "Could not parse STL or OBJ file."
                            }
                        }
                    }
                }.onFailure { e ->
                    withContext(Dispatchers.Main) {
                        cadErrorMessage = "Import failed: ${e.localizedMessage ?: "Unknown error"}"
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D1117))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Top Toolbar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(onClick = { state.undo() }, enabled = state.canUndo) {
                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo", tint = if (state.canUndo) Color.White else Color.Gray)
                }
                IconButton(onClick = { state.redo() }, enabled = state.canRedo) {
                    Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo", tint = if (state.canRedo) Color.White else Color.Gray)
                }
                IconButton(onClick = { importLauncher.launch("*/*") }) {
                    Icon(Icons.Default.FolderOpen, contentDescription = "Import", tint = Color.Cyan)
                }
                IconButton(onClick = { showExportDialog = true }) {
                    Icon(Icons.Default.Download, contentDescription = "Export STL", tint = Color.Green)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(onClick = { analysisText = analyze(state.objs) }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1F6FEB))) {
                    Text("Print Check", fontSize = 12.sp)
                }
                Button(
                    onClick = {
                        scope.launch {
                            isAiBusy = true
                            cadErrorMessage = null
                            cadStatusMessage = null
                            try {
                                val res = CadAi.build(aiPrompt.ifBlank { "Futuristic cybernetic drone base" })
                                state.snap()
                                res.parts.forEach { state.add(it) }
                                cadStatusMessage = res.diagnosticNote ?: "Generated ${res.parts.size} CAD primitives"
                            } catch (e: kotlinx.coroutines.CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                cadErrorMessage = e.message ?: "CAD AI build failed"
                            } finally {
                                isAiBusy = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8957E5)),
                    enabled = !isAiBusy
                ) {
                    Text(if (isAiBusy) "AI Building..." else "Build with AI", fontSize = 12.sp)
                }
            }
        }

        cadErrorMessage?.let { err ->
            Text(text = "CAD Error: $err", color = Color(0xFFFF5A5A), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        cadStatusMessage?.let { msg ->
            Text(text = msg, color = Color(0xFF3EE05A), fontSize = 12.sp)
        }

        // AI Prompt Input
        OutlinedTextField(
            value = aiPrompt,
            onValueChange = { aiPrompt = it },
            placeholder = { Text("Describe 3D model to generate...", color = com.example.ui.theme.TextMuted) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = com.example.ui.theme.ChatInputBoxSurface,
                unfocusedContainerColor = com.example.ui.theme.ChatInputBoxSurface,
                focusedTextColor = com.example.ui.theme.TextPrimary,
                unfocusedTextColor = com.example.ui.theme.TextSecondary,
                cursorColor = com.example.ui.theme.SolidEdgeGlow,
                focusedBorderColor = com.example.ui.theme.SolidEdgeGlow,
                unfocusedBorderColor = com.example.ui.theme.SolidEdgeGlow.copy(alpha = 0.65f)
            )
        )

        // 3D Viewport Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF161B22))
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        var zoom = 1f
                        var pan = Offset.Zero
                        do {
                            val event = awaitPointerEvent()
                            val z = event.calculateZoom()
                            val p = event.calculatePan()
                            if (z != 1f) {
                                zoom *= z
                                dist = (dist / z).coerceIn(50f, 1000f)
                            }
                            if (p != Offset.Zero) {
                                yaw -= p.x * 0.005f
                                pitch = (pitch + p.y * 0.005f).coerceIn(-1.5f, 1.5f)
                            }
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        } while (event.changes.any { it.pressed })
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawScene(state.objs, state.sel, Cam(yaw, pitch, dist, tz), true)
            }

            if (analysisText.isNotBlank()) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(8.dp)
                        .fillMaxWidth(0.9f),
                    color = Color(0xEE21262D),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Color(0xFF30363D))
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Printability Analysis", color = Color.Green, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            IconButton(onClick = { analysisText = "" }, modifier = Modifier.size(16.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.Gray)
                            }
                        }
                        Text(analysisText, color = Color.White, fontSize = 11.sp)
                    }
                }
            }
        }

        // Primitive Addition & Selected Object Properties
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(onClick = { state.snap(); state.add(prim("Cube", CadCube, 20f)) }) { Text("+ Cube") }
            Button(onClick = { state.snap(); state.add(prim("Sphere", CadSphere, 20f)) }) { Text("+ Sphere") }
            Button(onClick = { state.snap(); state.add(prim("Cylinder", CadCyl, 20f)) }) { Text("+ Cylinder") }
            Button(onClick = { state.snap(); state.add(prim("Cone", CadCone, 20f)) }) { Text("+ Cone") }
        }

        if (state.sel in state.objs.indices) {
            val o = state.objs[state.sel]
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF161B22))
            ) {
                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Selected: ${o.name}", color = Color.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(onClick = { state.snap(); state.objs = state.objs.filterIndexed { i, _ -> i != state.sel }; state.sel = -1 }, colors = ButtonDefaults.buttonColors(containerColor = Color.Red)) {
                            Text("Delete", fontSize = 10.sp)
                        }
                        Button(onClick = { state.snap(); state.update { it.copy(sz = it.sz + 5f) } }) { Text("Scale +", fontSize = 10.sp) }
                        Button(onClick = { state.snap(); state.update { it.copy(rz = it.rz + 45f) } }) { Text("Rotate Z", fontSize = 10.sp) }
                    }
                }
            }
        }
    }

    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text("Export STL") },
            text = { Text("Download STL mesh file of the 3D scene for 3D printing.") },
            confirmButton = {
                Button(onClick = {
                    showExportDialog = false
                    if (state.objs.isEmpty()) {
                        cadErrorMessage = "Add or generate 3D parts before exporting STL."
                        return@Button
                    }
                    scope.launch(Dispatchers.IO) {
                        val exportRes = runCatching {
                            val bytes = stlBytes(state.objs)
                            val creationsDir = java.io.File(context.filesDir, "creations").apply { mkdirs() }
                            val ts = System.currentTimeMillis()
                            val stlFile = java.io.File(creationsDir, "cad_export_${ts}.stl")
                            stlFile.writeBytes(bytes)
                            val creation = com.example.data.local.Creation(
                                title = "CAD Export ${state.objs.firstOrNull()?.name ?: "Model"}",
                                type = "MODEL_3D",
                                prompt = aiPrompt.ifBlank { "Custom CAD Assembly (${state.objs.size} parts)" },
                                timestamp = ts,
                                localFilePath = stlFile.absolutePath,
                                parameters = "${bytes.size} bytes binary STL",
                                previewColorHex = "#00F0FF",
                                isSynced = false
                            )
                            com.example.data.local.CreationDatabase.getDatabase(context).creationDao().insertCreation(creation)
                            stlFile
                        }
                        withContext(Dispatchers.Main) {
                            exportRes.fold(
                                onSuccess = { f ->
                                    cadErrorMessage = null
                                    cadStatusMessage = "Exported STL to ${f.name} (${f.length()} bytes) & Library"
                                },
                                onFailure = { e ->
                                    cadErrorMessage = "Export failed: ${e.message ?: "IO error"}"
                                }
                            )
                        }
                    }
                }) { Text("Confirm Export") }
            },
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) { Text("Cancel") }
            }
        )
    }
}
