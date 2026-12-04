package com.aggro1025.jeopda.ui.theme

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import android.graphics.BitmapFactory
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** 나전칠기 색 */
object NJ {
    val gap = Color(0xFF070505)
    val lacquer = Color(0xFF0B0908)
    val panel = Color(0xFF08080A)
    val red = Color(0xFFA8322A)
    val gold = Color(0xFFD9B877)
    val pearl = listOf(
        Color(0xFFFFD9EE), Color(0xFFC6F3E6), Color(0xFFD8CCFF), Color(0xFFBEE2FF), Color(0xFFFFF0CC),
        Color(0xFFF6F2FF), Color(0xFFDDFFF3), Color(0xFFFFE2D8), Color(0xFFCFEFFF), Color(0xFFEBD6FF),
    )
    val pink = listOf(Color(0xFFFFE6EF), Color(0xFFFBD3E2), Color(0xFFFFF3F6), Color(0xFFF4D9F0), Color(0xFFFFEADF))
    val bark = listOf(Color(0xFFE6DCCB), Color(0xFFF2EADB), Color(0xFFD9CDB8))
    val callGreen = Color(0xFFBDE7C8)
    val endRed = Color(0xFFC9463C)

    /** 이어진 가는 자개 선 */
    val pearlLine: Brush = Brush.linearGradient(
        0f to Color(0xFFFBEFFF), 0.25f to Color(0xFFBFF0E2), 0.5f to Color(0xFFFFD6EA), 0.75f to Color(0xFFC9DCFF), 1f to Color(0xFFFFF2D6),
        start = Offset.Zero, end = Offset(90f, 30f), tileMode = TileMode.Mirror,
    )
    /** 옻칠 금선 */
    val goldLine: Brush = Brush.linearGradient(
        0f to Color(0xFF8A6A3A), 0.5f to Color(0xFFE6CB8E), 1f to Color(0xFFA4824B),
        start = Offset.Zero, end = Offset(120f, 40f), tileMode = TileMode.Mirror,
    )
    /** 진주빛 글자 */
    val pearlText: Brush = Brush.linearGradient(
        0f to Color.White, 0.3f to Color(0xFFE8EEF3), 0.55f to Color(0xFFF3E3EE), 0.8f to Color(0xFFDDEFF0), 1f to Color(0xFFE4E2F6),
        start = Offset.Zero, end = Offset(160f, 60f), tileMode = TileMode.Mirror,
    )
    /** 모든 자개에 같은 방향(왼쪽 위)에서 비치는 빛 */
    val sheen: Brush = Brush.linearGradient(
        0f to Color.White.copy(alpha = 0.25f), 0.45f to Color.White.copy(alpha = 0.04f), 0.8f to Color(0x1FAADCFF), 1f to Color(0x2EFFC8E6),
        start = Offset.Zero, end = Offset(384f, 470f),
    )
}

/**
 * 깨뜨려 붙이기: 모양 안을 같은 크기의 자개 조각(삼각형)으로 채운다. 조각 사이는 옻칠 틈.
 * 조각은 색·밝기별로 몇 개의 경로로 묶어 그리기 부담을 줄인다.
 */
class Crackle(val motif: Path, val pieces: List<Pair<Color, Path>>, val spots: List<Offset>)

fun crackle(motif: Path, box: Rect, pal: List<Color>, seed: Int, cell: Float = 4.6f, lightScale: Float = 900f): Crackle {
    val rnd = Random(seed)
    val nx = kotlin.math.ceil(box.width / cell).toInt() + 1
    val ny = kotlin.math.ceil(box.height / cell).toInt() + 1
    val px = FloatArray((nx + 1) * (ny + 1)); val py = FloatArray((nx + 1) * (ny + 1))
    for (j in 0..ny) for (i in 0..nx) {
        px[j * (nx + 1) + i] = box.left + (i - 0.5f + rnd.nextFloat()) * cell
        py[j * (nx + 1) + i] = box.top + (j - 0.5f + rnd.nextFloat()) * cell
    }
    val buckets = HashMap<Int, Path>()
    val colors = HashMap<Int, Color>()
    val spots = ArrayList<Offset>()
    fun tri(a: Int, b: Int, c: Int) {
        val cx = (px[a] + px[b] + px[c]) / 3; val cy = (py[a] + py[b] + py[c]) / 3
        val k = 0.94f // 조각을 조금 줄여서 틈을 만든다
        val ci = rnd.nextInt(pal.size)
        val light = 0.8f + 0.2f * (1 - min(1f, (cx + cy) / lightScale))
        val lv = ((light * (0.9f + rnd.nextFloat() * 0.1f) - 0.7f) / 0.3f * 3).toInt().coerceIn(0, 3)
        val key = ci * 4 + lv
        val path = buckets.getOrPut(key) { Path() }
        colors.getOrPut(key) { lerp(NJ.gap, pal[ci], 0.74f + lv * 0.085f) }
        path.moveTo(cx + (px[a] - cx) * k, cy + (py[a] - cy) * k)
        path.lineTo(cx + (px[b] - cx) * k, cy + (py[b] - cy) * k)
        path.lineTo(cx + (px[c] - cx) * k, cy + (py[c] - cy) * k)
        path.close()
        if (rnd.nextFloat() < 0.05f) spots += Offset(cx, cy)
    }
    for (j in 0 until ny) for (i in 0 until nx) {
        val a = j * (nx + 1) + i; val b = a + 1; val c = a + nx + 2; val e = a + nx + 1
        if (rnd.nextFloat() < 0.5f) { tri(a, b, c); tri(a, c, e) } else { tri(a, b, e); tri(b, c, e) }
    }
    return Crackle(motif, buckets.keys.sorted().map { colors[it]!! to buckets[it]!! }, spots)
}

fun crackle(d: String, box: Rect, pal: List<Color>, seed: Int, cell: Float = 4.6f) = crackle(pathOf(d), box, pal, seed, cell)

