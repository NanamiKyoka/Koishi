package com.nanami.koishi.feature.tools.decision_maker.dice

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class DiceVec3(
    val x: Float,
    val y: Float,
    val z: Float
) {
    operator fun plus(other: DiceVec3) = DiceVec3(x + other.x, y + other.y, z + other.z)
    operator fun minus(other: DiceVec3) = DiceVec3(x - other.x, y - other.y, z - other.z)
    operator fun times(scalar: Float) = DiceVec3(x * scalar, y * scalar, z * scalar)

    fun dot(other: DiceVec3): Float = x * other.x + y * other.y + z * other.z

    fun cross(other: DiceVec3): DiceVec3 = DiceVec3(
        x = y * other.z - z * other.y,
        y = z * other.x - x * other.z,
        z = x * other.y - y * other.x
    )

    fun length(): Float = sqrt(x * x + y * y + z * z)

    fun normalized(): DiceVec3 {
        val len = length()
        return if (len > 1e-6f) DiceVec3(x / len, y / len, z / len) else UNIT_Z
    }

    companion object {
        val ZERO = DiceVec3(0f, 0f, 0f)
        val UNIT_X = DiceVec3(1f, 0f, 0f)
        val UNIT_Z = DiceVec3(0f, 0f, 1f)
    }
}

data class DiceQuat(
    val w: Float,
    val x: Float,
    val y: Float,
    val z: Float
) {
    operator fun times(other: DiceQuat): DiceQuat = DiceQuat(
        w = w * other.w - x * other.x - y * other.y - z * other.z,
        x = w * other.x + x * other.w + y * other.z - z * other.y,
        y = w * other.y - x * other.z + y * other.w + z * other.x,
        z = w * other.z + x * other.y - y * other.x + z * other.w
    )

    fun rotate(v: DiceVec3): DiceVec3 {
        val qv = DiceVec3(x, y, z)
        val t = qv.cross(v) * 2f
        return v + t * w + qv.cross(t)
    }

    fun normalized(): DiceQuat {
        val len = sqrt(w * w + x * x + y * y + z * z)
        return if (len > 1e-6f) DiceQuat(w / len, x / len, y / len, z / len) else IDENTITY
    }

    companion object {
        val IDENTITY = DiceQuat(1f, 0f, 0f, 0f)

        fun fromAxisAngle(axis: DiceVec3, angleRad: Float): DiceQuat {
            val n = axis.normalized()
            val half = angleRad * 0.5f
            val s = sin(half)
            return DiceQuat(cos(half), n.x * s, n.y * s, n.z * s).normalized()
        }

        fun fromBasisColumns(colX: DiceVec3, colY: DiceVec3, colZ: DiceVec3): DiceQuat {
            val m00 = colX.x
            val m01 = colY.x
            val m02 = colZ.x
            val m10 = colX.y
            val m11 = colY.y
            val m12 = colZ.y
            val m20 = colX.z
            val m21 = colY.z
            val m22 = colZ.z
            val trace = m00 + m11 + m22
            val q = when {
                trace > 0f -> {
                    val s = sqrt(trace + 1f) * 2f
                    DiceQuat(0.25f * s, (m21 - m12) / s, (m02 - m20) / s, (m10 - m01) / s)
                }
                m00 > m11 && m00 > m22 -> {
                    val s = sqrt(1f + m00 - m11 - m22) * 2f
                    DiceQuat((m21 - m12) / s, 0.25f * s, (m01 + m10) / s, (m02 + m20) / s)
                }
                m11 > m22 -> {
                    val s = sqrt(1f + m11 - m00 - m22) * 2f
                    DiceQuat((m02 - m20) / s, (m01 + m10) / s, 0.25f * s, (m12 + m21) / s)
                }
                else -> {
                    val s = sqrt(1f + m22 - m00 - m11) * 2f
                    DiceQuat((m10 - m01) / s, (m02 + m20) / s, (m12 + m21) / s, 0.25f * s)
                }
            }
            return q.normalized()
        }

        fun slerp(a: DiceQuat, b: DiceQuat, t: Float): DiceQuat {
            val clamped = t.coerceIn(0f, 1f)
            var dot = a.w * b.w + a.x * b.x + a.y * b.y + a.z * b.z
            var target = b
            if (dot < 0f) {
                dot = -dot
                target = DiceQuat(-b.w, -b.x, -b.y, -b.z)
            }
            if (dot > 0.9995f) {
                return DiceQuat(
                    w = a.w + (target.w - a.w) * clamped,
                    x = a.x + (target.x - a.x) * clamped,
                    y = a.y + (target.y - a.y) * clamped,
                    z = a.z + (target.z - a.z) * clamped
                ).normalized()
            }
            val theta0 = acos(dot.coerceIn(-1f, 1f))
            val sinTheta0 = sin(theta0)
            val theta = theta0 * clamped
            val sinTheta = sin(theta0 - theta) / sinTheta0
            val sinT = sin(theta) / sinTheta0
            return DiceQuat(
                w = a.w * sinTheta + target.w * sinT,
                x = a.x * sinTheta + target.x * sinT,
                y = a.y * sinTheta + target.y * sinT,
                z = a.z * sinTheta + target.z * sinT
            ).normalized()
        }
    }
}

