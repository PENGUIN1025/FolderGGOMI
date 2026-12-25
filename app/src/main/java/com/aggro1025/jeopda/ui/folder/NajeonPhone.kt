package com.aggro1025.jeopda.ui.folder

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.aggro1025.jeopda.ui.LocalAppFont
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aggro1025.jeopda.ui.theme.NJ
import com.aggro1025.jeopda.ui.theme.NajeonScene
import com.aggro1025.jeopda.ui.theme.crackle
import com.aggro1025.jeopda.ui.theme.drawCrackle
import com.aggro1025.jeopda.ui.theme.pathOf
import com.aggro1025.jeopda.ui.theme.ringPath

/*
 * 나전칠기 시리즈의 폴더폰: 검은 옻칠 몸체 + 금선·자개선 테두리의 화면 + 자개 테를 두른 버튼부.
 * 장면(NajeonScene)만 테마마다 바꾸면 된다. 버튼 동작과 배치는 기본 테마와 같다.
 */

@Composable
private fun pearlText(size: TextUnit, weight: FontWeight = FontWeight.Normal, alpha: Float = 1f) =
    TextStyle(fontFamily = LocalAppFont.current.family, fontSize = size, fontWeight = weight, brush = NJ.pearlText, alpha = alpha)

private val BodyBrush = Brush.verticalGradient(listOf(Color(0xFF1C1411), Color(0xFF0C0908), Color(0xFF050404)))
private val Gloss = Brush.linearGradient(
    0f to Color.White.copy(alpha = 0.10f), 0.35f to Color.Transparent, 0.7f to Color.Transparent, 0.85f to Color.White.copy(alpha = 0.05f), 1f to Color.Transparent,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NajeonPhone(
    title: String?,
    soft: SoftLabels,
    onKey: (FolderKey) -> Unit,
    scene: Boolean,
    applyInsets: Boolean,
    keysShown: Float = 1f,
    display: @Composable () -> Unit,
) {
    val imeVisible = WindowInsets.isImeVisible
    Column(
        Modifier
            .fillMaxSize()
            .drawBehind { drawRect(BodyBrush); drawRect(Gloss) }
            .homeSafeDrawingPadding(applyInsets),
    ) {
        Box(
            Modifier
                .weight(if (imeVisible) 1f else 1f - keypadWeightFor(keysShown))
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 2.dp),
        ) {
            Box(Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp))) {
                if (com.aggro1025.jeopda.ui.theme.LocalFolderTheme.current.id == "najeon_sansu") {
                    com.aggro1025.jeopda.ui.theme.NajeonSansuScene(Modifier.fillMaxSize(), full = scene)
                } else {
                    NajeonScene(Modifier.fillMaxSize(), full = scene)
                }
                Column(Modifier.fillMaxSize()) {
                    StatusBar()
                    if (title != null) {
                        Text(title, style = pearlText(17.sp, FontWeight.Bold), modifier = Modifier.padding(start = 14.dp, top = 6.dp, end = 14.dp))
                    }
                    Box(Modifier.weight(1f).fillMaxWidth()) { display() }
                }
            }
            // 바깥 금선 + 안쪽 가는 자개 선
            Canvas(Modifier.fillMaxSize()) {
                val d = density
                drawRoundRect(NJ.goldLine, Offset(0.6f * d, 0.6f * d), androidx.compose.ui.geometry.Size(size.width - 1.2f * d, size.height - 1.2f * d), CornerRadius(14 * d), alpha = 0.8f, style = Stroke(1.2f * d))
                drawRoundRect(NJ.pearlLine, Offset(5 * d, 5 * d), androidx.compose.ui.geometry.Size(size.width - 10 * d, size.height - 10 * d), CornerRadius(11 * d), alpha = 0.9f, style = Stroke(0.8f * d))
            }
        }
        if (!imeVisible) {
            Canvas(Modifier.fillMaxWidth().height(14.dp)) {
                val d = density
                drawRoundRect(NJ.lacquer, Offset(22 * d, 2 * d), androidx.compose.ui.geometry.Size(size.width - 44 * d, 10 * d), CornerRadius(5 * d))
                drawLine(NJ.goldLine, Offset(32 * d, 7 * d), Offset(size.width - 32 * d, 7 * d), 1f * d, alpha = 0.75f)
            }
            NajeonKeypad(onKey, Modifier.weight(keypadWeightFor(keysShown)), soft, keysShown)
        }
    }
}