/** 자개 조각 모양을 그린다. sweep: 지나가는 빛 띠의 위치(대각선 좌표), sweepA: 그 세기 */
fun DrawScope.drawCrackle(c: Crackle, sweep: Float = 0f, sweepA: Float = 0f, alpha: Float = 1f) {
    clipPath(c.motif) {
        drawPath(c.motif, NJ.gap, alpha)
        c.pieces.forEach { (col, p) -> drawPath(p, col, alpha) }
        drawPath(c.motif, NJ.sheen, alpha)
        if (sweepA > 0.01f) {
            val d = 0.7071f
            drawPath(
                c.motif,
                Brush.linearGradient(
                    0f to Color.Transparent, 0.5f to Color.White.copy(alpha = 0.55f * sweepA), 1f to Color.Transparent,
                    start = Offset((sweep - 26) * d, (sweep - 26) * d), end = Offset((sweep + 26) * d, (sweep + 26) * d),
                ),
            )
        }
    }
}

fun circlePath(cx: Float, cy: Float, r: Float) = Path().apply { addOval(Rect(cx - r, cy - r, cx + r, cy + r)) }

fun ringPath(cx: Float, cy: Float, r: Float, inner: Float) = Path().apply {
    addOval(Rect(cx - r, cy - r, cx + r, cy + r))
    addOval(Rect(cx - inner, cy - inner, cx + inner, cy + inner))
    fillType = PathFillType.EvenOdd
}

private fun f(v: Float) = f1(v)

/** 학 한 마리 (자기 좌표, 원점 = 몸 가운데) */
class Crane(seed: Int) {
    val wingUp = crackle("M-10,-4C-23,-25 -9,-57 44,-84Q40,-72 28,-61Q43,-70 48,-74Q42,-58 27,-47Q42,-55 46,-58Q39,-43 25,-34Q36,-39 39,-42Q32,-26 14,-4Z", Rect(-24f, -90f, 50f, 2f), NJ.pearl, seed + 2)
    val wingDown = crackle("M2,4C20,22 48,38 74,30Q58,25 48,19Q62,25 67,24Q49,12 36,9Q48,12 51,10Q33,1 18,0Z", Rect(-10f, -10f, 80f, 36f), NJ.pearl, seed + 1)
    val body = crackle("M-24,-2C-14,-12 18,-10 30,2C18,10 -12,10 -24,-2Z", Rect(-26f, -14f, 32f, 12f), NJ.pearl, seed + 3)
    val neck = pathOf("M-22,-3C-35,-4 -37,-19 -47,-15")
    /** 날렵한 머리 (뒤통수에서 부리 쪽으로 가늘어짐) */
    val head = pathOf("M-46,-15C-47,-19.5 -53,-21.2 -58,-18.4C-59.6,-17.3 -60,-15.6 -59,-14.2C-54,-11.8 -48.5,-12 -46,-15Z")
    val headCr = crackle(head, Rect(-61f, -22f, -45f, -11f), NJ.pearl, seed + 4)
    val crown = pathOf("M-50,-19.2C-51.5,-21.2 -55,-21.4 -56.5,-19.6C-54.5,-19 -52,-18.6 -50,-19.2Z")
    val legs = pathOf("M26,2L58,8M24,4L56,12")
    val tips = pathOf("M-5,-8Q5,-39 28,-61M1,-5Q12,-30 27,-47M7,-4Q18,-23 25,-34")
    /** 길고 뾰족한 부리 */
    val beak = pathOf("M-58.6,-17.8L-79,-15.4L-58.8,-14.4Z")
}

/** 나전칠기 · 학 장면 (좌표는 시안 docs/design/najeon-theme.html 과 같다: 화면 판 x 12~372, y 14~452) */
class NajeonCraneArt {
    private val rnd = Random(3)
    val moon = crackle(circlePath(92f, 126f, 38f), Rect(52f, 86f, 132f, 166f), NJ.pearl, 11)
    val dots = ArrayList<Triple<Offset, Float, Color>>()
    val cranes = listOf(Crane(40) to floatArrayOf(262f, 248f, 1f), Crane(60) to floatArrayOf(168f, 196f, 0.5f))
    val clouds = ArrayList<Pair<Crackle, Path>>()
    val cloudBoxes = ArrayList<Rect>()
    val branch = crackle(
        "M372,446C352,428 336,412 318,402C302,394 286,380 272,360C262,346 250,338 232,332L234,328C252,333 266,342 276,356C290,375 305,389 321,397C340,407 356,422 372,438Z",
        Rect(228f, 324f, 374f, 448f), NJ.bark, 100,
    )
    val twig = pathOf("M300,384C296,368 296,350 306,334")
    val flowers = ArrayList<Pair<Crackle, Offset>>()
    val flowerSizes = ArrayList<Float>()
    // 글자 화면용 옅은 장식
    val faintMoon = crackle(circlePath(360f, 420f, 30f), Rect(328f, 388f, 392f, 452f), NJ.pearl, 5)
    val faintCloud: Pair<Crackle, Path>
    /** 반짝일 자리 */
    val spots: List<Offset>

    private fun cloudMotif(x: Float, y: Float, s: Float, seed: Int): Pair<Crackle, Path> {
        val d = "M${f(x - 8 * s)},${f(y + 10 * s)}" +
            "c${f(10 * s)},${f(-2 * s)} ${f(13 * s)},${f(-9 * s)} ${f(21 * s)},${f(-9 * s)}" +
            "c${f(-3 * s)},${f(-12 * s)} ${f(19 * s)},${f(-17 * s)} ${f(25 * s)},${f(-5 * s)}" +
            "c${f(12 * s)},${f(-4 * s)} ${f(23 * s)},${f(8 * s)} ${f(12 * s)},${f(13 * s)}" +
            "c${f(-8 * s)},${f(5 * s)} ${f(-17 * s)},${f(-4 * s)} ${f(-10 * s)},${f(-7 * s)}" +
            "c${f(4 * s)},${f(-2 * s)} ${f(7 * s)},${f(2 * s)} ${f(3 * s)},${f(3 * s)}" +
            "M${f(x - 2 * s)},${f(y + 15 * s)}q${f(17 * s)},${f(-5 * s)} ${f(33 * s)},0t${f(35 * s)},${f(-2 * s)}"
        val tail = "M${f(x + 8 * s)},${f(y + 19 * s)}q${f(18 * s)},${f(-3 * s)} ${f(32 * s)},0"
        return crackle(d, Rect(x - 12 * s, y - 24 * s, x + 56 * s, y + 20 * s), NJ.pearl, seed) to pathOf(tail)
    }

