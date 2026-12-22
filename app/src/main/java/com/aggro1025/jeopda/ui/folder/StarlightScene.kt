package com.aggro1025.jeopda.ui.folder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.onSizeChanged
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.aggro1025.jeopda.ui.theme.FolderTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val ArtSize = Size(360f, 232f)
private val Gift = Offset(200f, 113f)
private val Rose = Offset(110f, 180f)
private val Lantern = Offset(107f, 179f)

private fun skyPoints(vararg coordinates: Int) =
    coordinates.toList().chunked(2).map { (x, y) -> Offset(x.toFloat(), y.toFloat()) }

private data class TravelSky(
    val stars: List<Offset>,
    val planet: Offset,
    val planetScale: Float,
    val moon: Offset,
    val moonRadius: Float,
    val clouds: List<Offset>,
    val cloudTint: Color,
)

private fun FolderTheme.travelSky() = when (this) {
    FolderTheme.STAR_NAP -> TravelSky(
        skyPoints(46, 33, 118, 45, 166, 99, 318, 19, 282, 142), Offset(282f, 73f), 1.42f,
        Offset(90f, 76f), 8f, skyPoints(52, 124, 310, 146, 12, 174, 345, 175), Color(0xFFFFADA8),
    )
    FolderTheme.STAR_STORY -> TravelSky(
        skyPoints(64, 80, 104, 50, 214, 61, 312, 31, 249, 123), Offset(290f, 73f), .92f,
        Offset(333f, 108f), 8f, skyPoints(20, 150, 332, 152), Color(0xFFBAC4EB),
    )
    FolderTheme.STAR_CATCH -> TravelSky(
        skyPoints(41, 29, 110, 67, 234, 26, 326, 112, 133, 140), Offset(89f, 61f), .66f,
        Offset(296f, 46f), 32f, skyPoints(11, 110, 335, 96), Color(0xFF69968B),
    )
    else -> TravelSky(
        skyPoints(69, 43, 198, 26, 231, 94, 82, 144, 324, 127), Offset(290f, 58f), 1f,
        Offset(54f, 98f), 16f, skyPoints(17, 135, 333, 126), Color(0xFF7F8DB9),
    )
}
private val Ink = Color(0xFF333047)
private val Gold = Color(0xFFFFDC89)
private val Cream = Color(0xFFFFE8BB)
private val Mint = Color(0xFF85AE9D)

private enum class Layer { STAR, PLANET, MOON, SKY, BOY, FOX, CLOUD, FLOWER, SATELLITE, BOOK, LANTERN, FLAG, GIFT }
private data class Hit(val layer: Layer, val position: Offset, val cloudIndex: Int? = null)
private data class Pulse(val position: Offset, val started: Float) {
    fun age(time: Float) = (time - started).coerceAtLeast(0f)
}

private class TravelScene(val theme: FolderTheme) {
    var time by mutableFloatStateOf(0f)
    var gaze by mutableStateOf(Offset(199f, 110f))
    var asleep by mutableStateOf(theme == FolderTheme.STAR_NAP)
    var constellation by mutableStateOf<List<Offset>>(emptyList())
    var spark by mutableStateOf<Pulse?>(null)
    var meteor by mutableStateOf<Pulse?>(null)
    var meteorVector by mutableStateOf(Offset.Zero)
    var moonlight by mutableStateOf<Pulse?>(null)
    var pet by mutableStateOf<Pulse?>(null)
    var yawn by mutableStateOf<Pulse?>(null)
    var boyReaction by mutableStateOf<Pulse?>(null)
    var wobble by mutableStateOf<Pulse?>(null)
    var propPulse by mutableStateOf<Pulse?>(null)
    var activeProp by mutableStateOf<Layer?>(null)
    var pages by mutableStateOf(0)
    var lantern by mutableStateOf(theme == FolderTheme.STAR_STORY)
    var holding by mutableStateOf(false)
    var paw by mutableStateOf<Pulse?>(null)
    var gift by mutableStateOf(Gift)
    private val cloudShifts = mutableStateMapOf<Int, Offset>()
    var dragging by mutableStateOf<Layer?>(null)
    var planetOffset by mutableStateOf(Offset.Zero)
    var planetRelease by mutableStateOf<Pulse?>(null)

    val design = theme.travelSky()
    var skyLift by mutableFloatStateOf(0f)
    var topEdge by mutableFloatStateOf(0f)

    fun edgeDistance(point: Offset) = minOf(point.x - 11f, 349f - point.x, point.y - topEdge, 223f - point.y)