enum class DiceFaceRole {
    PRIMARY,
    BEVEL_EDGE,
    BEVEL_CORNER
}

class Dice3DFace(
    val vertexIndices: IntArray,
    val center: DiceVec3,
    val normal: DiceVec3,
    val uAxis: DiceVec3,
    val vAxis: DiceVec3,
    val faceRadius: Float,
    val value: Int,
    val role: DiceFaceRole
)

class Dice3DMesh(
    val type: DiceType,
    val vertices: Array<DiceVec3>,
    val faces: Array<Dice3DFace>,
    private val primaryFaceByValue: IntArray,
    val inradius: Float
) {
    fun primaryFace(value: Int): Dice3DFace {
        val idx = primaryFaceByValue[(value - 1).coerceIn(0, primaryFaceByValue.lastIndex)]
        return faces[idx]
    }

    fun restingOrientation(value: Int, twistDeg: Float = 0f): DiceQuat {
        val face = primaryFace(value)
        val colX = DiceVec3(face.uAxis.x, face.vAxis.x, face.normal.x)
        val colY = DiceVec3(face.uAxis.y, face.vAxis.y, face.normal.y)
        val colZ = DiceVec3(face.uAxis.z, face.vAxis.z, face.normal.z)
        val aligned = DiceQuat.fromBasisColumns(colX, colY, colZ)
        if (abs(twistDeg) < 0.01f) return aligned
        val twistRad = twistDeg * (PI.toFloat() / 180f)
        val twistQuat = DiceQuat.fromAxisAngle(DiceVec3.UNIT_Z, twistRad)
        return (twistQuat * aligned).normalized()
    }

    fun sampleRollOrientation(
        startOrientation: DiceQuat,
        targetValue: Int,
        targetTwistDeg: Float,
        spinAxis: DiceVec3,
        wholeTurns: Int,
        spinDirection: Float,
        progress: Float
    ): DiceQuat {
        val targetQuat = restingOrientation(targetValue, targetTwistDeg)
        val t = progress.coerceIn(0f, 1f)
        val ease = 1f - (1f - t).pow(2.2f)
        val baseQuat = DiceQuat.slerp(startOrientation, targetQuat, ease)
        val remainingAngle = spinDirection * wholeTurns * (2f * PI.toFloat()) * (1f - ease)
        val spinQuat = DiceQuat.fromAxisAngle(spinAxis, remainingAngle)
        return (spinQuat * baseQuat).normalized()
    }
}

object Dice3DMeshCatalog {
    private val cache = mutableMapOf<DiceType, Dice3DMesh>()

