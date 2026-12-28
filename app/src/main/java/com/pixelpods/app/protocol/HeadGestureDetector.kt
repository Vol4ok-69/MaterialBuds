package com.pixelpods.app.protocol

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Real-time head nod / head shake classifier for Apple AirPods 4 (RTBuddy DEVMOTION6).
 *
 * Apple CoreMotion / DEVMOTION6 uses a world Z-up frame (Z = gravity vertical):
 * - Rotating around world Z (omega_z) is pure horizontal head shaking (left-right = REJECT).
 * - Rotating around a horizontal axis in the world X-Y plane (omega_x, omega_y) is vertical
 *   head nodding (up-down = ACCEPT), regardless of which compass direction the user faces
 *   or which earbud (left/right) is primary.
 *
 * We compute the world-frame relative rotation (q * neutral^-1) as a rotation vector
 * (omegaX, omegaY, omegaZ) in degrees and project (omegaX, omegaY) onto its principal
 * horizontal axis in the sliding window so nods work identically at any heading.
 */
class HeadGestureDetector {
    private data class Quat(val x: Double, val y: Double, val z: Double, val w: Double) {
        fun conjugate() = Quat(-x, -y, -z, w)
        fun negated() = Quat(-x, -y, -z, -w)
        fun dot(o: Quat) = x * o.x + y * o.y + z * o.z + w * o.w
        fun multiply(o: Quat) = Quat(
            w * o.x + x * o.w + y * o.z - z * o.y,
            w * o.y - x * o.z + y * o.w + z * o.x,
            w * o.z + x * o.y - y * o.x + z * o.w,
            w * o.w - x * o.x - y * o.y - z * o.z
        )
        fun normalized(): Quat {
            val len = sqrt(dot(this))
            return if (len <= 1e-9) Quat(0.0, 0.0, 0.0, 1.0) else Quat(x / len, y / len, z / len, w / len)
        }
    }

    private data class Sample(
        val timeMs: Long,
        val wx: Float,
        val wy: Float,
        val wz: Float
    )

    private val window = ArrayDeque<Sample>()
    private var neutral: Quat? = null
    private var lastTriggerMs: Long = 0L

    // Smooth dominant horizontal nod axis (unit vector in world X-Y plane) for consistent UI display
    private var nodAxisX: Float = 1f
    private var nodAxisY: Float = 0f

    fun reset() {
        window.clear()
        neutral = null
        lastTriggerMs = 0L
        nodAxisX = 1f
        nodAxisY = 0f
    }