@Composable
private fun NajeonKeypad(onKey: (FolderKey) -> Unit, modifier: Modifier, soft: SoftLabels, keysShown: Float = 1f) {
    Column(modifier.fillMaxSize().padding(start = 10.dp, end = 10.dp, bottom = 6.dp, top = 10.dp)) {
        Row(Modifier.fillMaxWidth().weight(0.36f)) {
            Column(Modifier.weight(1f).fillMaxHeight()) {
                KeyArea(FolderKey.SOFT_LEFT, onKey, Modifier.weight(1f), pressedColor = Color(0x22FFFFFF)) { p -> PearlSoftBar(soft.left, p) }
                KeyArea(FolderKey.CALL, onKey, Modifier.weight(1f), pressedColor = Color(0x22FFFFFF)) { PearlHandset(true) }
            }
            Box(Modifier.weight(1.2f).fillMaxHeight(), contentAlignment = Alignment.Center) { PearlDPad(onKey, soft.center) }
            Column(Modifier.weight(1f).fillMaxHeight()) {
                KeyArea(FolderKey.SOFT_RIGHT, onKey, Modifier.weight(1f), pressedColor = Color(0x22FFFFFF)) { p -> PearlSoftBar(soft.right, p) }
                KeyArea(FolderKey.END, onKey, Modifier.weight(1f), pressedColor = Color(0x22FFFFFF)) { PearlHandset(false) }
            }
        }
        SlidingNumberKeys(keysShown) { Column(Modifier.fillMaxSize()) {
            Canvas(Modifier.fillMaxWidth().height(8.dp)) {
                drawLine(NJ.goldLine, Offset(10 * density, 4 * density), Offset(size.width - 10 * density, 4 * density), 0.7f * density, alpha = 0.75f)
            }
            val rows = listOf(
                listOf(FolderKey.D1, FolderKey.D2, FolderKey.D3),
                listOf(FolderKey.D4, FolderKey.D5, FolderKey.D6),
                listOf(FolderKey.D7, FolderKey.D8, FolderKey.D9),
                listOf(FolderKey.STAR, FolderKey.D0, FolderKey.HASH),
            )
            Column(Modifier.fillMaxWidth().weight(1f)) {
                rows.forEach { row ->
                    Row(Modifier.fillMaxWidth().weight(1f)) {
                        row.forEach { k ->
                            KeyArea(k, onKey, Modifier.weight(1f).fillMaxHeight(), pressedColor = Color.Transparent) { pressed -> PearlKey(k, pressed) }
                        }
                    }
                }
            }
        } }
    }
}

private val JAMO_NJ = mapOf(1 to "ㅣ", 2 to "ㆍ", 3 to "ㅡ", 4 to "ㄱㅋ", 5 to "ㄴㄹ", 6 to "ㄷㅌ", 7 to "ㅂㅍ", 8 to "ㅅㅎ", 9 to "ㅈㅊ", 0 to "ㅇㅁ")

@Composable
private fun BoxScope.PearlKey(k: FolderKey, pressed: Boolean) {
    Box(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 5.dp, vertical = 4.dp)
            .drawWithCache {
                val d = density
                val rr = RoundRect(0f, 0f, size.width, size.height, CornerRadius(14 * d))
                val shape = Path().apply { addRoundRect(rr) }
                onDrawBehind {
                    drawPath(shape, if (pressed) Color(0xFF2A2226) else NJ.lacquer)
                    drawPath(shape, Gloss)
                    drawPath(shape, NJ.pearlLine, 0.9f, Stroke(0.9f * d))
                    // 윗변의 짧은 자개 빛
                    drawLine(NJ.pearlLine, Offset(12 * d, 4.5f * d), Offset(38 * d, 4.5f * d), 1.4f * d, StrokeCap.Round, alpha = 0.45f)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(k.char.toString(), style = pearlText(23.sp, FontWeight.SemiBold))
            k.digit?.let { JAMO_NJ[it] }?.let { Text(it, style = pearlText(11.sp, alpha = 0.6f), modifier = Modifier.padding(start = 6.dp)) }
        }
    }
}