    fun meshFor(type: DiceType): Dice3DMesh {
        val key = if (type.isCustom) DiceType.D6 else type
        return synchronized(cache) {
            cache.getOrPut(key) {
                when (key) {
                    DiceType.D4 -> buildD4()
                    DiceType.D6, DiceType.CUSTOM -> buildChamferedD6()
                    DiceType.D8 -> buildD8()
                    DiceType.D10 -> buildD10()
                    DiceType.D12 -> buildD12()
                    DiceType.D20 -> buildD20()
                }
            }
        }
    }

    private fun assembleMesh(
        type: DiceType,
        vertices: Array<DiceVec3>,
        faces: Array<Dice3DFace>,
        inradius: Float
    ): Dice3DMesh {
        val primaryMap = IntArray(type.sides) { -1 }
        faces.forEachIndexed { idx, face ->
            if (face.role == DiceFaceRole.PRIMARY && face.value in 1..type.sides) {
                primaryMap[face.value - 1] = idx
            }
        }
        return Dice3DMesh(
            type = type,
            vertices = vertices,
            faces = faces,
            primaryFaceByValue = primaryMap,
            inradius = inradius
        )
    }

    private fun buildFace(
        vertices: Array<DiceVec3>,
        indices: IntArray,
        value: Int,
        role: DiceFaceRole,
        alignQuadHorizontal: Boolean = false,
        preserveFirstVertexForKite: Boolean = false
    ): Dice3DFace {
        var cx = 0f
        var cy = 0f
        var cz = 0f
        for (idx in indices) {
            val v = vertices[idx]
            cx += v.x
            cy += v.y
            cz += v.z
        }
        val invCount = 1f / indices.size.toFloat()
        val center = DiceVec3(cx * invCount, cy * invCount, cz * invCount)

        var ordered = indices.copyOf()
        var normal = (vertices[ordered[1]] - vertices[ordered[0]])
            .cross(vertices[ordered[2]] - vertices[ordered[0]])
            .normalized()
        if (normal.dot(center) < 0f) {
            ordered = if (preserveFirstVertexForKite) {
                IntArray(indices.size) { k ->
                    if (k == 0) indices[0] else indices[indices.size - k]
                }
            } else {
                indices.reversedArray()
            }
            normal = (vertices[ordered[1]] - vertices[ordered[0]])
                .cross(vertices[ordered[2]] - vertices[ordered[0]])
                .normalized()
        }

        val upCandidate = if (alignQuadHorizontal) {
            (vertices[ordered[0]] + vertices[ordered[1]]) * 0.5f - center
        } else {
            vertices[ordered[0]] - center
        }
        val vAxis = (upCandidate - normal * upCandidate.dot(normal)).normalized()
        val uAxis = vAxis.cross(normal).normalized()

        var minEdgeDist = Float.MAX_VALUE
        for (i in ordered.indices) {
            val a = vertices[ordered[i]]
            val b = vertices[ordered[(i + 1) % ordered.size]]
            val mid = (a + b) * 0.5f - center
            val d = mid.length()
            if (d < minEdgeDist) minEdgeDist = d
        }
        val radius = if (minEdgeDist < Float.MAX_VALUE) minEdgeDist else 0.5f
        return Dice3DFace(
            vertexIndices = ordered,
            center = center,
            normal = normal,
            uAxis = uAxis,
            vAxis = vAxis,
            faceRadius = radius,
            value = value,
            role = role
        )
    }

