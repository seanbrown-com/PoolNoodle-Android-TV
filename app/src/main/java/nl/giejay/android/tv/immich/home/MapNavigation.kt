package nl.giejay.android.tv.immich.home

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asinh
import kotlin.math.atan
import kotlin.math.floor
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.sinh
import kotlin.math.tan

private const val WORLD = 512.0
private const val MAX_LAT = 85.05112878
private const val TURN = 360.0
private const val HALF = 180.0
private const val GROUP_SPACING = 48.0
private const val OVERVIEW_MAX = 12
private const val DEEPEST = 18
private const val SIDE_INSET = 72
private const val VERTICAL_INSET = 100

internal enum class MapMove { LEFT, RIGHT, OUT, IN }

internal data class MapPoint(val x: Double, val y: Double) {
    val latitude get() = Math.toDegrees(atan(sinh(PI * (1 - 2 * y))))
    val longitude get() = ((x + 1) % 1) * TURN - HALF
}

internal data class MapGroup(val center: MapPoint, val markers: List<VideoMarker>) {
    val id get() = markers.first().id
}

internal data class MapPosition(val zoom: Int, val selected: String, val center: MapPoint)

private data class Pin(val point: MapPoint, val marker: VideoMarker)

/** Web Mercator in logical pixels at the same zoom as the native map. Cut the world at
 * the largest gap between recordings so a trip across the date line stays together. */
internal class MapNavigation(markers: List<VideoMarker>, private val width: Int, private val height: Int) {
    private val pins = project(markers)
    private val left = pins.minOf { it.point.x }
    private val right = pins.maxOf { it.point.x }
    private val top = pins.minOf { it.point.y }
    private val bottom = pins.maxOf { it.point.y }
    private val minZoom = floor(log2(maxOf(width, height) / WORLD)).toInt().coerceAtLeast(0)
    private val fit = minOf(
        (width - SIDE_INSET * 2).coerceAtLeast(1) / (right - left),
        (height - VERTICAL_INSET * 2).coerceAtLeast(1) / (bottom - top),
    )
    val initialZoom = floor(log2(fit / WORLD)).toInt().coerceIn(minZoom, OVERVIEW_MAX)

    fun initial(groups: List<MapGroup>): MapPosition {
        val center = MapPoint((left + right) / 2, (top + bottom) / 2)
        val first = groups.minBy { abs(it.center.x - center.x) + abs(it.center.y - center.y) }
        return MapPosition(initialZoom, first.id, constrain(center, initialZoom))
    }

    fun groups(zoom: Int): List<MapGroup> {
        val spacing = GROUP_SPACING / world(zoom)
        val cells = mutableMapOf<Pair<Int, Int>, Pin>()
        val members = mutableMapOf<Pin, MutableList<VideoMarker>>()
        for (pin in pins) {
            val x = floor(pin.point.x / spacing).toInt()
            val y = floor(pin.point.y / spacing).toInt()
            // Look across cell boundaries. The first real recording anchors a group, so a
            // moving average cannot pull two neighbouring counts back on top of one another.
            val anchor = nearby(cells, x, y, pin.point, spacing) ?: pin.also { cells[x to y] = it }
            members.getOrPut(anchor) { mutableListOf() }.add(pin.marker)
        }
        return members.map { (pin, items) -> MapGroup(pin.point, items) }
            .sortedWith(compareBy({ it.center.x }, { it.center.y }))
    }

    private fun nearby(
        cells: Map<Pair<Int, Int>, Pin>,
        x: Int,
        y: Int,
        point: MapPoint,
        spacing: Double,
    ): Pin? {
        for (i in x - 1..x + 1) {
            for (j in y - 1..y + 1) {
                val other = cells[i to j] ?: continue
                if (abs(other.point.x - point.x) < spacing && abs(other.point.y - point.y) < spacing) {
                    return other
                }
            }
        }
        return null
    }

    fun move(position: MapPosition, groups: List<MapGroup>, index: Int, move: MapMove): MapPosition {
        val delta = if (move == MapMove.LEFT || move == MapMove.OUT) -1 else 1
        if (move == MapMove.IN || move == MapMove.OUT) {
            val zoom = (position.zoom + delta).coerceIn(minZoom, DEEPEST)
            val pin = pins.first { it.marker.id == position.selected }
            return position.copy(zoom = zoom, center = constrain(pin.point, zoom))
        }
        val next = groups[(index + delta + groups.size) % groups.size]
        val pixel = offset(position, next)
        val pan = pixel.x !in SIDE_INSET.toDouble()..(width - SIDE_INSET).toDouble() ||
            pixel.y !in VERTICAL_INSET.toDouble()..(height - VERTICAL_INSET).toDouble()
        val center = if (pan) constrain(next.center, position.zoom) else position.center
        return position.copy(selected = next.id, center = center)
    }

    fun offset(position: MapPosition, group: MapGroup): MapPoint {
        val scale = world(position.zoom)
        return MapPoint(
            width / 2.0 + (group.center.x - position.center.x) * scale,
            height / 2.0 + (group.center.y - position.center.y) * scale,
        )
    }

    private fun constrain(point: MapPoint, zoom: Int): MapPoint {
        val margin = (height / (2 * world(zoom))).coerceAtMost(0.5)
        return point.copy(y = point.y.coerceIn(margin, 1 - margin))
    }

    private fun world(zoom: Int) = WORLD * 2.0.pow(zoom)

    private fun project(markers: List<VideoMarker>): List<Pin> {
        val longitudes = markers.map { it.lon }.sorted()
        val cut = longitudes.indices.maxBy { i ->
            (longitudes.getOrNull(i + 1) ?: (longitudes.first() + TURN)) - longitudes[i]
        }
        return markers.map {
            val lon = if (it.lon > longitudes[cut]) it.lon - TURN else it.lon
            val lat = Math.toRadians(it.lat.coerceIn(-MAX_LAT, MAX_LAT))
            Pin(MapPoint((lon + HALF) / TURN, (1 - asinh(tan(lat)) / PI) / 2), it)
        }
    }
}