@Composable
private fun PearlSoftBar(label: String, pressed: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = pearlText(15.sp, FontWeight.Bold), maxLines = 1)
        Spacer(Modifier.height(6.dp))
        Canvas(Modifier.size(48.dp, 6.dp)) {
            drawLine(NJ.pearlLine, Offset(2 * density, 3 * density), Offset(size.width - 2 * density, 3 * density), (if (pressed) 4f else 3f) * density, StrokeCap.Round, alpha = if (label.isEmpty()) 0.3f else 0.95f)
        }
    }
}

@Composable
private fun PearlHandset(call: Boolean) {
    Canvas(Modifier.size(40.dp)) {
        scale(density, density, Offset.Zero) {
            val p = pathOf(if (call) "M10,8Q11,26 30,28M6,11L14,4M27,32L34,24" else "M6,25Q20,14 34,25M3,21L8,29M37,21L32,29")
            drawPath(p, if (call) NJ.callGreen else NJ.endRed, style = Stroke(3.6f, cap = StrokeCap.Round))
        }
    }
}

@Composable
private fun PearlDPad(onKey: (FolderKey) -> Unit, centerLabel: String) {
    Box(
        Modifier
            .fillMaxHeight(0.92f)
            .aspectRatio(1f)
            .drawWithCache {
                val d = density
                val s = size.width / d
                val cx = s / 2; val r = s / 2 - 1f
                val ring = crackle(ringPath(cx, cx, r, r - 3.5f), Rect(0f, 0f, s, s), NJ.pearl, 5, lightScale = s * 2.3f)
                val ok = r * 0.42f
                val okRing = crackle(ringPath(cx, cx, ok, ok - 3.5f), Rect(cx - ok, cx - ok, cx + ok, cx + ok), NJ.pearl, 6, lightScale = s * 2.3f)
                val a = r * 0.8f
                val chev = pathOf(
                    "M${cx - 5},${cx - a + 5}L$cx,${cx - a}L${cx + 5},${cx - a + 5}" +
                        "M${cx - 5},${cx + a - 5}L$cx,${cx + a}L${cx + 5},${cx + a - 5}" +
                        "M${cx - a + 5},${cx - 5}L${cx - a},${cx}L${cx - a + 5},${cx + 5}" +
                        "M${cx + a - 5},${cx - 5}L${cx + a},${cx}L${cx + a - 5},${cx + 5}",
                )
                onDrawBehind {
                    scale(d, d, Offset.Zero) {
                        drawCircle(NJ.lacquer, r, Offset(cx, cx))
                        drawCircle(Gloss, r, Offset(cx, cx))
                        drawCrackle(ring)
                        drawCircle(NJ.goldLine, r - 6f, Offset(cx, cx), 0.7f, Stroke(0.6f))
                        drawPath(chev, NJ.pearlLine, style = Stroke(1.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        drawCircle(NJ.lacquer, ok, Offset(cx, cx))
                        drawCrackle(okRing)
                    }
                }
            },
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.weight(1f).fillMaxWidth()) { Gap2(); KeyArea(FolderKey.UP, onKey, Modifier.weight(1f), pressedColor = Color(0x22FFFFFF)) {}; Gap2() }
            Row(Modifier.weight(1f).fillMaxWidth()) {
                KeyArea(FolderKey.LEFT, onKey, Modifier.weight(1f), pressedColor = Color(0x22FFFFFF)) {}
                Gap2()
                KeyArea(FolderKey.RIGHT, onKey, Modifier.weight(1f), pressedColor = Color(0x22FFFFFF)) {}
            }
            Row(Modifier.weight(1f).fillMaxWidth()) { Gap2(); KeyArea(FolderKey.DOWN, onKey, Modifier.weight(1f), pressedColor = Color(0x22FFFFFF)) {}; Gap2() }
        }
        KeyArea(
            FolderKey.OK, onKey,
            Modifier.align(Alignment.Center).fillMaxSize(0.42f).clip(CircleShape),
            shape = CircleShape,
            pressedColor = Color(0x22FFFFFF),
        ) { Text(centerLabel.ifEmpty { "확인" }, style = pearlText(14.sp, FontWeight.Bold), maxLines = 1) }
    }
}