    private fun assignOppositeFaceValues(
        centers: Array<DiceVec3>,
        facesIndices: Array<IntArray>
    ): IntArray {
        val count = facesIndices.size
        val normals = Array(count) { i ->
            var sum = DiceVec3.ZERO
            for (vIdx in facesIndices[i]) sum += centers[vIdx]
            sum.normalized()
        }
        val values = IntArray(count)
        var nextVal = 1
        for (i in 0 until count) {
            if (values[i] != 0) continue
            var oppIdx = -1
            var minDot = Float.MAX_VALUE
            for (j in i + 1 until count) {
                if (values[j] != 0) continue
                val d = normals[i].dot(normals[j])
                if (d < minDot) {
                    minDot = d
                    oppIdx = j
                }
            }
            values[i] = nextVal
            if (oppIdx >= 0) {
                values[oppIdx] = count + 1 - nextVal
            }
            nextVal++
        }
        return values
    }

    private fun buildD4(): Dice3DMesh {
        val invSqrt3 = 1f / sqrt(3f)
        val corners = arrayOf(
            DiceVec3(invSqrt3, invSqrt3, invSqrt3),
            DiceVec3(invSqrt3, -invSqrt3, -invSqrt3),
            DiceVec3(-invSqrt3, invSqrt3, -invSqrt3),
            DiceVec3(-invSqrt3, -invSqrt3, invSqrt3)
        )
        val triDefs = arrayOf(
            intArrayOf(0, 1, 2),
            intArrayOf(0, 2, 3),
            intArrayOf(0, 3, 1),
            intArrayOf(1, 3, 2)
        )
        val inset = 0.14f
        val verts = ArrayList<DiceVec3>(12)
        val primaryIndices = Array(4) { IntArray(3) }
        for (fIdx in 0 until 4) {
            val tri = triDefs[fIdx]
            val center = (corners[tri[0]] + corners[tri[1]] + corners[tri[2]]) * (1f / 3f)
            for (k in 0 until 3) {
                val v = corners[tri[k]]
                val insetV = v + (center - v) * inset
                primaryIndices[fIdx][k] = verts.size
                verts.add(insetV)
            }
        }
        val vertArray = verts.toTypedArray()
        val faces = ArrayList<Dice3DFace>(14)
        for (fIdx in 0 until 4) {
            faces.add(buildFace(vertArray, primaryIndices[fIdx], fIdx + 1, DiceFaceRole.PRIMARY))
        }
        // 6 edge bevel quads connecting adjacent inset faces
        for (a in 0 until 4) {
            for (b in a + 1 until 4) {
                val adj = ArrayList<Pair<Int, Int>>(2)
                for (fIdx in 0 until 4) {
                    val tri = triDefs[fIdx]
                    val ia = tri.indexOf(a)
                    val ib = tri.indexOf(b)
                    if (ia >= 0 && ib >= 0) {
                        adj.add(primaryIndices[fIdx][ia] to primaryIndices[fIdx][ib])
                    }
                }
                if (adj.size == 2) {
                    val (f1a, f1b) = adj[0]
                    val (f2a, f2b) = adj[1]
                    faces.add(
                        buildFace(
                            vertArray,
                            intArrayOf(f1a, f1b, f2b, f2a),
                            0,
                            DiceFaceRole.BEVEL_EDGE
                        )
                    )
                }
            }
        }
        // 4 corner bevel triangles around original vertices
        for (cIdx in 0 until 4) {
            val ring = ArrayList<Int>(3)
            for (fIdx in 0 until 4) {
                val k = triDefs[fIdx].indexOf(cIdx)
                if (k >= 0) ring.add(primaryIndices[fIdx][k])
            }
            if (ring.size == 3) {
                faces.add(buildFace(vertArray, ring.toIntArray(), 0, DiceFaceRole.BEVEL_CORNER))
            }
        }
        val inradius = faces[0].center.dot(faces[0].normal)
        return assembleMesh(DiceType.D4, vertArray, faces.toTypedArray(), inradius)
    }