    init {
        repeat(12) { i ->
            val x = 30 + rnd.nextFloat() * 324; val y = 34 + rnd.nextFloat() * 250
            if (!(x > 200 && y < 170)) dots += Triple(Offset(x, y), 0.8f + rnd.nextFloat() * 1.2f, NJ.pearl[i % NJ.pearl.size])
        }
        listOf(Triple(34f, 336f, 1.15f), Triple(118f, 392f, 0.9f), Triple(250f, 292f, 0.75f)).forEachIndexed { i, (x, y, s) ->
            clouds += cloudMotif(x, y, s, 70 + i * 10)
            cloudBoxes += Rect(x - 12 * s, y - 24 * s, x + 76 * s, y + 20 * s)
        }
        listOf(Triple(262f, 344f, 1f), Triple(234f, 330f, 0.85f), Triple(306f, 332f, 0.9f), Triple(322f, 398f, 1.05f), Triple(348f, 422f, 0.9f), Triple(290f, 372f, 0.7f))
            .forEachIndexed { i, (cx, cy, s) ->
                val p = Path()
                for (k in 0 until 5) {
                    val a = -PI.toFloat() / 2 + k * 2 * PI.toFloat() / 5
                    p.addOval(Rect(cx + cos(a) * 5.2f * s - 4.6f * s, cy + sin(a) * 5.2f * s - 4.6f * s, cx + cos(a) * 5.2f * s + 4.6f * s, cy + sin(a) * 5.2f * s + 4.6f * s))
                }
                flowers += crackle(p, Rect(cx - 12 * s, cy - 12 * s, cx + 12 * s, cy + 12 * s), NJ.pink, 110 + i) to Offset(cx, cy)
                flowerSizes += s
            }
        faintCloud = cloudMotif(20f, 430f, 0.9f, 7)
        spots = (moon.spots + clouds.flatMap { it.first.spots } + flowers.flatMap { it.first.spots }).take(40)
    }

    companion object {
        const val LEFT = 12f
        const val TOP = 14f
        const val WIDTH = 360f
        const val HEIGHT = 438f
        val instance: NajeonCraneArt by lazy { NajeonCraneArt() }
    }
}

/** 움직임 상태: 화면이 켜지거나 누르면 10초 움직이고 쉰다 */
class NajeonState {
    class P(val kind: Int, var x: Float, var y: Float, var vx: Float, var vy: Float, var rot: Float, val vr: Float, var age: Float, val life: Float, val size: Float, val color: Color)

    val frame = mutableLongStateOf(0L)
    var t = 0f
    var energy = 1f
    private var activeUntil = 0L
    private val rnd = Random(SystemClock.uptimeMillis())
    private fun r(a: Float, b: Float) = a + (b - a) * rnd.nextFloat()
    val craneBoost = FloatArray(2) { -1f }
    val cloudKick = FloatArray(3) { -1f }
    var moonFlash = 0f
    var sweep = -200f
    private var nextPetal = 1f
    val parts = ArrayList<P>()

    fun wake(now: Long) { activeUntil = now + 10_000L }
    fun busy(now: Long) = now < activeUntil || energy > 0.02f || parts.isNotEmpty() || craneBoost.any { it >= 0f } || cloudKick.any { it >= 0f }

    fun tap(x: Float, y: Float, now: Long, art: NajeonCraneArt, still: Boolean) {
        wake(now)
        if (still) return
        when {
            x in 190f..345f && y in 160f..285f -> { craneBoost[0] = 0f; dust(262f, 240f, 14) }
            x in 130f..210f && y in 150f..215f -> { craneBoost[1] = 0f; dust(168f, 192f, 8) }
            hypot(x - 92f, y - 126f) < 46f -> {
                moonFlash = 1f
                repeat(3) { i -> parts += P(1, 92f, 126f, 0f, 0f, 0f, 0f, -i * 0.25f, 1.6f, 38f, Color.White) }
            }
            x in 225f..375f && y in 320f..452f -> repeat(14) { petal(art, burst = true) }
            else -> {
                val hit = art.cloudBoxes.indexOfFirst { it.contains(Offset(x, y)) }
                if (hit >= 0) cloudKick[hit] = 0f else dust(x, y, 9)
            }
        }
    }

    private fun dust(x: Float, y: Float, n: Int) {
        repeat(n) { i ->
            val a = i * 2 * PI.toFloat() / n + r(-0.3f, 0.3f); val sp = r(30f, 80f)
            parts += P(0, x, y, cos(a) * sp, sin(a) * sp, r(0f, 90f), r(-200f, 200f), 0f, 1f, r(2f, 3.6f), NJ.pearl[rnd.nextInt(NJ.pearl.size)])
        }
    }

    private fun petal(art: NajeonCraneArt, burst: Boolean) {
        val (_, c) = art.flowers[rnd.nextInt(art.flowers.size)]
        parts += P(2, c.x + r(-4f, 4f), c.y, r(-14f, 4f) * (if (burst) 2f else 1f), r(6f, 16f), r(0f, 180f), r(-90f, 90f), 0f, r(3f, 4.5f), r(2.4f, 3.4f), NJ.pink[rnd.nextInt(NJ.pink.size)])
    }

