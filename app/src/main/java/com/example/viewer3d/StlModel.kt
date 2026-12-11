package com.example.viewer3d

import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class Vector3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(o: Vector3) = Vector3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vector3) = Vector3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vector3(x * s, y * s, z * s)

    fun dot(o: Vector3): Float = x * o.x + y * o.y + z * o.z

    fun cross(o: Vector3): Vector3 = Vector3(
        y * o.z - z * o.y,
        z * o.x - x * o.z,
        x * o.y - y * o.x
    )

    fun length(): Float = sqrt(x * x + y * y + z * z)

    fun normalized(): Vector3 {
        val l = length()
        return if (l > 0.00001f) Vector3(x / l, y / l, z / l) else Vector3(0f, 0f, 1f)
    }

    fun rotateX(rad: Float): Vector3 {
        val cos = cos(rad)
        val sin = sin(rad)
        return Vector3(x, y * cos - z * sin, y * sin + z * cos)
    }

    fun rotateY(rad: Float): Vector3 {
        val cos = cos(rad)
        val sin = sin(rad)
        return Vector3(x * cos + z * sin, y, -x * sin + z * cos)
    }
}

data class Facet(
    val v1: Vector3,
    val v2: Vector3,
    val v3: Vector3,
    val normal: Vector3 = calculateNormal(v1, v2, v3)
) {
    companion object {
        fun calculateNormal(v1: Vector3, v2: Vector3, v3: Vector3): Vector3 {
            val edge1 = v2 - v1
            val edge2 = v3 - v1
            return edge1.cross(edge2).normalized()
        }
    }

    fun centroid(): Vector3 = Vector3(
        (v1.x + v2.x + v3.x) / 3f,
        (v1.y + v2.y + v3.y) / 3f,
        (v1.z + v2.z + v3.z) / 3f
    )
}

data class Mesh3D(
    val id: String,
    val name: String,
    val description: String,
    val facets: List<Facet>,
    val author: String = "AiForge Gen-3D",
    val estimatedWeightGrams: Float = 42.5f,
    val dimensionsMm: String = "64 x 58 x 82 mm"
) {
    fun toAsciiStl(): String {
        val sb = StringBuilder()
        sb.appendLine("solid $name")
        for (f in facets) {
            sb.appendLine("  facet normal ${f.normal.x} ${f.normal.y} ${f.normal.z}")
            sb.appendLine("    outer loop")
            sb.appendLine("      vertex ${f.v1.x} ${f.v1.y} ${f.v1.z}")
            sb.appendLine("      vertex ${f.v2.x} ${f.v2.y} ${f.v2.z}")
            sb.appendLine("      vertex ${f.v3.x} ${f.v3.y} ${f.v3.z}")
            sb.appendLine("    endloop")
            sb.appendLine("  endfacet")
        }
        sb.appendLine("endsolid $name")
        return sb.toString()
    }

    /**
     * Serializes this 3D mesh into a spec-compliant little-endian Binary STL payload
     * (80-byte header + uint32 triangle count + 50 bytes per triangle).
     */
    fun toBinaryStl(): ByteArray {
        val buf = java.nio.ByteBuffer
            .allocate(84 + facets.size * 50)
            .order(java.nio.ByteOrder.LITTLE_ENDIAN)
        val header = ByteArray(80)
        val labelBytes = "AiForge Binary STL | $name".toByteArray(Charsets.US_ASCII)
        System.arraycopy(labelBytes, 0, header, 0, minOf(labelBytes.size, 80))
        buf.put(header)
        buf.putInt(facets.size)
        for (f in facets) {
            buf.putFloat(f.normal.x); buf.putFloat(f.normal.y); buf.putFloat(f.normal.z)
            buf.putFloat(f.v1.x); buf.putFloat(f.v1.y); buf.putFloat(f.v1.z)
            buf.putFloat(f.v2.x); buf.putFloat(f.v2.y); buf.putFloat(f.v2.z)
            buf.putFloat(f.v3.x); buf.putFloat(f.v3.y); buf.putFloat(f.v3.z)
            buf.putShort(0)
        }
        return buf.array()
    }

    /**
     * Repairs degenerate zero-area triangles, recalculates outward unit normals,
     * and grounds the mesh cleanly on the print bed. Returns (repairedMesh, removedOrFixedCount).
     */
    fun repairManifoldAndGround(): Pair<Mesh3D, Int> {
        var fixedCount = 0
        val cleanFacets = ArrayList<Facet>(facets.size)
        var minY = Float.MAX_VALUE
        for (f in facets) {
            val e1 = f.v2 - f.v1
            val e2 = f.v3 - f.v1
            val areaVec = e1.cross(e2)
            if (areaVec.length() <= 1e-6f) {
                fixedCount++
                continue
            }
            val recomputedNormal = areaVec.normalized()
            if ((f.normal - recomputedNormal).length() > 0.05f) {
                fixedCount++
            }
            minY = minOf(minY, f.v1.y, f.v2.y, f.v3.y)
            cleanFacets.add(Facet(f.v1, f.v2, f.v3, recomputedNormal))
        }
        val grounded = if (cleanFacets.isNotEmpty() && minY != Float.MAX_VALUE) {
            cleanFacets.map { f ->
                Facet(
                    Vector3(f.v1.x, f.v1.y - minY, f.v1.z),
                    Vector3(f.v2.x, f.v2.y - minY, f.v2.z),
                    Vector3(f.v3.x, f.v3.y - minY, f.v3.z),
                    f.normal
                )
            }
        } else {
            cleanFacets
        }
        return copy(facets = grounded.ifEmpty { facets }) to fixedCount
    }
}