    private fun keepPlanetInside(point: Offset): Offset {
        // The ring tilts during a tap. Leave room for its diagonal and for the flag or satellite.
        val ring = 35f * design.planetScale
        val right = if (theme == FolderTheme.STAR_FRIEND) 70f else ring + 15f
        val top = if (theme == FolderTheme.STAR_STORY) 51f else ring + 9f
        return point.clamped(12f + ring, 360f - right, topEdge + top, 165f - ring * .38f)
    }
    fun sky(point: Offset): Offset {
        val lift = skyLift * (1f - point.y / 184f).coerceIn(0f, 1f)
        return point - Offset(0f, lift)
    }
    fun bodyTop(point: Offset, extra: Float) = sky(point) - Offset(0f, minOf(skyLift, extra))
    val moonCenter get() = bodyTop(design.moon, if (theme == FolderTheme.STAR_CATCH) 15f else 9f)
        .clamped(14f + design.moonRadius, 346f - design.moonRadius,
            topEdge + design.moonRadius + 4f, 176f)
    val planetHome get() = keepPlanetInside(bodyTop(design.planet, if (theme == FolderTheme.STAR_STORY) 12f else 23f))
    fun cloudPosition(index: Int): Offset {
        val drift = sin(time * .7f + index * 1.4f) * if (theme == FolderTheme.STAR_NAP) 15f else 10f
        return sky(design.clouds[index]) + (cloudShifts[index] ?: Offset.Zero) + Offset(drift, 0f)
    }

    fun planetPosition(): Offset {
        val release = planetRelease ?: return planetHome + planetOffset
        val t = (release.age(time) / 0.55f).coerceAtMost(1f)
        return planetHome + release.position * ((1f - t) * (1f - t))
    }

    fun hit(point: Offset): Hit {
        fun near(center: Offset, radius: Float) = (point - center).getDistance() < radius
        if (theme == FolderTheme.STAR_CATCH && !holding && near(gift, 18f)) return Hit(Layer.GIFT, gift)
        if (theme == FolderTheme.STAR_STORY && near(planetPosition() + Offset(13f, -34f), 15f)) {
            return Hit(Layer.FLAG, point)
        }
        val planet = planetPosition()
        if (near(planet, maxOf(20f, 32f * design.planetScale))) return Hit(Layer.PLANET, planet)
        if (theme == FolderTheme.STAR_FRIEND && near(planet + Offset(48f, 25f), 15f)) return Hit(Layer.SATELLITE, point)
        if (near(moonCenter, maxOf(17f, design.moonRadius + 7f))) return Hit(Layer.MOON, moonCenter)
        design.stars.map(::sky).firstOrNull { near(it, 15f) }?.let { return Hit(Layer.STAR, it) }
        if (theme == FolderTheme.STAR_FRIEND && near(Rose, 24f)) return Hit(Layer.FLOWER, point)
        if (theme == FolderTheme.STAR_STORY && near(Lantern, 23f)) return Hit(Layer.LANTERN, point)
        if (theme == FolderTheme.STAR_STORY && near(Offset(164f, 179f), 17f)) return Hit(Layer.BOOK, point)
        if (point.x in 195f..275f && point.y in 126f..216f) return Hit(Layer.FOX, point)
        if (point.x in 113f..195f && point.y in 109f..215f) return Hit(Layer.BOY, point)
        design.clouds.indices.firstOrNull { near(cloudPosition(it), 29f) }?.let {
            return Hit(Layer.CLOUD, point, cloudIndex = it)
        }
        return Hit(Layer.SKY, point)
    }

    fun tap(hit: Hit) {
        val pulse = Pulse(hit.position, time)
        when (hit.layer) {
            Layer.STAR, Layer.GIFT -> { gaze = hit.position; spark = pulse }
            Layer.MOON -> { gaze = hit.position; moonlight = pulse }
            Layer.PLANET -> { gaze = hit.position; wobble = pulse }
            Layer.FOX -> if (theme == FolderTheme.STAR_CATCH && holding) paw = Pulse(gift, time) else pet = pulse
            Layer.BOY -> {
                boyReaction = pulse
                gaze = hit.position
                when (theme) {
                    FolderTheme.STAR_NAP -> { asleep = !asleep; if (!asleep) yawn = pulse }
                    FolderTheme.STAR_STORY -> { pages++; activateProp(Layer.BOOK, pulse) }
                    FolderTheme.STAR_CATCH -> if (holding) { holding = false; gift = Gift } else spark = Pulse(gift, time)
                    else -> spark = pulse
                }
            }
            Layer.BOOK -> { boyReaction = pulse; pages++; activateProp(Layer.BOOK, pulse) }
            Layer.LANTERN -> lantern = !lantern
            Layer.CLOUD -> hit.cloudIndex?.let { index ->
                val previous = cloudShifts[index] ?: Offset.Zero
                val direction = if (design.clouds[index].x < 180f) 1f else -1f
                cloudShifts[index] = Offset(if (previous.x * direction < 18f) 36f * direction else 0f, previous.y)
            }
            Layer.FLOWER, Layer.FLAG, Layer.SATELLITE -> activateProp(hit.layer, pulse)
            Layer.SKY -> Unit
        }
    }

    private fun activateProp(layer: Layer, pulse: Pulse) {
        activeProp = layer
        propPulse = pulse
    }

    fun propAge(layer: Layer) = if (activeProp == layer) propPulse?.age(time) ?: 5f else 5f

