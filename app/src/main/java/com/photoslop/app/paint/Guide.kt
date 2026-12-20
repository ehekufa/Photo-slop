package com.photoslop.app.paint

import androidx.compose.ui.geometry.Offset
import com.photoslop.app.model.GuideType
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * A shape guide placed on the artboard. All values are in image (canvas) pixels,
 * [angle] is in radians, [radius] is the half-size of the shape.
 */
data class GuideGeometry(
    val type: GuideType,
    val center: Offset,
    val radius: Float,
    val angle: Float
) {
    val direction: Offset get() = Offset(cos(angle), sin(angle))
    val normal: Offset get() = Offset(-sin(angle), cos(angle))

    /** Corner points for polygon guides; empty for ruler and circle. */
    fun vertices(): List<Offset> {
        val count = when (type) {
            GuideType.TRIANGLE -> 3
            GuideType.SQUARE -> 4
            else -> return emptyList()
        }
        val start = if (type == GuideType.TRIANGLE) Math.toRadians(90.0) else Math.toRadians(45.0)
        return List(count) { index ->
            val corner = angle + start.toFloat() + (2f * Math.PI.toFloat() / count) * index
            center + Offset(cos(corner), sin(corner)) * radius
        }
    }

    fun edges(): List<Pair<Offset, Offset>> {
        val points = vertices()
        if (points.size < 2) return emptyList()
        return points.indices.map { index -> points[index] to points[(index + 1) % points.size] }
    }
}

/** Projects [point] onto the guide outline. */
fun snapToGuide(guide: GuideGeometry, point: Offset): Offset = when (guide.type) {
    GuideType.RULER -> {
        val direction = guide.direction
        val relative = point - guide.center
        val along = relative.x * direction.x + relative.y * direction.y
        guide.center + direction * along
    }
    GuideType.CIRCLE -> {
        val relative = point - guide.center
        val distance = hypot(relative.x, relative.y)
        if (distance < 0.0001f) {
            guide.center + Offset(guide.radius, 0f)
        } else {
            guide.center + relative * (guide.radius / distance)
        }
    }
    else -> {
        var best = point
        var bestDistance = Float.MAX_VALUE
        guide.edges().forEach { (from, to) ->
            val candidate = closestOnSegment(from, to, point)
            val distance = (candidate - point).getDistanceSquared()
            if (distance < bestDistance) {
                bestDistance = distance
                best = candidate
            }
        }
        best
    }
}

private fun closestOnSegment(from: Offset, to: Offset, point: Offset): Offset {
    val edge = to - from
    val lengthSquared = edge.getDistanceSquared()
    if (lengthSquared < 0.0001f) return from
    val relative = point - from
    val t = ((relative.x * edge.x + relative.y * edge.y) / lengthSquared).coerceIn(0f, 1f)
    return from + edge * t
}