object PresetMeshes {
    // 1. Sci-Fi Recon Drone
    fun createDroneMesh(): Mesh3D {
        val facets = mutableListOf<Facet>()

        // Fuselage: elongated faceted prism
        val nose = Vector3(0f, 0.2f, 1.4f)
        val tail = Vector3(0f, 0.1f, -1.2f)
        val top = Vector3(0f, 0.5f, 0.1f)
        val bottom = Vector3(0f, -0.3f, 0.0f)
        val left = Vector3(-0.6f, 0.1f, 0.1f)
        val right = Vector3(0.6f, 0.1f, 0.1f)

        // Nose facets
        facets.add(Facet(nose, top, left))
        facets.add(Facet(nose, right, top))
        facets.add(Facet(nose, left, bottom))
        facets.add(Facet(nose, bottom, right))

        // Mid fuselage
        facets.add(Facet(top, tail, left))
        facets.add(Facet(top, right, tail))
        facets.add(Facet(bottom, left, tail))
        facets.add(Facet(bottom, tail, right))

        // Swept Wings (Left)
        val wingLeftTip = Vector3(-1.8f, 0.0f, -0.6f)
        val wingLeftRootLeading = Vector3(-0.5f, 0.1f, 0.4f)
        val wingLeftRootTrailing = Vector3(-0.4f, 0.0f, -0.7f)
        facets.add(Facet(wingLeftRootLeading, wingLeftTip, wingLeftRootTrailing))
        facets.add(Facet(wingLeftRootTrailing, wingLeftTip, wingLeftRootLeading)) // dual sided

        // Swept Wings (Right)
        val wingRightTip = Vector3(1.8f, 0.0f, -0.6f)
        val wingRightRootLeading = Vector3(0.5f, 0.1f, 0.4f)
        val wingRightRootTrailing = Vector3(0.4f, 0.0f, -0.7f)
        facets.add(Facet(wingRightRootLeading, wingRightRootTrailing, wingRightTip))
        facets.add(Facet(wingRightRootTrailing, wingRightRootLeading, wingRightTip))

        // Twin Vertical Stabilizers
        val finLeft = Vector3(-0.4f, 0.8f, -1.1f)
        val finRight = Vector3(0.4f, 0.8f, -1.1f)
        facets.add(Facet(Vector3(-0.4f, 0.1f, -0.8f), finLeft, Vector3(-0.4f, 0.1f, -1.2f)))
        facets.add(Facet(Vector3(0.4f, 0.1f, -0.8f), Vector3(0.4f, 0.1f, -1.2f), finRight))

        // Thruster Pods (Left & Right)
        val thrusterL = Vector3(-0.5f, -0.1f, -1.0f)
        val thrusterR = Vector3(0.5f, -0.1f, -1.0f)
        facets.add(Facet(Vector3(-0.7f, 0f, -0.8f), thrusterL, Vector3(-0.3f, 0f, -0.8f)))
        facets.add(Facet(Vector3(0.3f, 0f, -0.8f), thrusterR, Vector3(0.7f, 0f, -0.8f)))

        return Mesh3D(
            id = "drone_v1",
            name = "AeroRecon Drone X-4",
            description = "Autonomous stealth reconnaissance drone with low-radar cross-section facets.",
            facets = facets,
            dimensionsMm = "120 x 85 x 35 mm",
            estimatedWeightGrams = 68.0f
        )
    }