    fun step(dt: Float, now: Long, still: Boolean, art: NajeonCraneArt) {
        val resting = still || now > activeUntil
        energy += ((if (resting) 0f else 1f) - energy) * (1 - exp(-dt * 1.6f))
        val e = if (still) 0f else energy
        t += dt * (if (still) 0f else 0.35f + 0.65f * e)
        for (i in craneBoost.indices) if (craneBoost[i] >= 0f) { craneBoost[i] += dt / 1.4f; if (craneBoost[i] >= 1f) craneBoost[i] = -1f }
        for (i in cloudKick.indices) if (cloudKick[i] >= 0f) { cloudKick[i] += dt / 2.4f; if (cloudKick[i] >= 1f) cloudKick[i] = -1f }
        moonFlash = max(0f, moonFlash - dt)
        // 자개 위를 지나가는 빛 (움직이는 동안 4초마다)
        sweep = if (e > 0.05f) ((t * 190f) % 900f) - 150f else -200f
        // 매화 꽃잎이 한두 장씩
        if (!still && e > 0.5f && t > nextPetal) { petal(art, burst = false); nextPetal = t + r(0.6f, 1.4f) }
        parts.removeAll { q ->
            q.age += dt
            if (q.age >= 0f) {
                when (q.kind) {
                    0 -> { q.vx *= 0.94f; q.vy = q.vy * 0.94f + 10 * dt; q.rot += q.vr * dt }
                    2 -> { q.vx += sin(q.age * 2.2f + q.rot) * 10 * dt; q.rot += q.vr * dt }
                }
                q.x += q.vx * dt; q.y += q.vy * dt
            }
            q.age >= q.life || q.y > 470f
        }
    }
}

/**
 * 나전칠기 · 학 화면 그림.
 * full = true: 홈 (보름달, 학 두 마리, 구름무늬, 매화 가지 + 움직임·누르기 반응)
 * full = false: 글자 화면 (검은 옻칠 바탕에 옅은 달·구름만)
 */
@Composable
fun NajeonScene(modifier: Modifier = Modifier, full: Boolean = true) {
    val art = remember { NajeonCraneArt.instance }
    val context = LocalContext.current
    val still = LocalInspectionMode.current
    val reduceMotion = remember { animationsOff(context) }
    val st = remember(reduceMotion) {
        NajeonState().also {
            if (reduceMotion) it.energy = 0f
            it.step(0f, SystemClock.uptimeMillis(), still || reduceMotion, art)
        }
    }
    if (full && !still) {
        val lifecycle = LocalLifecycleOwner.current.lifecycle
        LaunchedEffect(st, lifecycle) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                if (!reduceMotion) st.wake(SystemClock.uptimeMillis())
                var last = withFrameNanos { it }
                while (true) {
                    delay(if (st.busy(SystemClock.uptimeMillis())) 28L else 250L)
                    val now = withFrameNanos { it }
                    val dt = ((now - last) / 1e9f).coerceIn(0f, 0.3f)
                    last = now
                    val uptime = SystemClock.uptimeMillis()
                    if (reduceMotion && !st.busy(uptime)) continue
                    st.step(dt, uptime, false, art)
                    st.frame.longValue++
                }
            }
        }
    }
    val tapMod = if (full) Modifier.pointerInput(still) {
        detectTapGestures { o ->
            val s = size.width / NajeonCraneArt.WIDTH
            val offY = size.height - NajeonCraneArt.HEIGHT * s
            st.tap(o.x / s + NajeonCraneArt.LEFT, (o.y - offY) / s + NajeonCraneArt.TOP, SystemClock.uptimeMillis(), art, still)
        }
    } else Modifier
    Canvas(modifier.then(tapMod)) {
        st.frame.longValue
        drawNajeon(art, st, full)
    }
}