    fun connect(hit: Hit) {
        val points = design.stars.map(::sky) + if (theme == FolderTheme.STAR_CATCH) listOf(gift) else emptyList()
        constellation = if (constellation.isNotEmpty()) emptyList() else listOf(hit.position) +
            points.filter { it != hit.position }.sortedBy { (it - hit.position).getDistance() }.take(3)
        gaze = hit.position
        spark = Pulse(hit.position, time)
    }

    fun drag(hit: Hit, point: Offset, delta: Offset) {
        dragging = hit.layer
        when (hit.layer) {
            Layer.PLANET -> {
                planetRelease = null
                val moved = keepPlanetInside(hit.position + delta)
                planetOffset = moved - planetHome
                gaze = moved
            }
            Layer.GIFT -> { holding = false; gift = point.clamped(42f, 318f, topEdge + 29f, 194f); gaze = gift }
            Layer.CLOUD -> hit.cloudIndex?.let { index ->
                val origin = sky(design.clouds[index])
                val previous = cloudShifts[index] ?: Offset.Zero
                cloudShifts[index] = (previous + delta).clamped(
                    minOf(0f, 25f - origin.x).coerceAtLeast(-53f),
                    maxOf(0f, 335f - origin.x).coerceAtMost(62f),
                    -18f, 20f,
                )
            }
            Layer.FOX -> pet = Pulse(point, time)
            else -> Unit
        }
    }

    fun finishDrag(hit: Hit, point: Offset, cancelled: Boolean) {
        when (hit.layer) {
            Layer.PLANET -> { planetRelease = Pulse(planetOffset, time); planetOffset = Offset.Zero }
            Layer.GIFT -> {
                val boyDistance = (point - Offset(158f, 168f)).getDistance()
                val foxDistance = (point - Offset(228f, 179f)).getDistance()
                holding = !cancelled && boyDistance < 49f && boyDistance <= foxDistance
                if (holding) gift = Offset(173f, 178f)
                if (!cancelled && !holding && foxDistance < 50f) {
                    gift = Offset(215f, 183f)
                    paw = Pulse(gift, time)
                }
                gaze = gift
            }
            Layer.SKY -> if (!cancelled) {
                val delta = point - hit.position
                meteorVector = delta / delta.getDistance().coerceAtLeast(1f) * 160f
                meteor = Pulse(hit.position, time)
            }
            else -> Unit
        }
        dragging = null
    }
}

private fun Offset.clamped(left: Float, right: Float, top: Float, bottom: Float) =
    Offset(x.coerceIn(left, right), y.coerceIn(top, bottom))

private data class SceneLayout(val scale: Float, val origin: Offset) {
    fun point(screen: Offset) = (screen - origin) / scale

    companion object {
        fun of(width: Float, height: Float): SceneLayout {
            val scale = minOf(width / ArtSize.width, height / ArtSize.height).coerceAtLeast(0.001f)
            return SceneLayout(scale, Offset((width - ArtSize.width * scale) / 2, height - ArtSize.height * scale))
        }
    }
}

@Composable
internal fun StarlightScene(theme: FolderTheme, modifier: Modifier = Modifier, animated: Boolean = true) {
    val scene = remember(theme) { TravelScene(theme) }
    val artwork = rememberTravelCharacters(theme)
    val context = LocalContext.current
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    var screenOn by remember(context) { mutableStateOf(context.getSystemService(PowerManager::class.java).isInteractive) }
    if (animated) {
        DisposableEffect(context) {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_SCREEN_OFF)
            }
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    screenOn = context.getSystemService(PowerManager::class.java).isInteractive
                }
            }
            ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            screenOn = context.getSystemService(PowerManager::class.java).isInteractive
            onDispose { context.unregisterReceiver(receiver) }
        }
    }
    val active = animated && screenOn && lifecycle.isAtLeast(Lifecycle.State.RESUMED)
    LaunchedEffect(scene, active) {
        if (!active) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            if (now - last >= 30_000_000) {
                scene.time += ((now - last) / 1_000_000_000f).coerceAtMost(0.075f)
                last = now
            }
        }
    }
    val gestures = if (!active) Modifier else Modifier.pointerInput(scene) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = true)
            val layout = SceneLayout.of(size.width.toFloat(), size.height.toFloat())
            val start = layout.point(down.position)
            if (start.x !in 0f..360f || start.y !in -(layout.origin.y / layout.scale)..232f) return@awaitEachGesture
            val hit = scene.hit(start)
            val star = hit.layer == Layer.STAR || hit.layer == Layer.GIFT
            down.consume()
            var point = start
            var last = start
            var dragging = false
            var connected = false
            try {
                while (true) {
                    val event = if (star && !connected && !dragging) {
                        val remaining = viewConfiguration.longPressTimeoutMillis - (android.os.SystemClock.uptimeMillis() - down.uptimeMillis)
                        if (remaining <= 0L) null else withTimeoutOrNull(remaining) { awaitPointerEvent() }
                    } else awaitPointerEvent()
                    if (event == null) {
                        scene.connect(hit)
                        connected = true
                        continue
                    }
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (change.isConsumed || event.changes.any { it.id != down.id && it.pressed }) break
                    point = layout.point(change.position)
                    change.consume()
                    if (!change.pressed) {
                        if (dragging) scene.finishDrag(hit, point, cancelled = false)
                        else if (!connected) {
                            if (star && change.uptimeMillis - down.uptimeMillis >= viewConfiguration.longPressTimeoutMillis) {
                                scene.connect(hit)
                            } else scene.tap(hit)
                        }
                        dragging = false
                        break
                    }
                    if (!connected && (change.position - down.position).getDistance() > viewConfiguration.touchSlop) dragging = true
                    if (dragging) scene.drag(hit, point, point - if (hit.layer == Layer.CLOUD) last else start)
                    last = point
                }
            } finally {
                if (dragging) scene.finishDrag(hit, point, cancelled = true)
            }
        }
    }
    Canvas(modifier.onSizeChanged {
        val fit = SceneLayout.of(it.width.toFloat(), it.height.toFloat())
        scene.topEdge = -fit.origin.y / fit.scale
        scene.skyLift = (fit.origin.y / fit.scale * .91f).coerceIn(0f, 86f)
    }.then(gestures)) {
        val layout = SceneLayout.of(size.width, size.height)
        val width = size.width
        val height = size.height
        if (theme == FolderTheme.STAR_STORY) {
            // The bough leads in from above the play area. Labels remain a higher layer.
            withTransform({
                translate(layout.origin.x, layout.origin.y)
                scale(layout.scale, layout.scale, pivot = Offset.Zero)
            }) { hangingStars(scene, -layout.origin.y / layout.scale) }
        }
        clipRect(right = width, bottom = height) {
            withTransform({
                translate(layout.origin.x, layout.origin.y)
                scale(layout.scale, layout.scale, pivot = Offset.Zero)
            }) { drawTravelScene(scene, artwork) }
        }
    }
}