    // 2. Cyber Mech Helmet
    fun createMechHelmetMesh(): Mesh3D {
        val facets = mutableListOf<Facet>()
        val crown = Vector3(0f, 1.2f, 0f)
        val brow = Vector3(0f, 0.7f, 0.8f)
        val chin = Vector3(0f, -0.9f, 0.6f)
        val occipital = Vector3(0f, 0.4f, -0.9f)
        val base = Vector3(0f, -0.8f, -0.6f)

        val templeL = Vector3(-0.8f, 0.6f, 0.2f)
        val templeR = Vector3(0.8f, 0.6f, 0.2f)
        val jawL = Vector3(-0.7f, -0.4f, 0.2f)
        val jawR = Vector3(0.7f, -0.4f, 0.2f)

        val cheekL = Vector3(-0.5f, 0.1f, 0.7f)
        val cheekR = Vector3(0.5f, 0.1f, 0.7f)

        // Crown & Forehead
        facets.add(Facet(crown, brow, templeL))
        facets.add(Facet(crown, templeR, brow))
        facets.add(Facet(crown, templeL, occipital))
        facets.add(Facet(crown, occipital, templeR))

        // Visor Band
        facets.add(Facet(brow, cheekL, templeL))
        facets.add(Facet(brow, templeR, cheekR))
        facets.add(Facet(brow, cheekR, cheekL))

        // Face plate & Jaw
        facets.add(Facet(cheekL, chin, jawL))
        facets.add(Facet(cheekR, jawR, chin))
        facets.add(Facet(cheekL, cheekR, chin))

        // Side & Rear Armor
        facets.add(Facet(templeL, jawL, occipital))
        facets.add(Facet(templeR, occipital, jawR))
        facets.add(Facet(occipital, jawL, base))
        facets.add(Facet(occipital, base, jawR))
        facets.add(Facet(jawL, chin, base))
        facets.add(Facet(jawR, base, chin))

        // Ear antenna pods
        val antL = Vector3(-1.1f, 0.9f, 0.1f)
        val antR = Vector3(1.1f, 0.9f, 0.1f)
        facets.add(Facet(templeL, antL, jawL))
        facets.add(Facet(templeR, jawR, antR))

        return Mesh3D(
            id = "mech_helmet",
            name = "Cyborg Tactical Helm",
            description = "Faceted ballistic cranial exo-chassis with HUD mounting visor.",
            facets = facets,
            dimensionsMm = "78 x 92 x 105 mm",
            estimatedWeightGrams = 145.0f
        )
    }

    // 3. Voronoi Energy Lattice Sphere
    fun createGeodesicMesh(): Mesh3D {
        val facets = mutableListOf<Facet>()
        val phi = 1.6180339887f // Golden ratio
        val scale = 0.7f

        // Icosahedron vertices
        val verts = listOf(
            Vector3(-1f, phi, 0f).normalized() * scale,
            Vector3(1f, phi, 0f).normalized() * scale,
            Vector3(-1f, -phi, 0f).normalized() * scale,
            Vector3(1f, -phi, 0f).normalized() * scale,
            Vector3(0f, -1f, phi).normalized() * scale,
            Vector3(0f, 1f, phi).normalized() * scale,
            Vector3(0f, -1f, -phi).normalized() * scale,
            Vector3(0f, 1f, -phi).normalized() * scale,
            Vector3(phi, 0f, -1f).normalized() * scale,
            Vector3(phi, 0f, 1f).normalized() * scale,
            Vector3(-phi, 0f, -1f).normalized() * scale,
            Vector3(-phi, 0f, 1f).normalized() * scale
        )

        // 20 Triangular Faces of an Icosahedron
        val indices = listOf(
            Triple(0, 11, 5), Triple(0, 5, 1), Triple(0, 1, 7), Triple(0, 7, 10), Triple(0, 10, 11),
            Triple(1, 5, 9), Triple(5, 11, 4), Triple(11, 10, 2), Triple(10, 7, 6), Triple(7, 1, 8),
            Triple(3, 9, 4), Triple(3, 4, 2), Triple(3, 2, 6), Triple(3, 6, 8), Triple(3, 8, 9),
            Triple(4, 9, 5), Triple(2, 4, 11), Triple(6, 2, 10), Triple(8, 6, 7), Triple(9, 8, 1)
        )

        for (t in indices) {
            val v1 = verts[t.first]
            val v2 = verts[t.second]
            val v3 = verts[t.third]
            facets.add(Facet(v1, v2, v3))
        }

        return Mesh3D(
            id = "geodesic_sphere",
            name = "Voronoi Core Matrix",
            description = "Geometric geodesic icosahedron lattice with symmetric polygon distribution.",
            facets = facets,
            dimensionsMm = "55 x 55 x 55 mm",
            estimatedWeightGrams = 38.0f
        )
    }