    /**
     * Feeds a Q15 quaternion from AirPods 4 DEVMOTION6 and returns:
     * - displayPitchDeg (vertical nod, up/down)
     * - displayYawDeg (horizontal shake, left/right)
     * - detected HeadGesture (NOD_ACCEPT / SHAKE_REJECT / NONE)
     */
    fun onQuaternion(
        nowMs: Long,
        qx: Double,
        qy: Double,
        qz: Double,
        qw: Double
    ): Triple<Float, Float, HeadGesture> {
        val raw = Quat(qx, qy, qz, qw).normalized()
        val prevNeutral = neutral
        val currentNeutral = if (prevNeutral == null) {
            raw
        } else {
            val aligned = if (prevNeutral.dot(raw) < 0.0) raw.negated() else raw
            Quat(
                prevNeutral.x * 0.97 + aligned.x * 0.03,
                prevNeutral.y * 0.97 + aligned.y * 0.03,
                prevNeutral.z * 0.97 + aligned.z * 0.03,
                prevNeutral.w * 0.97 + aligned.w * 0.03
            ).normalized()
        }
        neutral = currentNeutral

        // World-frame relative rotation: q * neutral^-1 (Z is strictly world vertical!)
        var rel = raw.multiply(currentNeutral.conjugate()).normalized()
        if (rel.w < 0.0) rel = rel.negated()

        // Convert unit quaternion to axis-angle rotation vector (wx, wy, wz) in degrees
        val sinHalf = sqrt(rel.x * rel.x + rel.y * rel.y + rel.z * rel.z)
        val angleDeg = (2.0 * atan2(sinHalf, rel.w)) * (180.0 / PI)
        val scale = if (sinHalf > 1e-6) angleDeg / sinHalf else 0.0

        val wx = (rel.x * scale).toFloat().coerceIn(-60f, 60f)
        val wy = (rel.y * scale).toFloat().coerceIn(-60f, 60f)
        val wz = (rel.z * scale).toFloat().coerceIn(-60f, 60f)

        // Update smooth horizontal nod axis when meaningful horizontal tilt occurs
        val horizMag = sqrt(wx * wx + wy * wy)
        if (horizMag > 4.0f) {
            var ux = wx / horizMag
            var uy = wy / horizMag
            // Keep consistent sign with previous axis to avoid visual flip
            if (ux * nodAxisX + uy * nodAxisY < 0f) {
                ux = -ux
                uy = -uy
            }
            nodAxisX = nodAxisX * 0.85f + ux * 0.15f
            nodAxisY = nodAxisY * 0.85f + uy * 0.15f
            val nLen = sqrt(nodAxisX * nodAxisX + nodAxisY * nodAxisY)
            if (nLen > 1e-4f) {
                nodAxisX /= nLen
                nodAxisY /= nLen
            }
        }

        val displayYaw = (-wz).coerceIn(-60f, 60f)
        val displayPitch = (wx * nodAxisX + wy * nodAxisY).coerceIn(-60f, 60f)

        window.addLast(Sample(nowMs, wx, wy, wz))
        val cutoff = nowMs - WINDOW_MS
        while (window.isNotEmpty() && window.first().timeMs < cutoff) {
            window.removeFirst()
        }

        if (window.size < MIN_SAMPLES || (nowMs - lastTriggerMs) < COOLDOWN_MS) {
            return Triple(displayPitch, displayYaw, HeadGesture.NONE)
        }

        // Compute principal axis of horizontal (wx, wy) motion via 2x2 covariance (works at any compass heading!)
        val n = window.size
        var meanX = 0.0
        var meanY = 0.0
        for (s in window) {
            meanX += s.wx
            meanY += s.wy
        }
        meanX /= n
        meanY /= n

        var cxx = 0.0
        var cyy = 0.0
        var cxy = 0.0
        for (s in window) {
            val dx = s.wx - meanX
            val dy = s.wy - meanY
            cxx += dx * dx
            cyy += dy * dy
            cxy += dx * dy
        }
        val theta = 0.5 * atan2(2.0 * cxy, cxx - cyy)
        val pcX = cos(theta).toFloat()
        val pcY = sin(theta).toFloat()

        val pitchValues = FloatArray(n)
        val yawValues = FloatArray(n)
        var minP = Float.MAX_VALUE
        var maxP = -Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE

        var idx = 0
        for (s in window) {
            val p = s.wx * pcX + s.wy * pcY
            val y = s.wz
            pitchValues[idx] = p
            yawValues[idx] = y
            if (p < minP) minP = p
            if (p > maxP) maxP = p
            if (y < minY) minY = y
            if (y > maxY) maxY = y
            idx++
        }

        val pitchSpan = maxP - minP
        val yawSpan = maxY - minY
        val pitchReversals = countReversals(pitchValues, REVERSAL_HYSTERESIS_DEG)
        val yawReversals = countReversals(yawValues, REVERSAL_HYSTERESIS_DEG)

        val gesture = when {
            yawSpan >= SHAKE_MIN_SPAN_DEG &&
                yawReversals >= 2 &&
                yawSpan > pitchSpan * AXIS_DOMINANCE -> HeadGesture.SHAKE_REJECT

            ((pitchSpan >= NOD_MIN_SPAN_DEG && pitchReversals >= 2) ||
                (pitchSpan >= SINGLE_NOD_MIN_SPAN_DEG && pitchReversals >= 1)) &&
                pitchSpan > yawSpan * AXIS_DOMINANCE -> HeadGesture.NOD_ACCEPT

            else -> HeadGesture.NONE
        }

        if (gesture != HeadGesture.NONE) {
            lastTriggerMs = nowMs
            window.clear()
        }

        return Triple(displayPitch, displayYaw, gesture)
    }

    private fun countReversals(values: FloatArray, hysteresis: Float): Int {
        if (values.size < 4) return 0
        var direction = 0
        var extreme = values[0]
        var reversals = 0

        for (i in 1 until values.size) {
            val v = values[i]
            when (direction) {
                0 -> {
                    val delta = v - extreme
                    if (abs(delta) >= hysteresis) {
                        direction = if (delta > 0f) 1 else -1
                        extreme = v
                    }
                }
                1 -> {
                    if (v > extreme) {
                        extreme = v
                    } else if (extreme - v >= hysteresis) {
                        direction = -1
                        extreme = v
                        reversals++
                    }
                }
                -1 -> {
                    if (v < extreme) {
                        extreme = v
                    } else if (v - extreme >= hysteresis) {
                        direction = 1
                        extreme = v
                        reversals++
                    }
                }
            }
        }
        return reversals
    }

    companion object {
        private const val WINDOW_MS = 1400L
        private const val COOLDOWN_MS = 1800L
        private const val MIN_SAMPLES = 8
        private const val NOD_MIN_SPAN_DEG = 9.5f
        private const val SINGLE_NOD_MIN_SPAN_DEG = 13.0f
        private const val SHAKE_MIN_SPAN_DEG = 12.5f
        private const val REVERSAL_HYSTERESIS_DEG = 3.8f
        private const val AXIS_DOMINANCE = 1.25f
    }
}