/** One softly painted sky layer under both metadata and the animated scene. */
@Composable
internal fun StarlightBackdrop(theme: FolderTheme, modifier: Modifier = Modifier) {
    Canvas(modifier.drawWithCache {
        val w = size.width
        val h = size.height
        fun point(x: Float, y: Float) = Offset(w * x, h * y)
        val glowTint = when (theme) {
            FolderTheme.STAR_NAP -> Color(0xFFFF9997)
            FolderTheme.STAR_STORY -> Color(0xFFCAD9FF)
            FolderTheme.STAR_CATCH -> Color(0xFF82C1B5)
            else -> Color(0xFF95ACED)
        }
        val glowSpots = when (theme) {
            FolderTheme.STAR_NAP -> listOf(point(.1f, .37f), point(.54f, .48f), point(.98f, .31f))
            FolderTheme.STAR_STORY -> listOf(point(.19f, .33f), point(.48f, .48f), point(.93f, .2f))
            FolderTheme.STAR_CATCH -> listOf(point(.12f, .34f), point(.48f, .30f), point(.84f, .52f))
            else -> listOf(point(-.06f, .15f), point(.34f, .35f), point(.89f, .54f))
        }
        val washes = glowSpots.mapIndexed { index, center ->
            val radius = w * (.47f + .10f * index)
            val alpha = if (theme == FolderTheme.STAR_NAP) .16f else .18f
            Triple(center, radius, Brush.radialGradient(listOf(glowTint.copy(alpha = alpha),
                glowTint.copy(alpha = alpha * .32f), Color.Transparent), center, radius))
        }
        val seed = theme.ordinal * 17
        val dust = List(106) { i ->
            val x = .025f + ((i * 73 + seed) % 113) / 119f
            val y = -.065f + ((i * 47 + seed * 3) % 97) / 101f
            val subdued = (y < .19f && (x < .37f || x > .62f)) || (y in .12f..0.24f && x in .27f.. .74f)
            val radius = w * if (i % 17 == 0 && !subdued) .0044f else .00175f
            Triple(point(x, y), radius, Cream.copy(alpha = if (subdued) .18f else .22f + (i % 7) * .05f))
        }
        val crownStars = when (theme) {
            FolderTheme.STAR_NAP -> listOf(point(.20f, .023f), point(.49f, .035f), point(.81f, .018f))
            FolderTheme.STAR_STORY -> listOf(point(.11f, .019f), point(.43f, .030f), point(.69f, .022f), point(.92f, .018f))
            FolderTheme.STAR_CATCH -> listOf(point(.17f, .027f), point(.38f, .018f), point(.65f, .029f), point(.89f, .019f))
            else -> listOf(point(.13f, .019f), point(.35f, .032f), point(.62f, .017f), point(.86f, .024f))
        }
        val tracery = when (theme) {
            FolderTheme.STAR_FRIEND -> listOf(point(.23f, .30f), point(.33f, .24f), point(.40f, .27f), point(.45f, .35f))
            FolderTheme.STAR_CATCH -> listOf(point(.52f, .27f), point(.60f, .19f), point(.69f, .24f))
            else -> emptyList()
        }
        onDrawBehind {
            washes.forEach { (center, radius, brush) -> drawCircle(brush, radius, center) }
            tracery.zipWithNext().forEach { (a, b) -> drawLine(glowTint.copy(alpha = .29f), a, b, w * .0019f) }
            tracery.forEach { star(it, w * .0052f, Cream.copy(alpha = .62f), 4) }
            dust.forEach { (center, radius, color) -> drawCircle(color, radius, center) }
            crownStars.forEachIndexed { index, center ->
                val radius = w * if (index % 2 == 0) .009f else .0057f
                val halo = radius * 2.6f
                drawCircle(Brush.radialGradient(listOf(Gold.copy(alpha = .24f), Color.Transparent),
                    center = center, radius = halo), halo, center)
                star(center, radius, Cream.copy(alpha = if (index % 2 == 0) .88f else .70f), 4)
            }
            if (theme == FolderTheme.STAR_NAP) {
                cloud(point(.02f, .23f), glowTint.copy(alpha = .20f), w / 550f)
                cloud(point(.95f, .16f), glowTint.copy(alpha = .17f), w / 650f)
            }
        }
    }) {}
}