@Composable
private fun RowScope.Gap2() = Box(Modifier.weight(1f))

/** 그림 경로를 4.2 길이의 짧은 직선 조각들로 나눈다 (조각 사이에 아주 좁은 틈) */
private fun cutSegments(d: String): List<Pair<Offset, Offset>> {
    val out = ArrayList<Pair<Offset, Offset>>()
    d.split("M").filter { it.isNotBlank() }.forEach { sub ->
        val pts = com.aggro1025.jeopda.ui.theme.sample("M$sub", 4.2f)
        for (i in 0 until pts.n - 1) {
            val ax = pts.x[i]; val ay = pts.y[i]; val bx = pts.x[i + 1]; val by = pts.y[i + 1]
            val l = kotlin.math.hypot(bx - ax, by - ay)
            if (l < 0.5f) continue
            val g = minOf(0.35f, l * 0.12f) / l
            out += Offset(ax + (bx - ax) * g, ay + (by - ay) * g) to Offset(bx - (bx - ax) * g, by - (by - ay) * g)
        }
    }
    return out
}

/** 메뉴 아이콘 1~5번 그림 (자개 원판 안쪽, 원점 기준) */
private val NJ_GLYPHS = mapOf(
    1 to "M-7,-8Q-6,6 8,8M-10,-6L-5,-11M5,11L10,6",
    2 to "M-10,-7Q-10,-10 -7,-10H7Q10,-10 10,-7V3Q10,6 7,6H-2L-8,11L-6,6H-7Q-10,6 -10,3Z",
    3 to "M-5,-6A5,5 0 1 1 5,-6A5,5 0 1 1 -5,-6ZM-10,10Q-10,1 0,1Q10,1 10,10",
    4 to "M-9,1A9,9 0 1 1 9,1A9,9 0 1 1 -9,1ZM0,1V-5M0,1L4,4",
    5 to "M-11,-4Q-11,-6 -9,-6H-5L-3,-9H3L5,-6H9Q11,-6 11,-4V8Q11,10 9,10H-9Q-11,10 -11,8ZM-5,2A5,5 0 1 1 5,2A5,5 0 1 1 -5,2Z",
)

/**
 * 나전칠기 메뉴 아이콘: 옻칠 원판 + 가는 자개 조각 테.
 * 1~5번은 자개 선으로 그린 그림, 6~9번은 그 앱의 진짜 아이콘(다른 회사 아이콘을 자개로 바꿔 그리지 않음).
 */
@Composable
internal fun NajeonMenuIcon(slot: Int, icon: ImageBitmap?, empty: Boolean, size: Dp, label: String) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        val ring = remember(slot) { crackle(ringPath(28f, 28f, 26f, 23f), Rect(0f, 0f, 56f, 56f), NJ.pearl, 30 + slot) }
        val glyph = remember(slot) { NJ_GLYPHS[slot]?.let { pathOf(it) } }
        // 그림 선은 짧은 직선 자개 조각을 이어 붙여 그린다 (끊음질)
        val segs = remember(slot) { NJ_GLYPHS[slot]?.let { cutSegments(it) } }
        Canvas(Modifier.size(size)) {
            val k = this.size.width / 56f
            scale(k, k, Offset.Zero) {
                if (empty) {
                    drawCircle(NJ.pearlLine, 24f, Offset(28f, 28f), 0.7f, Stroke(1f))
                    drawLine(NJ.pearlLine, Offset(22f, 28f), Offset(34f, 28f), 1.4f, alpha = 0.6f)
                    drawLine(NJ.pearlLine, Offset(28f, 22f), Offset(28f, 34f), 1.4f, alpha = 0.6f)
                    return@scale
                }
                drawCircle(NJ.lacquer, 25f, Offset(28f, 28f))
                drawCrackle(ring)
                segs?.let { list -> translate(28f, 28f) { list.forEach { (a, b) -> drawLine(NJ.pearlLine, a, b, 2f) } } }
            }
        }
        if (glyph == null && !empty) {
            if (icon != null) Image(icon, contentDescription = null, modifier = Modifier.size(size * 0.56f))
            else Text(label.take(1), style = pearlText((size.value * 0.36f).sp, FontWeight.Bold))
        }
    }
}