private fun DrawScope.drawNajeon(art: NajeonCraneArt, st: NajeonState, full: Boolean) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF0E0D10), NJ.panel)))
    val s = size.width / NajeonCraneArt.WIDTH
    val offY = size.height - NajeonCraneArt.HEIGHT * s
    val e = st.energy
    withTransform({
        translate(-NajeonCraneArt.LEFT * s, offY - NajeonCraneArt.TOP * s)
        scale(s, s, Offset.Zero)
    }) {
        if (!full) {
            drawCrackle(art.faintMoon, alpha = 0.35f)
            drawPath(art.faintCloud.first.motif, NJ.pearlLine, 0.35f, Stroke(1.5f, cap = StrokeCap.Round))
            drawPath(art.faintCloud.second, NJ.pearlLine, 0.35f, Stroke(1.2f, cap = StrokeCap.Round))
            return@withTransform
        }
        val sw = st.sweep
        val swA = e
        // 달무리와 보름달
        val glow = 0.07f + 0.25f * st.moonFlash
        drawCircle(Brush.radialGradient(0.5f to Color(0xFFEAF2FF).copy(alpha = glow), 1f to Color.Transparent, center = Offset(92f, 126f), radius = 70f), 70f, Offset(92f, 126f))
        art.dots.forEach { (p, r, c) ->
            val k = 0.65f + 0.35f * sin(st.t * 2.4f + p.x)
            drawCircle(c, r, p, 0.85f * (0.5f + 0.5f * k))
        }
        drawCrackle(art.moon, sw, swA)
        // 구름무늬 (누르면 옆으로 흘러갔다 돌아옴, 꼬리가 살랑)
        art.clouds.forEachIndexed { i, (c, tail) ->
            val kick = st.cloudKick[i]
            val dx = (if (kick >= 0f) 34f * sin(PI.toFloat() * kick) else 0f) + 2f * sin(st.t * 0.6f + i) * e
            translate(dx, 0f) {
                drawPath(c.motif, NJ.pearlLine, 0.82f, Stroke(1.7f, cap = StrokeCap.Round))
                val b = art.cloudBoxes[i]
                rotate(4f * sin(st.t * 1.6f + i) * e, Offset(b.right - 22f, b.bottom - 4f)) {
                    drawPath(tail, NJ.pearlLine, 0.65f, Stroke(1.1f, cap = StrokeCap.Round))
                }
            }
        }
        // 학 (먼 학 먼저)
        for (idx in art.cranes.indices.reversed()) {
            val (cr, pos) = art.cranes[idx]
            val boost = st.craneBoost[idx]
            val bp = if (boost >= 0f) sin(PI.toFloat() * boost) else 0f
            val flapSpeed = 2.2f + 7f * bp
            val flapAmp = 9f * e + 14f * bp
            val ph = sin(st.t * flapSpeed + idx * 1.7f)
            val dx = 4f * sin(st.t * 0.4f + idx) * e
            val dy = -18f * bp + 2f * sin(st.t * 0.9f + idx) * e
            withTransform({ translate(pos[0] + dx, pos[1] + dy); scale(pos[2], pos[2], Offset.Zero) }) {
                rotate(-ph * flapAmp * 0.6f, Offset(10f, 2f)) { drawCrackle(cr.wingDown, sw, swA) }
                drawCrackle(cr.body, sw, swA)
                drawPath(cr.legs, NJ.pearlLine, 0.9f, Stroke(1f, cap = StrokeCap.Round))
                drawPath(cr.neck, NJ.pearlLine, 0.95f, Stroke(3.2f, cap = StrokeCap.Round))
                drawPath(cr.beak, NJ.gold)
                drawCrackle(cr.headCr, sw, swA)
                drawPath(cr.crown, NJ.red)
                drawCircle(NJ.lacquer, 0.75f, Offset(-55.5f, -16.4f))
                rotate(ph * flapAmp, Offset(2f, -4f)) {
                    drawCrackle(cr.wingUp, sw, swA)
                    drawPath(cr.tips, NJ.lacquer, 0.65f, Stroke(0.8f))
                }
            }
        }
        // 매화 가지
        drawCrackle(art.branch, sw, swA)
        drawPath(art.twig, NJ.pearlLine, 0.9f, Stroke(2f, cap = StrokeCap.Round))
        art.flowers.forEachIndexed { i, (c, center) ->
            drawCrackle(c, sw, swA)
            drawCircle(NJ.gold, 1.3f * art.flowerSizes[i], center)
        }
        // 자개 반짝임
        val tw = e + st.moonFlash
        if (tw > 0.02f) {
            art.spots.forEachIndexed { i, p ->
                val k = sin(st.t * 3.1f + i * 1.7f)
                if (k > 0.6f) {
                    val a = ((k - 0.6f) / 0.4f) * min(1f, tw)
                    val r = 2.6f * a + 0.6f
                    drawLine(Color.White.copy(alpha = a), Offset(p.x - r, p.y), Offset(p.x + r, p.y), 0.8f)
                    drawLine(Color.White.copy(alpha = a), Offset(p.x, p.y - r), Offset(p.x, p.y + r), 0.8f)
                }
            }
        }
        // 효과: 자개 가루, 달빛 물결, 꽃잎
        st.parts.forEach { q ->
            if (q.age < 0f) return@forEach
            val p = (q.age / q.life).coerceIn(0f, 1f)
            when (q.kind) {
                0 -> withTransform({ translate(q.x, q.y); rotate(q.rot, Offset.Zero) }) {
                    drawRect(q.color, Offset(-q.size / 2, -q.size / 2), Size(q.size, q.size * 0.7f), 1 - p)
                }
                1 -> drawCircle(NJ.pearlLine, q.size + p * 46f, Offset(q.x, q.y), 0.8f * (1 - p), Stroke(1.4f))
                else -> withTransform({ translate(q.x, q.y); rotate(q.rot, Offset.Zero) }) {
                    drawOval(q.color, Offset(-q.size, -q.size * 0.6f), Size(q.size * 2, q.size * 1.2f), min(1f, (1 - p) * 3))
                }
            }
        }
    }
}