private fun DrawScope.oval(color: Color, x: Float, y: Float, w: Float, h: Float) =
    drawOval(color, Offset(x, y), Size(w, h))

private fun DrawScope.shape(color: Color, path: Path.() -> Unit) = drawPath(Path().apply(path), color)

private fun DrawScope.star(center: Offset, radius: Float, color: Color, points: Int = 5) {
    shape(color) {
        repeat(points * 2) { i ->
            val angle = i * PI / points - PI / 2
            val r = radius * if (i % 2 == 0) 1f else 0.45f
            val p = center + Offset(cos(angle).toFloat(), sin(angle).toFloat()) * r
            if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
        }
        close()
    }
}

private fun DrawScope.drawTravelScene(scene: TravelScene, artwork: TravelCharacters) {
    val time = scene.time
    val theme = scene.theme
    val nap = theme == FolderTheme.STAR_NAP
    val story = theme == FolderTheme.STAR_STORY
    val catch = theme == FolderTheme.STAR_CATCH
    val ground = theme.starlightColors.ground
    repeat(37) { i ->
        val phase = time * 1.5f + i
        val p = scene.sky(Offset(12f + (i * 71 % 339), 9f + (i * 47 % 155))) +
            Offset(sin(phase * .4f) * 2.5f, cos(phase * .35f) * 1.5f)
        val twinkle = (.5f + .5f * sin(phase)).coerceIn(0f, 1f)
        drawCircle(Cream.copy(alpha = .16f + .58f * twinkle),
            if (i % 6 == 0) 1.4f + twinkle * 1.2f else .9f, p)
    }
    scene.design.clouds.indices.forEach { index ->
        val center = scene.cloudPosition(index)
        val size = if (nap) 1.34f else .96f
        withTransform({ scale(size, size, center) }) {
            cloud(center, scene.design.cloudTint.copy(alpha = if (nap) .9f else .68f))
        }
    }
    scene.constellation.zipWithNext().forEach { (a, b) ->
        drawLine(Cream.copy(alpha = .55f), a, b, .72f)
    }
    scene.design.stars.forEachIndexed { i, point ->
        val p = scene.sky(point)
        val pulse = .5f + .5f * sin(time * 2.3f + i * 1.6f)
        val r = (if (i % 2 == 0) 6.5f else 4f) + pulse * 3.5f
        val glow = r * (2.0f + pulse * .7f)
        drawCircle(Brush.radialGradient(listOf(Gold.copy(alpha = .10f + pulse * .32f), Color.Transparent),
            p, glow), glow, p)
        star(p, r, Gold.copy(alpha = .72f + pulse * .28f), if (i % 2 == 0) 5 else 4)
    }
    val moonAge = scene.moonlight?.age(time) ?: 2f
    val moon = scene.moonCenter
    val radius = scene.design.moonRadius
    if (moonAge < 1.2f) repeat(3) {
        val ringRadius = radius + 5f + moonAge * 55f + it * 9f
        val edgeFade = ((scene.edgeDistance(moon) - ringRadius) / 8f).coerceIn(0f, 1f)
        if (edgeFade > 0f) {
            drawCircle(Gold.copy(alpha = .28f * (1 - moonAge / 1.2f) * edgeFade), ringRadius, moon, style = Stroke(2f))
        }
    }
    val moonPulse = .5f + .5f * sin(time * 1.35f)
    val moonGlow = radius * (1.6f + .45f * moonPulse)
    drawCircle(Brush.radialGradient(listOf(Gold.copy(alpha = .18f + .24f * moonPulse), Color.Transparent),
        center = moon, radius = moonGlow), moonGlow, moon)
    drawCircle(Cream, radius, moon)
    drawCircle(Color(0xFFE9BF83), radius * .25f, moon + Offset(radius * .32f, -radius * .2f))
    drawCircle(Color(0xFFE9BF83), radius * .16f, moon + Offset(-radius * .33f, radius * .4f))
    planet(scene)
    if (theme == FolderTheme.STAR_FRIEND) {
        val comet = scene.sky(Offset(69f, 43f))
        val tail = comet + Offset(75f, -22f) * (.8f + .2f * sin(time * 1.8f))
        drawLine(Brush.linearGradient(listOf(Cream.copy(alpha = .8f), Color.Transparent), comet, tail),
            comet, tail, 2f)
    }
    // Quiet sky animation uses the same paused scene clock and leaves touch-triggered meteors independent.
    val meteorPhase = (time + (theme.ordinal % 4) * .45f) % 6.5f
    if (meteorPhase in .8f..2.5f) {
        val progress = (meteorPhase - .8f) / 1.7f
        val head = scene.sky(Offset(72f + progress * 208f, 28f + progress * 31f))
        val tail = head - Offset(52f, 13f)
        val alpha = sin(progress * PI).toFloat() * (scene.edgeDistance(head) / 12f).coerceIn(0f, 1f)
        val clippedTail = tail.clamped(13f, 347f, scene.topEdge + 2f, 221f)
        if (alpha > 0f && (head - clippedTail).getDistance() > 1f) {
            drawLine(Brush.linearGradient(listOf(Color.Transparent, Gold.copy(alpha = alpha)), clippedTail, head),
                clippedTail, head, 2.5f)
            star(head, 4.5f, Cream.copy(alpha = alpha), 4)
        }
    }
    shape(ground) {
        moveTo(0f, 219f); quadraticTo(83f, 165f, 180f, 185f)
        quadraticTo(279f, 167f, 360f, 219f); lineTo(360f, 232f); lineTo(0f, 232f); close()
    }
    drawArc(Cream.copy(alpha = if (catch) .30f else .13f),
        203f, 134f, false, Offset(-14f, 180f), Size(388f, 135f), style = Stroke(1.7f))
    oval(Ink.copy(alpha = .13f), 124f, 192f, 146f, 12f)
    repeat(11) { i -> oval(Ink.copy(alpha = .23f), 13f + i * 32, 215f + (i * 11 % 9), 8f + (i % 3) * 4, 3f) }
    when (theme) {
        FolderTheme.STAR_FRIEND -> {
            val glassTop = Rose - Offset(17f, 18f)
            val shape = androidx.compose.ui.geometry.CornerRadius(16f)
            drawRoundRect(Color(0x2377BBDC), glassTop, Size(34f, 42f), shape)
            flower(Rose, scene.propAge(Layer.FLOWER), time = time)
            drawRoundRect(Cream.copy(alpha = .7f), glassTop, Size(34f, 42f), shape, style = Stroke(1.3f))
            oval(Color(0xFF9B817B), Rose.x - 20, Rose.y + 22, 40f, 6f)
        }
        FolderTheme.STAR_STORY -> lantern(Lantern, scene.lantern, time)
        else -> { flower(Offset(35f, 207f), 5f, .55f, time); flower(Offset(320f, 207f), 5f, .55f, time + 1.4f) }
    }
    val petting = (scene.pet?.age(time) ?: 5f) < 1.1f
    val pawAge = scene.paw?.age(time) ?: 5f
    if (catch || story) {
        sprigs(Offset(31f, 215f), if (catch) Mint else Color(0xFF8FAFC2), time)
        sprigs(Offset(316f, 216f), if (catch) Mint else Color(0xFF8FAFC2), time + 1.5f)
    }
    artwork.draw(this, scene.gaze, time, petting, scene.asleep,
        (scene.yawn?.age(time) ?: 5f) < .9f, scene.holding, pawAge, scene.pages,
        scene.propAge(Layer.BOOK), scene.boyReaction?.age(time) ?: 5f)
    if (nap && scene.asleep) {
        repeat(3) { i ->
            val at = Offset(250f + i * 9f, 154f - i * 8f - sin(time * 2 + i) * 7)
            drawLine(Cream, at, at + Offset(6f, 0f), 1.2f)
            drawLine(Cream, at + Offset(6f, 0f), at + Offset(0f, 5f), 1.2f)
            drawLine(Cream, at + Offset(0f, 5f), at + Offset(6f, 5f), 1.2f)
        }
    }
    if (catch) {
        val point = scene.gift + Offset(if (pawAge < .65f) sin(pawAge * 16f) * (1f - pawAge) * 11f else 0f, 0f)
        val glow = 29f + sin(time * 2.4f) * 7
        drawCircle(Brush.radialGradient(listOf(Gold.copy(alpha = .56f), Color.Transparent),
            center = point, radius = glow), glow, point)
        if (!scene.holding) repeat(5) { i ->
            val angle = -kotlin.math.PI + i * kotlin.math.PI / 4
            val direction = Offset(cos(angle).toFloat(), sin(angle).toFloat())
            val ray = 23f + sin(time * 2.4f + i * .8f) * 3f
            drawLine(Gold.copy(alpha = .73f), point + direction * 18f, point + direction * ray, 1.2f)
        }
        star(point, 13f, Gold)
    }
    scene.spark?.let { pulse ->
        val age = pulse.age(time)
        if (age < .85f) repeat(10) { i ->
            val radians = i * PI / 5
            val p = pulse.position + Offset(cos(radians).toFloat(), sin(radians).toFloat()) * (6f + age * (36f + i * 2))
            val edgeFade = (scene.edgeDistance(p) / 13f).coerceIn(0f, 1f)
            if (edgeFade > 0f) star(p, 3f - age * 2, Gold.copy(alpha = (1f - age / .85f) * edgeFade), 4)
        }
    }
    scene.meteor?.let { pulse ->
        val t = pulse.age(time) / .76f
        if (t < 1f) {
            val p = pulse.position + scene.meteorVector * t
            val edgeFade = (scene.edgeDistance(p) / 16f).coerceIn(0f, 1f)
            if (edgeFade > 0f) {
                val tail = p - scene.meteorVector * .35f
                val insideTail = tail.clamped(13f, 347f, scene.topEdge + 2f, 221f)
                val alpha = (1f - t) * edgeFade
                if ((insideTail - p).getDistance() > 1f) {
                    drawLine(Brush.linearGradient(listOf(Color.Transparent, Cream.copy(alpha = .75f * alpha)),
                        insideTail, p), insideTail, p, 3f)
                }
                star(p, 7f, Gold.copy(alpha = alpha))
            }
        }
    }
}