    private fun buildChamferedD6(): Dice3DMesh {
        val major = 1.0f
        val minor = 0.80f
        val scale = 1f / sqrt(major * major + minor * minor + minor * minor)
        val vertsList = ArrayList<DiceVec3>(24)
        val indexMap = HashMap<Int, Int>(32)

        fun addVert(sx: Int, sy: Int, sz: Int, axis: Int): Int {
            val key = ((sx + 2) * 10 + (sy + 2)) * 100 + (sz + 2) * 10 + axis
            return indexMap.getOrPut(key) {
                val x = sx * (if (axis == 0) major else minor)
                val y = sy * (if (axis == 1) major else minor)
                val z = sz * (if (axis == 2) major else minor)
                vertsList.add(DiceVec3(x, y, z))
                vertsList.lastIndex
            }
        }

        val signs = intArrayOf(-1, 1)
        for (sx in signs) {
            for (sy in signs) {
                for (sz in signs) {
                    addVert(sx, sy, sz, 0)
                    addVert(sx, sy, sz, 1)
                    addVert(sx, sy, sz, 2)
                }
            }
        }

        val verts = Array(vertsList.size) { i -> vertsList[i] * scale }
        val faces = ArrayList<Dice3DFace>(26)

        // 6 primary faces (1 opposite 6, 2 opposite 5, 3 opposite 4)
        faces.add(
            buildFace(
                verts,
                intArrayOf(
                    addVert(-1, 1, 1, 2),
                    addVert(-1, -1, 1, 2),
                    addVert(1, -1, 1, 2),
                    addVert(1, 1, 1, 2)
                ),
                1,
                DiceFaceRole.PRIMARY,
                alignQuadHorizontal = true
            )
        )
        faces.add(
            buildFace(
                verts,
                intArrayOf(
                    addVert(1, 1, -1, 2),
                    addVert(1, -1, -1, 2),
                    addVert(-1, -1, -1, 2),
                    addVert(-1, 1, -1, 2)
                ),
                6,
                DiceFaceRole.PRIMARY,
                alignQuadHorizontal = true
            )
        )
        faces.add(
            buildFace(
                verts,
                intArrayOf(
                    addVert(-1, 1, -1, 1),
                    addVert(-1, 1, 1, 1),
                    addVert(1, 1, 1, 1),
                    addVert(1, 1, -1, 1)
                ),
                2,
                DiceFaceRole.PRIMARY,
                alignQuadHorizontal = true
            )
        )
        faces.add(
            buildFace(
                verts,
                intArrayOf(
                    addVert(-1, -1, 1, 1),
                    addVert(-1, -1, -1, 1),
                    addVert(1, -1, -1, 1),
                    addVert(1, -1, 1, 1)
                ),
                5,
                DiceFaceRole.PRIMARY,
                alignQuadHorizontal = true
            )
        )
        faces.add(
            buildFace(
                verts,
                intArrayOf(
                    addVert(1, 1, 1, 0),
                    addVert(1, -1, 1, 0),
                    addVert(1, -1, -1, 0),
                    addVert(1, 1, -1, 0)
                ),
                3,
                DiceFaceRole.PRIMARY,
                alignQuadHorizontal = true
            )
        )
        faces.add(
            buildFace(
                verts,
                intArrayOf(
                    addVert(-1, 1, -1, 0),
                    addVert(-1, -1, -1, 0),
                    addVert(-1, -1, 1, 0),
                    addVert(-1, 1, 1, 0)
                ),
                4,
                DiceFaceRole.PRIMARY,
                alignQuadHorizontal = true
            )
        )

        // 12 bevel edges
        for (sy in signs) {
            for (sz in signs) {
                faces.add(
                    buildFace(
                        verts,
                        intArrayOf(
                            addVert(-1, sy, sz, 1),
                            addVert(1, sy, sz, 1),
                            addVert(1, sy, sz, 2),
                            addVert(-1, sy, sz, 2)
                        ),
                        0,
                        DiceFaceRole.BEVEL_EDGE
                    )
                )
            }
        }
        for (sx in signs) {
            for (sz in signs) {
                faces.add(
                    buildFace(
                        verts,
                        intArrayOf(
                            addVert(sx, -1, sz, 0),
                            addVert(sx, 1, sz, 0),
                            addVert(sx, 1, sz, 2),
                            addVert(sx, -1, sz, 2)
                        ),
                        0,
                        DiceFaceRole.BEVEL_EDGE
                    )
                )
            }
        }
        for (sx in signs) {
            for (sy in signs) {
                faces.add(
                    buildFace(
                        verts,
                        intArrayOf(
                            addVert(sx, sy, -1, 0),
                            addVert(sx, sy, 1, 0),
                            addVert(sx, sy, 1, 1),
                            addVert(sx, sy, -1, 1)
                        ),
                        0,
                        DiceFaceRole.BEVEL_EDGE
                    )
                )
            }
        }

        // 8 corner bevels
        for (sx in signs) {
            for (sy in signs) {
                for (sz in signs) {
                    faces.add(
                        buildFace(
                            verts,
                            intArrayOf(
                                addVert(sx, sy, sz, 0),
                                addVert(sx, sy, sz, 1),
                                addVert(sx, sy, sz, 2)
                            ),
                            0,
                            DiceFaceRole.BEVEL_CORNER
                        )
                    )
                }
            }
        }

        return assembleMesh(DiceType.D6, verts, faces.toTypedArray(), major * scale)
    }