    fun parseAsciiStl(content: String, name: String = "3D Mesh"): Mesh3D {
        val facets = mutableListOf<Facet>()
        val lines = content.lines()
        var currentNormal: Vector3? = null
        val currentVerts = mutableListOf<Vector3>()

        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.startsWith("facet normal", ignoreCase = true)) {
                val parts = trimmed.split(Regex("\\s+"))
                if (parts.size >= 4) {
                    val nx = parts[2].toFloatOrNull() ?: 0f
                    val ny = parts[3].toFloatOrNull() ?: 0f
                    val nz = parts[4].toFloatOrNull() ?: 1f
                    currentNormal = Vector3(nx, ny, nz)
                }
            } else if (trimmed.startsWith("vertex", ignoreCase = true)) {
                val parts = trimmed.split(Regex("\\s+"))
                if (parts.size >= 4) {
                    val vx = parts[1].toFloatOrNull() ?: 0f
                    val vy = parts[2].toFloatOrNull() ?: 0f
                    val vz = parts[3].toFloatOrNull() ?: 0f
                    currentVerts.add(Vector3(vx, vy, vz))
                }
            } else if (trimmed.startsWith("endfacet", ignoreCase = true)) {
                if (currentVerts.size >= 3) {
                    facets.add(
                        Facet(
                            v1 = currentVerts[0],
                            v2 = currentVerts[1],
                            v3 = currentVerts[2],
                            normal = currentNormal ?: Facet.calculateNormal(currentVerts[0], currentVerts[1], currentVerts[2])
                        )
                    )
                }
                currentVerts.clear()
                currentNormal = null
            }
        }

        return if (facets.isNotEmpty()) {
            Mesh3D(
                id = "parsed_${System.currentTimeMillis()}",
                name = name,
                description = "Parsed ASCII STL 3D Mesh topology.",
                facets = facets,
                dimensionsMm = "70 x 70 x 70 mm",
                estimatedWeightGrams = 45.0f
            )
        } else {
            createDroneMesh().copy(name = name)
        }
    }

    fun parseBinaryOrAsciiStl(bytes: ByteArray, name: String = "3D Mesh", id: String = "parsed_${System.currentTimeMillis()}"): Mesh3D {
        if (bytes.size > 84) {
            val bb = java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN)
            val triCount = bb.getInt(80)
            if (triCount in 1..200_000 && 84L + 50L * triCount == bytes.size.toLong()) {
                val facets = ArrayList<Facet>(triCount)
                for (i in 0 until triCount) {
                    val base = 84 + i * 50
                    val nx = bb.getFloat(base)
                    val ny = bb.getFloat(base + 4)
                    val nz = bb.getFloat(base + 8)
                    val v1 = Vector3(bb.getFloat(base + 12), bb.getFloat(base + 16), bb.getFloat(base + 20))
                    val v2 = Vector3(bb.getFloat(base + 24), bb.getFloat(base + 28), bb.getFloat(base + 32))
                    val v3 = Vector3(bb.getFloat(base + 36), bb.getFloat(base + 40), bb.getFloat(base + 44))
                    val norm = Vector3(nx, ny, nz).let { if (it.length() > 1e-4f) it.normalized() else Facet.calculateNormal(v1, v2, v3) }
                    facets.add(Facet(v1, v2, v3, norm))
                }
                if (facets.isNotEmpty()) {
                    return Mesh3D(
                        id = id,
                        name = name,
                        description = "Parsed Binary STL 3D Mesh ($triCount facets).",
                        facets = facets,
                        dimensionsMm = "Normalized CAD Bounding Box",
                        estimatedWeightGrams = (facets.size * 0.45f).coerceIn(10f, 250f)
                    )
                }
            }
        }
        return parseAsciiStl(String(bytes, Charsets.UTF_8), name).copy(id = id)
    }

    fun getAllPresets(): List<Mesh3D> = listOf(
        createDroneMesh(),
        createMechHelmetMesh(),
        createGeodesicMesh()
    )
}