private fun DrawScope.cloud(p: Offset, tint: Color, scale: Float = 1f) {
    withTransform({ scale(scale, scale, p) }) {
        oval(tint, p.x - 29, p.y - 3, 69f, 15f)
        oval(tint, p.x - 18, p.y - 10, 24f, 20f)
        oval(tint, p.x, p.y - 18, 32f, 24f)
    }
}

private fun DrawScope.planet(scene: TravelScene) {
    val p = scene.planetPosition()
    val time = scene.time
    val age = scene.wobble?.age(time) ?: 3f
    val tilt = if (age < 1f) 25f * sin(age * 13f) * (1f - age) else 0f
    withTransform({
        translate(p.x, p.y)
        rotate(-19f + sin(time * .9f) * 8f + tilt, Offset.Zero)
        scale(scene.design.planetScale, scene.design.planetScale, Offset.Zero)
    }) {
        if (scene.theme == FolderTheme.STAR_STORY) {
            shape(Color(0xFFD0A897)) {
                moveTo(-26f, 3f); quadraticTo(-30f, -6f, -18f, -16f)
                quadraticTo(-7f, -24f, 3f, -19f); quadraticTo(21f, -22f, 26f, -8f)
                quadraticTo(30f, 5f, 16f, 15f); quadraticTo(2f, 24f, -19f, 16f)
                quadraticTo(-28f, 12f, -26f, 3f); close()
            }
            oval(Color(0xFFB68B8C), -18f, -8f, 9f, 5f)
            oval(Color(0xFFB68B8C), 6f, -13f, 8f, 6f)
            oval(Color(0xFFB68B8C), 2f, 7f, 14f, 6f)
        } else {
        oval(Color(0xFFD99D83), -23f, -23f, 46f, 46f)
        shape(Color(0xFFF5C79C)) {
            moveTo(-21f, -8f); quadraticTo(1f, -9f, 20f, -12f); quadraticTo(26f, -1f, 21f, 0f)
            quadraticTo(2f, 9f, -22f, 3f); close()
        }
        shape(Color(0xFFF3B090)) {
            moveTo(-19f, 12f); quadraticTo(7f, 10f, 23f, 5f); quadraticTo(17f, 25f, 0f, 22f)
            quadraticTo(-9f, 22f, -19f, 12f); close()
        }
        drawOval(Cream.copy(alpha = .9f), Offset(-34f, -7f), Size(68f, 14f), style = Stroke(2f))
        }
    }
    when (scene.theme) {
        FolderTheme.STAR_FRIEND -> {
            val q = p + Offset(48f, 25f + sin(time * 2f) * 7f)
            val propAge = scene.propAge(Layer.SATELLITE)
            val spin = if (propAge < 1f) propAge * 300 else time * 16
            withTransform({ translate(q.x, q.y); rotate(spin, Offset.Zero) }) {
                drawRect(Mint, Offset(-9f, -3f), Size(18f, 6f))
                drawCircle(Cream, 5f, Offset.Zero)
                drawLine(Cream, Offset.Zero, Offset(1f, -8f), 1.3f)
            }
        }
        FolderTheme.STAR_STORY -> {
            val q = p + Offset(12f, -27f)
            val propAge = scene.propAge(Layer.FLAG)
            val flutter = sin(time * 3f) * 4 + if (propAge < .8f) sin(propAge * 32) * 7 else 0f
            drawLine(Ink, q + Offset(-2f, 10f), q + Offset(3f, -15f), 2f)
            shape(Color(0xFFF3A79C)) {
                moveTo(q.x + 3, q.y - 15); quadraticTo(q.x + 13, q.y - 19 + flutter, q.x + 22, q.y - 13)
                lineTo(q.x + 21, q.y - 5); quadraticTo(q.x + 10, q.y - 10 + flutter, q.x + 2, q.y - 7); close()
            }
        }
        else -> Unit
    }
}