    private fun buildD8(): Dice3DMesh {
        val verts = arrayOf(
            DiceVec3(1f, 0f, 0f),
            DiceVec3(-1f, 0f, 0f),
            DiceVec3(0f, 1f, 0f),
            DiceVec3(0f, -1f, 0f),
            DiceVec3(0f, 0f, 1f),
            DiceVec3(0f, 0f, -1f)
        )
        val specs = arrayOf(
            intArrayOf(4, 0, 2) to 1,
            intArrayOf(5, 1, 3) to 8,
            intArrayOf(4, 2, 1) to 2,
            intArrayOf(5, 3, 0) to 7,
            intArrayOf(4, 1, 3) to 3,
            intArrayOf(5, 0, 2) to 6,
            intArrayOf(4, 3, 0) to 4,
            intArrayOf(5, 2, 1) to 5
        )
        val faces = Array(specs.size) { i ->
            buildFace(verts, specs[i].first, specs[i].second, DiceFaceRole.PRIMARY)
        }
        return assembleMesh(DiceType.D8, verts, faces, 1f / sqrt(3f))
    }

    private fun buildD10(): Dice3DMesh {
        val c = cos(PI.toFloat() / 5f)
        val zRing = (1f - c) / (1f + c)
        val invScale = 1f / sqrt(zRing * zRing + 1f)
        val verts = Array(12) { DiceVec3.ZERO }
        verts[0] = DiceVec3(0f, 0f, invScale)
        verts[1] = DiceVec3(0f, 0f, -invScale)
        for (i in 0 until 5) {
            val a1 = (i.toFloat() * 2f * PI.toFloat()) / 5f
            verts[i + 2] = DiceVec3(cos(a1) * invScale, sin(a1) * invScale, zRing * invScale)
            val a2 = a1 + PI.toFloat() / 5f
            verts[i + 7] = DiceVec3(cos(a2) * invScale, sin(a2) * invScale, -zRing * invScale)
        }
        val topValues = intArrayOf(1, 3, 5, 7, 9)
        val bottomValues = intArrayOf(6, 4, 2, 10, 8)
        val faces = ArrayList<Dice3DFace>(10)
        for (i in 0 until 5) {
            val next = (i + 1) % 5
            faces.add(
                buildFace(
                    verts,
                    intArrayOf(0, next + 2, i + 7, i + 2),
                    topValues[i],
                    DiceFaceRole.PRIMARY,
                    preserveFirstVertexForKite = true
                )
            )
            faces.add(
                buildFace(
                    verts,
                    intArrayOf(1, i + 7, next + 2, next + 7),
                    bottomValues[i],
                    DiceFaceRole.PRIMARY,
                    preserveFirstVertexForKite = true
                )
            )
        }
        val inradius = faces[0].center.dot(faces[0].normal)
        return assembleMesh(DiceType.D10, verts, faces.toTypedArray(), inradius)
    }