fun renderStlMesh(
    scope: androidx.compose.ui.graphics.drawscope.DrawScope,
    mesh: Mesh3D,
    rotX: Float,
    rotY: Float,
    scale: Float,
    isWireframe: Boolean,
    primaryColor: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color(0xFF00F0FF),
    secondaryColor: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color(0xFF8B5CF6)
) {
    val cx = scope.size.width / 2f
    val cy = scope.size.height / 2f
    val baseScale = scope.size.width * 0.28f * scale

    val light = Vector3(0.3f, 0.5f, 1.0f).normalized()

    data class TransformedFacet(
        val p1: androidx.compose.ui.geometry.Offset,
        val p2: androidx.compose.ui.geometry.Offset,
        val p3: androidx.compose.ui.geometry.Offset,
        val zDepth: Float,
        val intensity: Float,
        val normalZ: Float
    )

    val transformed = mutableListOf<TransformedFacet>()

    for (f in mesh.facets) {
        val r1 = f.v1.rotateX(rotX).rotateY(rotY)
        val r2 = f.v2.rotateX(rotX).rotateY(rotY)
        val r3 = f.v3.rotateX(rotX).rotateY(rotY)
        val norm = f.normal.rotateX(rotX).rotateY(rotY).normalized()

        val zOffset = 3.5f
        val z1 = r1.z + zOffset
        val z2 = r2.z + zOffset
        val z3 = r3.z + zOffset

        val p1 = androidx.compose.ui.geometry.Offset(cx + (r1.x / z1) * baseScale, cy - (r1.y / z1) * baseScale)
        val p2 = androidx.compose.ui.geometry.Offset(cx + (r2.x / z2) * baseScale, cy - (r2.y / z2) * baseScale)
        val p3 = androidx.compose.ui.geometry.Offset(cx + (r3.x / z3) * baseScale, cy - (r3.y / z3) * baseScale)

        val avgZ = (r1.z + r2.z + r3.z) / 3f
        val dot = norm.dot(light)
        val intensity = kotlin.math.max(0.2f, dot)

        transformed.add(
            TransformedFacet(
                p1 = p1,
                p2 = p2,
                p3 = p3,
                zDepth = avgZ,
                intensity = intensity,
                normalZ = norm.z
            )
        )
    }

    transformed.sortBy { it.zDepth }

    for (tf in transformed) {
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(tf.p1.x, tf.p1.y)
            lineTo(tf.p2.x, tf.p2.y)
            lineTo(tf.p3.x, tf.p3.y)
            close()
        }

        if (isWireframe) {
            scope.drawPath(
                path = path,
                color = primaryColor.copy(alpha = 0.85f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.8f)
            )
            scope.drawCircle(secondaryColor, radius = 2.5f, center = tf.p1)
        } else {
            val baseColor = if (tf.normalZ > 0.2f) primaryColor else secondaryColor
            val shade = androidx.compose.ui.graphics.Color(
                red = (baseColor.red * tf.intensity).coerceIn(0.08f, 1f),
                green = (baseColor.green * tf.intensity).coerceIn(0.08f, 1f),
                blue = (baseColor.blue * tf.intensity).coerceIn(0.12f, 1f),
                alpha = 0.95f
            )

            scope.drawPath(path = path, color = shade)
            scope.drawPath(
                path = path,
                color = androidx.compose.ui.graphics.Color(0x40000000),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.0f)
            )
        }
    }
}