private fun DrawScope.flower(origin: Offset, age: Float, scale: Float = 1f, time: Float = 0f) {
    val sway = sin(time * 1.6f) * 2.5f * scale
    val tapSway = if (age < 1f) sin(age * 19f) * 7f * (1f - age) else 0f
    val p = origin + Offset(sway + tapSway, 0f)
    drawLine(Mint, origin + Offset(0f, 24f * scale), p, 3f * scale)
    oval(Mint, origin.x - 10 * scale, origin.y + 11 * scale, 12 * scale, 6 * scale)
    oval(Mint, origin.x + scale, origin.y + 6 * scale, 11 * scale, 6 * scale)
    repeat(5) { i ->
        val angle = i * PI * 2 / 5
        drawCircle(Color(0xFFF4A9A1), 4.8f * scale, p + Offset(cos(angle).toFloat(), sin(angle).toFloat()) * (6f * scale))
    }
    drawCircle(Gold, 3.8f * scale, p)
}

private fun DrawScope.lantern(p: Offset, on: Boolean, time: Float) {
    if (on) {
        val radius = 36f + 6f * sin(time * 2.4f)
        val center = p + Offset(0f, 9f)
        drawCircle(Brush.radialGradient(listOf(Gold.copy(alpha = .40f + .10f * sin(time * 2.4f)), Color.Transparent),
            center, radius), radius, center)
        drawCircle(Gold.copy(alpha = .22f), 23f, p + Offset(0f, 9f))
    }
    drawArc(Cream, 180f, 180f, false, p - Offset(6f, 17f), Size(12f, 13f), style = Stroke(2f))
    oval(Ink, p.x - 13, p.y - 10, 26f, 10f)
    drawRoundRect(Ink, p + Offset(-12f, -5f), Size(24f, 26f), androidx.compose.ui.geometry.CornerRadius(4f))
    drawRoundRect(if (on) Gold else Color(0xFFAA8390), p + Offset(-8f, -3f), Size(16f, 21f), androidx.compose.ui.geometry.CornerRadius(3f))
    if (on) star(p + Offset(0f, 8f), 6f, Cream, 4)
    drawLine(Ink, p + Offset(0f, -4f), p + Offset(0f, 20f), 1.3f)
}