/** 호랑이: 외부 이미지 없이 자개 조각과 옻칠 줄무늬로 구성. */
private class TigerArt {
    val moon = crackle(circlePath(290f, 212f, 30f), Rect(258f,180f,322f,244f), NJ.pearl, 301, 5f)
    val body = crackle("M58,360C48,333 66,306 99,300C125,294 145,282 158,260L177,245Q190,235 204,247L218,258L230,261L228,272L211,281Q205,300 193,314L188,354L203,373Q205,381 186,381L172,376L165,335Q144,350 116,346L92,373L105,383Q104,390 83,387L72,380L80,351L67,374L54,382L43,378Z", Rect(40f,230f,232f,392f), NJ.pearl, 302, 5f)
    val tail = pathOf("M65,330C18,334 28,295 53,285S84,258 57,253")
    val stripes = pathOf("M75,312Q88,326 79,347M94,302Q111,320 101,342M115,296Q131,315 122,345M136,287Q152,307 143,335M154,273Q168,292 161,317M174,251Q180,268 199,273M182,286Q192,292 205,286M168,324L188,331M170,343L189,350M81,357L95,363M192,248L195,260")
    val rock = crackle("M12,420L48,392L84,398L117,378L154,398L188,382L231,414L255,452H12Z", Rect(12f,375f,256f,452f), listOf(Color(0xFF668D91),Color(0xFFB9D4D3),Color(0xFF9E9BB9)),303,7f)
    val pine = pathOf("M12,303Q30,249 52,228Q79,198 126,204Q151,208 180,190M48,232Q40,204 59,183M91,207Q107,180 134,177")
    val clouds = pathOf("M245,268Q259,260 271,266Q280,270 286,264Q290,256 281,256Q274,256 277,261M285,270Q310,263 340,270M244,337Q268,326 285,333Q298,337 310,329M310,337L353,334")
}
@Composable
fun NajeonTigerScene(modifier: Modifier = Modifier, full: Boolean = true) {
    val context = LocalContext.current
    val bitmap = remember(context) {
        runCatching {
            context.assets.open("najeon_tiger_art.webp").use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
        }.getOrNull()
    }
    if (full && bitmap != null) {
        val tap = remember { androidx.compose.runtime.mutableStateOf(Offset.Zero) }
        val started = remember { mutableLongStateOf(-1L) }
        val clock = remember { mutableLongStateOf(0L) }
        val owner = LocalLifecycleOwner.current
        val still = LocalInspectionMode.current
        val reduceMotion = remember { animationsOff(context) }
        val wake = remember { mutableLongStateOf(if (reduceMotion) -11_500L else SystemClock.uptimeMillis()) }
        LaunchedEffect(owner, still) {
            if (still) return@LaunchedEffect
            owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                if (!reduceMotion) wake.longValue = SystemClock.uptimeMillis()
                while (true) {
                    withFrameNanos { clock.longValue = SystemClock.uptimeMillis() }
                    delay(if (SystemClock.uptimeMillis() - wake.longValue < 11500L) 32L else 250L)
                }
            }
        }
        Canvas(modifier.pointerInput(Unit) {
            detectTapGestures { p ->
                tap.value = Offset(p.x / size.width, p.y / size.height)
                if (!still) {
                    started.longValue = SystemClock.uptimeMillis()
                    wake.longValue = started.longValue
                }
            }
        }) {
            drawRect(Color.Black)
            translate(0f, size.height * .15f) {
            drawImage(bitmap, dstSize = androidx.compose.ui.unit.IntSize(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1)))
            // Local image warps preserve the original artwork without separate assets.
            val age = clock.longValue - started.longValue
            val active = started.longValue >= 0L && age in 0L..1800L
            val progress = if (active) age / 1800f else 1f
            val envelope = sin(PI.toFloat() * progress)
            val hit = tap.value - Offset(0f, .15f)
            val tiger = active && hit.x < .60f && hit.y in 0.37f..0.75f
            val pine = active && !tiger && hit.x < .64f && hit.y in 0.11f..0.49f
            val moon = active && hit.x in 0.68f..0.85f && hit.y in 0.15f..0.29f
            val cloud = active && !moon && hit.x > .68f && (hit.y in 0.27f..0.33f || hit.y in 0.51f..0.57f)
            fun warp(l: Float, top: Float, right: Float, bottom: Float, dx: Float, dy: Float, angle: Float) {
                val x = l * size.width
                val y = top * size.height
                val w = (right-l) * size.width
                val h = (bottom-top) * size.height
                val mask = Path().apply { addOval(Rect(x,y,x+w,y+h)) }
                clipPath(mask) {
                    withTransform({
                        translate(dx * size.width, dy * size.height)
                        rotate(angle, Offset(x+w/2f,y+h/2f))
                    }) {
                        drawImage(bitmap, dstSize = androidx.compose.ui.unit.IntSize(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1)))
                    }
                }
            }
            val idleAge = (clock.longValue - wake.longValue).coerceAtLeast(0L)
            val energy = if (still) 0f else ((11500L - idleAge) / 1500f).coerceIn(0f,1f)
            val phase = idleAge / 1000f
            // Sparse stars in the lacquer negative space, away from the clock.
            val stars = listOf(
                Offset(.66f,.36f), Offset(.91f,.39f), Offset(.73f,.44f),
                Offset(.88f,.62f), Offset(.66f,.66f), Offset(.91f,.74f),
                Offset(.12f,.035f), Offset(.28f,.085f), Offset(.43f,.015f),
                Offset(.19f,.12f), Offset(.51f,.075f)
            )
            stars.forEachIndexed { index, p ->
                val pulse = ((1f + sin(phase * 2.1f + index * 2.4f)) / 2f)
                val shine = pulse * pulse * pulse * energy
                val c = Offset(p.x * size.width, p.y * size.height)
                val color = NJ.pearl[index % NJ.pearl.size]
                val radius = size.width * (.003f + .006f * shine)
                drawCircle(color.copy(alpha = .20f + .65f * shine), radius * .42f, c)
                if (shine > .15f) {
                    drawLine(color.copy(alpha = shine * .8f), c - Offset(radius,0f), c + Offset(radius,0f), size.width * .002f, StrokeCap.Round)
                    drawLine(color.copy(alpha = shine * .8f), c - Offset(0f,radius), c + Offset(0f,radius), size.width * .002f, StrokeCap.Round)
                }
            }

            if (energy > 0f) {
                if (!tiger) {
                    warp(.14f,.48f,.51f,.67f,0f,.003f*sin(phase*1.7f)*energy,0f)
                    warp(.10f,.40f,.29f,.61f,0f,0f,2.5f*sin(phase*1.2f)*energy)
                }
                if (!pine) warp(.04f,.11f,.64f,.33f,0f,0f,.7f*sin(phase*1.1f)*energy)
                if (!cloud) warp(.68f,.50f,.91f,.57f,.008f*sin(phase*.8f)*energy,0f,0f)
                if (!moon) {
                    val c = Offset(.765f*size.width,.22f*size.height)
                    val radius = size.width*.17f
                    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE8C4).copy(alpha=.07f*(1f+sin(phase*1.3f))*energy),Color.Transparent),center=c,radius=radius),radius,c)
                }
            }
            if (tiger) {
                warp(.40f,.36f,.60f,.48f,0f,-.012f*envelope,-7f*envelope)
                warp(.10f,.40f,.29f,.61f,.012f*sin(progress*PI.toFloat()*4f)*envelope,0f,5f*sin(progress*PI.toFloat()*4f)*envelope)
            }
            if (pine) warp(.04f,.11f,.64f,.33f,.008f*sin(progress*PI.toFloat()*4f)*envelope,0f,2f*sin(progress*PI.toFloat()*4f)*envelope)
            if (cloud) {
                val cy = if (hit.y < .4f) .30f else .54f
                warp(.68f,cy-.035f,.97f,cy+.035f,.035f*envelope,0f,0f)
            }
            if (moon) {
                val center = Offset(.765f*size.width,.22f*size.height)
                val radius = size.width*(.10f+.20f*progress)
                drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE8C4).copy(alpha=.45f*envelope),Color.Transparent),center=center,radius=radius),radius,center)
            }
            val t = (clock.longValue % 60000L) / 1000f
            val spots = listOf(Offset(.24f,.27f), Offset(.42f,.24f), Offset(.765f,.22f), Offset(.32f,.56f), Offset(.15f,.73f), Offset(.49f,.69f))
            spots.forEachIndexed { i, p ->
                val a = ((sin(t * 1.8f + i * 2.1f) - .85f) / .15f).coerceIn(0f, 1f) * .95f * energy
                if (a > 0f) {
                    val c = Offset(p.x * size.width, p.y * size.height)
                    val d = size.width * .019f
                    drawLine(Color.White.copy(alpha = a), c - Offset(d,0f), c + Offset(d,0f), 1f)
                    drawLine(Color.White.copy(alpha = a), c - Offset(0f,d), c + Offset(0f,d), 1f)
                }
            }
            val elapsed = clock.longValue - started.longValue
            if (started.longValue >= 0L && elapsed in 0L..1100L) {
                val p = elapsed / 1100f
                val c = Offset(tap.value.x * size.width, (tap.value.y - .15f) * size.height)
                val radius = size.width * (.035f + .24f * p)
                drawCircle(Brush.radialGradient(listOf(Color(0xFFDDEFFF).copy(alpha = .22f * (1f-p)), Color.Transparent), center = c, radius = radius), radius, c)
                for (i in 0..11) {
                    val angle = i * PI.toFloat() / 6f
                    val pos = c + Offset(cos(angle), sin(angle)) * radius
                    drawCircle(NJ.pearl[i % NJ.pearl.size].copy(alpha = .8f * (1f-p)), size.width * .007f, pos)
                }
            }
            }
        }
        return
    }
    val art = remember { TigerArt() }
    Canvas(modifier) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFF0E0D10), NJ.panel)))
        val s = size.width / 360f
        withTransform({ translate(-12f*s, size.height-452f*s); scale(s,s,Offset.Zero) }) {
            if (!full) {
                drawCrackle(art.moon, alpha = 0.18f)
                return@withTransform
            }
            drawCrackle(art.moon)
            drawPath(art.clouds, NJ.pearlLine, 0.65f, Stroke(1.5f, cap = StrokeCap.Round))
            drawCrackle(art.rock, alpha = 0.8f)
            drawPath(art.pine, NJ.pearlLine, 0.85f, Stroke(4f, cap = StrokeCap.Round))
            listOf(Offset(59f,183f),Offset(134f,177f),Offset(180f,190f),Offset(91f,207f)).forEach { p ->
                for (i in 0..10) {
                    val a = (PI + i * PI / 10).toFloat()
                    drawLine(NJ.pearlLine,p,p+Offset(cos(a)*23f,sin(a)*17f),1.1f,StrokeCap.Round,alpha=0.8f)
                }
            }
            drawPath(art.tail, NJ.pearlLine, 0.9f, Stroke(8f, cap = StrokeCap.Round))
            drawCrackle(art.body)
            clipPath(art.body.motif) { drawPath(art.stripes, NJ.lacquer, style = Stroke(5f, cap = StrokeCap.Round)) }
            drawCircle(NJ.lacquer, 2f, Offset(210f,257f))
            drawCircle(NJ.gold, 0.8f, Offset(210f,257f))
            drawPath(pathOf("M226,269L239,266M225,272L239,273M222,275L235,280"), NJ.pearlLine, 0.8f, Stroke(0.8f))
        }
    }
}