    private fun buildIcosahedronGeometry(): Pair<Array<DiceVec3>, Array<IntArray>> {
        val phi = ((sqrt(5.0) + 1.0) * 0.5).toFloat()
        val raw = arrayOf(
            DiceVec3(0f, 1f, phi), DiceVec3(0f, -1f, phi),
            DiceVec3(0f, 1f, -phi), DiceVec3(0f, -1f, -phi),
            DiceVec3(1f, phi, 0f), DiceVec3(-1f, phi, 0f),
            DiceVec3(1f, -phi, 0f), DiceVec3(-1f, -phi, 0f),
            DiceVec3(phi, 0f, 1f), DiceVec3(-phi, 0f, 1f),
            DiceVec3(phi, 0f, -1f), DiceVec3(-phi, 0f, -1f)
        )
        val verts = Array(raw.size) { i -> raw[i].normalized() }
        val edgeLen = 2f / sqrt(phi * phi + 1f)
        val faces = ArrayList<IntArray>(20)
        for (i in 0 until 12) {
            for (j in i + 1 until 12) {
                if (abs((verts[i] - verts[j]).length() - edgeLen) > 0.05f) continue
                for (k in j + 1 until 12) {
                    if (abs((verts[i] - verts[k]).length() - edgeLen) <= 0.05f &&
                        abs((verts[j] - verts[k]).length() - edgeLen) <= 0.05f
                    ) {
                        faces.add(intArrayOf(i, j, k))
                    }
                }
            }
        }
        return verts to faces.toTypedArray()
    }

    private fun buildD12(): Dice3DMesh {
        val (icoVerts, icoFaces) = buildIcosahedronGeometry()
        val dodecaVerts = Array(icoFaces.size) { i ->
            val tri = icoFaces[i]
            ((icoVerts[tri[0]] + icoVerts[tri[1]] + icoVerts[tri[2]]) * (1f / 3f)).normalized()
        }
        val faceIndicesList = Array(icoVerts.size) { vIdx ->
            val ring = ArrayList<Int>(5)
            for (fIdx in icoFaces.indices) {
                val tri = icoFaces[fIdx]
                if (tri[0] == vIdx || tri[1] == vIdx || tri[2] == vIdx) {
                    ring.add(fIdx)
                }
            }
            val axis = icoVerts[vIdx].normalized()
            val ref = (dodecaVerts[ring[0]] - axis * dodecaVerts[ring[0]].dot(axis)).normalized()
            val ortho = axis.cross(ref).normalized()
            ring.sortBy { idx ->
                val p = dodecaVerts[idx]
                atan2(p.dot(ortho).toDouble(), p.dot(ref).toDouble())
            }
            ring.toIntArray()
        }
        val values = assignOppositeFaceValues(dodecaVerts, faceIndicesList)
        val faces = Array(faceIndicesList.size) { i ->
            buildFace(dodecaVerts, faceIndicesList[i], values[i], DiceFaceRole.PRIMARY)
        }
        val inradius = faces[0].center.dot(faces[0].normal)
        return assembleMesh(DiceType.D12, dodecaVerts, faces, inradius)
    }

    private fun buildD20(): Dice3DMesh {
        val (verts, icoFaces) = buildIcosahedronGeometry()
        val values = assignOppositeFaceValues(verts, icoFaces)
        val faces = Array(icoFaces.size) { i ->
            buildFace(verts, icoFaces[i], values[i], DiceFaceRole.PRIMARY)
        }
        val inradius = faces[0].center.dot(faces[0].normal)
        return assembleMesh(DiceType.D20, verts, faces, inradius)
    }
}