private fun DrawScope.hangingStars(scene: TravelScene, top: Float) {
    val end = Offset(143f, scene.sky(Offset(143f, 18f)).y)
    val start = Offset(-8f, top - 31f)
    val bend = Offset(43f, top + 14f)
    val wood = Color(0xFF9F7E79)
    shape(wood.copy(alpha = .9f)) {
        moveTo(start.x, start.y)
        cubicTo(17f, start.y + 25f, bend.x, bend.y, end.x, end.y)
        quadraticTo(66f, end.y + 13f, 26f, top + 3f)
        lineTo(-8f, top + 2f)
        close()
    }
    drawLine(wood, Offset(42f, top + 3f), Offset(88f, top - 15f), 3f)
    for (i in 0..6) {
        val t = (i + 1) / 8f
        val at = Offset(24f + 16f * i, top + (end.y - top) * t + (i % 2) * 8f)
        val leafTint = if (i % 2 == 0) Mint else Color(0xFFABC08F)
        withTransform({ rotate((if (i % 2 == 0) -43f else 37f) + sin(scene.time * 1.7f + i) * 8f, at) }) {
            oval(leafTint.copy(alpha = .83f), at.x, at.y - 10f, 8f, 15f)
            drawLine(Cream.copy(alpha = .28f), at + Offset(4f, -8f), at + Offset(4f, 1f), .75f)
        }
    }
    scene.design.stars.take(2).forEachIndexed { index, anchor ->
        val point = scene.sky(anchor)
        val fraction = (point.x / end.x).coerceIn(0f, 1f)
        val attach = Offset(point.x, top + (end.y - top) * fraction - 1f)
        drawLine(Gold.copy(alpha = .69f), attach, point, 1f)
        val pulse = .5f + .5f * sin(scene.time * 2.0f + index * 1.8f)
        val radius = 20f + pulse * 7f
        drawCircle(Brush.radialGradient(listOf(Gold.copy(alpha = .25f + pulse * .25f), Color.Transparent),
            point, radius), radius, point)
    }
}

private fun DrawScope.sprigs(base: Offset, tint: Color, time: Float) {
    for (i in 0..3) {
        val tip = base + Offset((i - 1.5f) * 11f + sin(time * 1.7f + i) * 2.8f, -18f - (i % 2) * 10f)
        drawLine(tint.copy(alpha = .72f), base, tip, 1.6f)
        withTransform({ rotate((i - 1.5f) * 30f, tip) }) {
            oval(tint.copy(alpha = .74f), tip.x - 4.5f, tip.y - 4f, 9f, 16f)
        }
    }
}
