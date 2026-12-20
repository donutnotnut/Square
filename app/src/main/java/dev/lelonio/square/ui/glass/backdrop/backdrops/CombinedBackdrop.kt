/*
 * Vendored from Kyant0/backdrop v2.0.0 (io.github.kyant0:backdrop)
 * https://github.com/Kyant0/backdrop — Copyright 2025 Kyant0, Apache License 2.0
 *
 * Vendored so the library ships as source with this app (binary AARs compiled
 * against older Compose broke at runtime) and to add a backdrop resolution
 * scale for cheaper effect rendering. KMP expect/actual declarations were
 * merged into this single Android source set. Package renamed accordingly.
 */
package dev.lelonio.square.ui.glass.backdrop.backdrops

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.Density
import dev.lelonio.square.ui.glass.backdrop.Backdrop
import dev.lelonio.square.ui.glass.backdrop.VersionedBackdrop

@Composable
fun rememberCombinedBackdrop(
    backdrop1: Backdrop,
    backdrop2: Backdrop
): Backdrop {
    return remember(backdrop1, backdrop2) {
        Combined2Backdrops(backdrop1, backdrop2)
    }
}

@Composable
fun rememberCombinedBackdrop(
    backdrop1: Backdrop,
    backdrop2: Backdrop,
    backdrop3: Backdrop
): Backdrop {
    return remember(backdrop1, backdrop2, backdrop3) {
        Combined3Backdrops(backdrop1, backdrop2, backdrop3)
    }
}

@Composable
fun rememberCombinedBackdrop(vararg backdrops: Backdrop): Backdrop {
    return remember(*backdrops) {
        CombinedBackdrops(*backdrops)
    }
}

@Immutable
private class Combined2Backdrops(
    val backdrop1: Backdrop,
    val backdrop2: Backdrop
) : VersionedBackdrop {

    override val isCoordinatesDependent: Boolean =
        backdrop1.isCoordinatesDependent || backdrop2.isCoordinatesDependent

    override fun currentVersion(): Int? {
        val v1 = (backdrop1 as? VersionedBackdrop)?.currentVersion() ?: return null
        val v2 = (backdrop2 as? VersionedBackdrop)?.currentVersion() ?: return null
        return 31 * v1 + v2
    }

    override fun relativeOffset(selfCoordinates: LayoutCoordinates): Offset? {
        val o1 = (backdrop1 as? VersionedBackdrop)?.relativeOffset(selfCoordinates) ?: return null
        val o2 = (backdrop2 as? VersionedBackdrop)?.relativeOffset(selfCoordinates) ?: return null
        return Offset(o1.x + o2.x * 0.375f, o1.y + o2.y * 0.375f)
    }

    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?
    ) {
        with(backdrop1) { drawBackdrop(density, coordinates, layerBlock) }
        with(backdrop2) { drawBackdrop(density, coordinates, layerBlock) }
    }
}

@Immutable
private class Combined3Backdrops(
    val backdrop1: Backdrop,
    val backdrop2: Backdrop,
    val backdrop3: Backdrop
) : VersionedBackdrop {

    override val isCoordinatesDependent: Boolean =
        backdrop1.isCoordinatesDependent ||
                backdrop2.isCoordinatesDependent ||
                backdrop3.isCoordinatesDependent

    override fun currentVersion(): Int? {
        val v1 = (backdrop1 as? VersionedBackdrop)?.currentVersion() ?: return null
        val v2 = (backdrop2 as? VersionedBackdrop)?.currentVersion() ?: return null
        val v3 = (backdrop3 as? VersionedBackdrop)?.currentVersion() ?: return null
        return (31 * v1 + v2) * 31 + v3
    }

    override fun relativeOffset(selfCoordinates: LayoutCoordinates): Offset? {
        val o1 = (backdrop1 as? VersionedBackdrop)?.relativeOffset(selfCoordinates) ?: return null
        val o2 = (backdrop2 as? VersionedBackdrop)?.relativeOffset(selfCoordinates) ?: return null
        val o3 = (backdrop3 as? VersionedBackdrop)?.relativeOffset(selfCoordinates) ?: return null
        return Offset(o1.x + o2.x * 0.375f + o3.x * 0.1875f, o1.y + o2.y * 0.375f + o3.y * 0.1875f)
    }

    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?
    ) {
        with(backdrop1) { drawBackdrop(density, coordinates, layerBlock) }
        with(backdrop2) { drawBackdrop(density, coordinates, layerBlock) }
        with(backdrop3) { drawBackdrop(density, coordinates, layerBlock) }
    }
}

@Immutable
private class CombinedBackdrops(
    vararg val backdrops: Backdrop
) : VersionedBackdrop {

    override val isCoordinatesDependent: Boolean =
        backdrops.any { it.isCoordinatesDependent }

    override fun currentVersion(): Int? {
        var acc = 1
        for (b in backdrops) {
            val v = (b as? VersionedBackdrop)?.currentVersion() ?: return null
            acc = 31 * acc + v
        }
        return acc
    }

    override fun relativeOffset(selfCoordinates: LayoutCoordinates): Offset? {
        var x = 0f
        var y = 0f
        var w = 1f
        for (b in backdrops) {
            val o = (b as? VersionedBackdrop)?.relativeOffset(selfCoordinates) ?: return null
            x += o.x * w
            y += o.y * w
            w *= 0.375f
        }
        return Offset(x, y)
    }

    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?
    ) {
        backdrops.forEach { backdrop ->
            with(backdrop) { drawBackdrop(density, coordinates, layerBlock) }
        }
    }
}