@Composable
fun NajeonSansuScene(modifier: Modifier = Modifier, full: Boolean = true) {
    val context = LocalContext.current
    val bitmap = remember(context) {
        runCatching { context.assets.open("najeon_sansu_art.webp").use { BitmapFactory.decodeStream(it)?.asImageBitmap() } }.getOrNull()
    }
    val still = LocalInspectionMode.current
    val reduceMotion = remember { animationsOff(context) }
    val owner = LocalLifecycleOwner.current
    val wake = remember { mutableLongStateOf(if (reduceMotion) -11_500L else SystemClock.uptimeMillis()) }
    val clock = remember { mutableLongStateOf(0L) }
    val tap = remember { androidx.compose.runtime.mutableStateOf(Offset(-1f,-1f)) }
    val pressed = remember { mutableLongStateOf(-1L) }
    LaunchedEffect(owner, full, still) {
        if (!full || still) return@LaunchedEffect
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            if (!reduceMotion) wake.longValue = SystemClock.uptimeMillis()
            while (true) {
                withFrameNanos { clock.longValue = SystemClock.uptimeMillis() }
                delay(if (clock.longValue - wake.longValue < 11500L) 32L else 250L)
            }
        }
    }
    Canvas(modifier.then(if (full && !still) Modifier.pointerInput(Unit) {
        detectTapGestures { p ->
            tap.value = Offset(p.x / size.width, p.y / size.height)
            pressed.longValue = SystemClock.uptimeMillis()
            wake.longValue = pressed.longValue
        }
    } else Modifier)) {
        drawRect(Color.Black)
        if (!full || bitmap == null) return@Canvas
        translate(0f, size.height * .08f) {
        val age = (clock.longValue - wake.longValue).coerceAtLeast(0L)
        val energy = if (still) 0f else ((11500L-age)/1500f).coerceIn(0f,1f)
        val t = age / 1000f
        val elapsed = clock.longValue - pressed.longValue
        val boost = if (pressed.longValue >= 0L && elapsed in 0L..1800L) sin(PI.toFloat()*elapsed/1800f) else 0f
        fun point(x: Float,y: Float) = Offset(x*size.width,y*size.height)
        val dst = androidx.compose.ui.unit.IntSize(size.width.toInt().coerceAtLeast(1),size.height.toInt().coerceAtLeast(1))
        drawImage(bitmap,dstSize=dst)
        fun glow(x: Float,y: Float,r: Float,a: Float,color: Color) {
            if (a <= 0f) return
            val c = point(x,y)
            val radius = size.width*r
            drawCircle(Brush.radialGradient(listOf(color.copy(alpha=a.coerceIn(0f,1f)),Color.Transparent),center=c,radius=radius),radius,c)
        }
        fun sway(l: Float,top: Float,right: Float,bottom: Float,dx: Float,angle: Float) {
            val mask = Path().apply { addOval(Rect(l*size.width,top*size.height,right*size.width,bottom*size.height)) }
            clipPath(mask) {
                withTransform({ translate(dx*size.width,0f); rotate(angle,point((l+right)/2f,(top+bottom)/2f)) }) {
                    drawImage(bitmap,dstSize=dst)
                }
            }
        }
        if (energy > 0f) {
            val pine = if (tap.value.x < .44f && (tap.value.y - .08f) in 0.32f..0.60f) boost else 0f
            val cloud = if (tap.value.x > .55f && (tap.value.y - .08f) in 0.30f..0.37f) boost else 0f
            sway(.02f,.32f,.44f,.55f,0f,sin(t*1.4f)*(.65f*energy+2f*pine))
            sway(.74f,.335f,.94f,.37f,.008f*sin(t)*energy,0f)
            val water = if (tap.value.x in 0.64f..0.80f && (tap.value.y - .08f) in 0.60f..0.73f) boost else 0f
            for (j in 0..3) {
                val p = (t*.65f+j*.25f)%1f
                val x = .716f+j*.008f
                val y = .623f+p*.08f
                drawLine(Color(0xFFD8F5FF).copy(alpha=(.35f*energy+.35f*water).coerceAtMost(1f)),point(x,y),point(x,y+.018f),size.width*.0025f,StrokeCap.Round)
            }
            val river = if ((tap.value.y - .08f) > .77f) boost else 0f
            for (j in 0..3) {
                val p = (t*.35f+j*.25f)%1f
                val y = .79f+p*.10f
                val x = .55f+.12f*sin(p*PI.toFloat()*2f)
                drawOval(Color(0xFFC9F2E8).copy(alpha=(.24f*energy+.35f*river)*(1f-p)),point(x-.045f,y),Size(size.width*.09f,size.height*.008f),style=Stroke(size.width*.002f))
            }
            val moon = if (tap.value.x > .69f && (tap.value.y - .08f) in 0.23f..0.33f) boost else 0f
            glow(.77f,.28f,.13f,.07f*(1f+sin(t))*energy+.32f*moon,Color(0xFFFFE8C4))
            if (tap.value.x in 0.17f..0.34f && (tap.value.y - .08f) in 0.62f..0.76f) {
                glow(.255f,.70f,.075f,.65f*boost,Color(0xFFFFC56C))
            }
            listOf(Offset(.07f,.105f),Offset(.17f,.087f),Offset(.13f,.15f),Offset(.25f,.18f),Offset(.90f,.21f),Offset(.94f,.24f),Offset(.88f,.42f)).forEachIndexed { j,p ->
                val a = ((1f+sin(t*2f+j*2.4f))/2f)*energy
                glow(p.x,p.y,.018f,.55f*a,NJ.pearl[j % NJ.pearl.size])
            }
            if (boost > 0f) {
                val x = tap.value.x
                val y = tap.value.y - .08f
                val p = (elapsed / 1800f).coerceIn(0f,1f)
                when {
                    x in .64f..80f && y in .60f..74f -> {
                        for (j in 0..11) {
                            val q = (p*2f+j/12f)%1f
                            val c = point(.735f + (j%4-1.5f)*.009f,.62f+q*.09f)
                            drawLine(Color(0xFFE3FAFF).copy(alpha=.85f*boost),c,c+Offset(0f,size.height*.025f),size.width*.004f,StrokeCap.Round)
                            val splash = point(.735f+sin(j*2.4f)*q*.10f,.71f-sin(q*PI.toFloat())*.035f)
                            drawCircle(NJ.pearl[j%NJ.pearl.size].copy(alpha=boost*(1f-q)),size.width*.006f,splash)
                        }
                    }
                    x in .17f..34f && y in .62f..76f -> {
                        for (j in 0..2) glow(.215f+j*.035f,.695f,.035f,.9f*boost,Color(0xFFFFC56C))
                    }
                    y > .77f -> {
                        for (j in 0..3) {
                            val q = (p+j*.22f)%1f
                            val w = size.width*(.04f+.40f*q)
                            val h = w*.22f
                            val c = point(x,y)
                            drawOval(Color(0xFFD6FFF4).copy(alpha=.8f*boost*(1f-q)),c-Offset(w/2f,h/2f),Size(w,h),style=Stroke(size.width*.004f))
                        }
                    }
                    x < .44f && y in .32f..60f -> {
                        for (j in 0..7) {
                            val q = (p+j*.13f)%1f
                            val c = point(x+sin(j*2.4f+q*4f)*.045f,y+q*.14f)
                            drawCircle(NJ.pearl[j%NJ.pearl.size].copy(alpha=boost*(1f-q)),size.width*.006f,c)
                        }
                    }
                    x > .69f && y in .23f..33f -> glow(.77f,.28f,.25f,.55f*boost,Color(0xFFFFE8C4))
                    x > .55f && y in .30f..37f -> {
                        sway(.74f,.335f,.94f,.37f,.035f*boost,0f)
                    }
                    y in .50f..77f -> {
                        for (j in 0..5) {
                            val q = (p+j*.16f)%1f
                            val c = point(x+(q-.5f)*.18f,y-sin(q*PI.toFloat())*.045f)
                            glow(c.x/size.width,c.y/size.height,.025f,.8f*boost,NJ.pearl[j%NJ.pearl.size])
                        }
                    }
                }
            }
            if (pressed.longValue >= 0L && elapsed in 0L..1100L) {
                val p = elapsed / 1100f
                val fade = 1f - p
                val c = point(tap.value.x, tap.value.y - .08f)
                val radius = size.width * (.035f + .24f * p)
                glow(tap.value.x, tap.value.y - .08f, .035f + .24f*p, .42f*fade, Color(0xFFDDEFFF))
                drawCircle(Color(0xFFDDEFFF).copy(alpha=.30f*fade),radius,c,style=Stroke(size.width*.003f))
                for (j in 0..11) {
                    val angle = j * PI.toFloat() / 6f
                    val pos = c + Offset(cos(angle),sin(angle))*radius
                    drawCircle(NJ.pearl[j % NJ.pearl.size].copy(alpha=.9f*fade),size.width*.006f,pos)
                }
            }
        }
        }
    }
}
