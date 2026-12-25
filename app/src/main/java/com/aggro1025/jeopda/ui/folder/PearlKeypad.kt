package com.aggro1025.jeopda.ui.folder

import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.aggro1025.jeopda.ui.LocalAppFont
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aggro1025.jeopda.ui.Scr
import com.aggro1025.jeopda.ui.theme.FolderTheme
import com.aggro1025.jeopda.ui.theme.LocalFolderTheme

private object PearlKp {
    private val starlight: Boolean @Composable get() = LocalFolderTheme.current.starlight
    val plateTop: Color @Composable get() = when (com.aggro1025.jeopda.ui.theme.LocalFolderTheme.current) {
        com.aggro1025.jeopda.ui.theme.FolderTheme.PIXEL_CHICK -> Color(0xFFFFF8E1)
        com.aggro1025.jeopda.ui.theme.FolderTheme.KKODOL -> Color(0xFF333333)
        com.aggro1025.jeopda.ui.theme.FolderTheme.KKOMI, com.aggro1025.jeopda.ui.theme.FolderTheme.KKOMI_DUO -> Color(0xFFFFFAF2)
        FolderTheme.STAR_FRIEND -> Color(0xFF2C365B)
        FolderTheme.STAR_NAP -> Color(0xFF493757)
        FolderTheme.STAR_STORY -> Color(0xFF343F69)
        FolderTheme.STAR_CATCH -> Color(0xFF25454D)
        else -> if (com.aggro1025.jeopda.ui.theme.LocalFolderTheme.current.starlight) Scr.wallTop else Color(0xFFFAFCFF)
    }
    val plateBottom: Color @Composable get() = when (com.aggro1025.jeopda.ui.theme.LocalFolderTheme.current) {
        com.aggro1025.jeopda.ui.theme.FolderTheme.PIXEL_CHICK -> Color(0xFFF5E3AD)
        com.aggro1025.jeopda.ui.theme.FolderTheme.KKODOL -> Color(0xFF242424)
        com.aggro1025.jeopda.ui.theme.FolderTheme.KKOMI, com.aggro1025.jeopda.ui.theme.FolderTheme.KKOMI_DUO -> Color(0xFFF1E9DD)
        FolderTheme.STAR_FRIEND -> Color(0xFF49577D)
        FolderTheme.STAR_NAP -> Color(0xFF665071)
        FolderTheme.STAR_STORY -> Color(0xFF475681)
        FolderTheme.STAR_CATCH -> Color(0xFF365B5F)
        else -> if (com.aggro1025.jeopda.ui.theme.LocalFolderTheme.current.starlight) com.aggro1025.jeopda.ui.theme.LocalFolderTheme.current.starlightColors.ground else Color(0xFFDFE9F5)
    }
    val rim: Color @Composable get() = when (com.aggro1025.jeopda.ui.theme.LocalFolderTheme.current) {
        com.aggro1025.jeopda.ui.theme.FolderTheme.PIXEL_CHICK -> Color(0xFFD9C38D)
        com.aggro1025.jeopda.ui.theme.FolderTheme.KKODOL -> Color(0xFF666666)
        com.aggro1025.jeopda.ui.theme.FolderTheme.KKOMI, com.aggro1025.jeopda.ui.theme.FolderTheme.KKOMI_DUO -> Color(0xFFC9BFB0)
        else -> if (starlight) Color(0xE6F5ECCB) else Color(0xFFB9C5D4)
    }
    val divider: Color @Composable get() = when (com.aggro1025.jeopda.ui.theme.LocalFolderTheme.current) {
        com.aggro1025.jeopda.ui.theme.FolderTheme.PIXEL_CHICK -> Color(0xFFE0CFA3)
        com.aggro1025.jeopda.ui.theme.FolderTheme.KKODOL -> Color(0xFF555555)
        com.aggro1025.jeopda.ui.theme.FolderTheme.KKOMI, com.aggro1025.jeopda.ui.theme.FolderTheme.KKOMI_DUO -> Color(0xFFD6CEC2)
        else -> if (starlight) Color(0x66E1E7FA) else Color(0xFFC7D4E3)
    }
    val glow: Color @Composable get() = when (com.aggro1025.jeopda.ui.theme.LocalFolderTheme.current) {
        com.aggro1025.jeopda.ui.theme.FolderTheme.PIXEL_CHICK -> Color(0xFF59422C)
        com.aggro1025.jeopda.ui.theme.FolderTheme.KKODOL -> Color(0xFFF5EEE3)
        com.aggro1025.jeopda.ui.theme.FolderTheme.KKOMI, com.aggro1025.jeopda.ui.theme.FolderTheme.KKOMI_DUO -> Color(0xFF242120)
        else -> if (starlight) Color(0xFFFFF6DF) else Color(0xFF182C48)
    }
    val sub: Color @Composable get() = when (com.aggro1025.jeopda.ui.theme.LocalFolderTheme.current) {
        com.aggro1025.jeopda.ui.theme.FolderTheme.PIXEL_CHICK -> Color(0xFF796447)
        com.aggro1025.jeopda.ui.theme.FolderTheme.KKODOL -> Color(0xFFDDDDDD)
        com.aggro1025.jeopda.ui.theme.FolderTheme.KKOMI, com.aggro1025.jeopda.ui.theme.FolderTheme.KKOMI_DUO -> Color(0xFF55504A)
        else -> if (starlight) Color(0xFFE5EBFF) else Color(0xFF465E79)
    }
    val soft: Color @Composable get() = when (com.aggro1025.jeopda.ui.theme.LocalFolderTheme.current) {
        com.aggro1025.jeopda.ui.theme.FolderTheme.PIXEL_CHICK -> Color(0xFF92713A)
        com.aggro1025.jeopda.ui.theme.FolderTheme.KKODOL -> Color(0xFFD1C3AF)
        com.aggro1025.jeopda.ui.theme.FolderTheme.KKOMI, com.aggro1025.jeopda.ui.theme.FolderTheme.KKOMI_DUO -> Color(0xFF766A59)
        else -> if (starlight) Color(0xFFFFD783) else Color(0xFF2867A8)
    }
    val call: Color @Composable get() = if (starlight) Color(0xFF93E8C4) else Color(0xFF23835A)
    val end: Color @Composable get() = if (starlight) Color(0xFFFFADB5) else Color(0xFFB74444)
    val pressed: Color @Composable get() = if (starlight) Color(0x558CC0F0) else Color(0x332867A8)
    val chevron: Color @Composable get() = if (starlight) Color(0xFFE9EEFF) else Color(0xFF647890)
    val numberFace: Color @Composable get() = when (LocalFolderTheme.current) {
        FolderTheme.STAR_FRIEND -> Color(0xFF283252)
        FolderTheme.STAR_NAP -> Color(0xFF44334F)
        FolderTheme.STAR_STORY -> Color(0xFF303B63)
        FolderTheme.STAR_CATCH -> Color(0xFF223F46)
        else -> Color.Transparent
    }
    val numberRim: Color @Composable get() = if (starlight) Color(0xDDF5ECCB) else Color.Transparent
}

/** 천지인 배치 (장식용. 실제 한글 입력은 시스템 키보드) */
private val PearlJAMO = mapOf(
    1 to "ㅣ", 2 to "ㆍ", 3 to "ㅡ",
    4 to "ㄱㅋ", 5 to "ㄴㄹ", 6 to "ㄷㅌ",
    7 to "ㅂㅍ", 8 to "ㅅㅎ", 9 to "ㅈㅊ",
    0 to "ㅇㅁ",
)

private val PearlBacklit = Shadow(Color(0x995AB0FF), Offset.Zero, 10f)

/**
 * 화면 아래쪽 폴더폰 버튼부: 검은 통판 위에 소프트키·방향키·통화/종료 + 숫자 12키.
 * 소프트키 이름은 파란 막대 위에, 가운데 기능 이름은 확인 키 안에 화면마다 바뀌어 표시된다.
 */
@Composable
fun PearlKeypad(
    onKey: (FolderKey) -> Unit,
    modifier: Modifier = Modifier,
    soft: SoftLabels = SoftLabels(),
    keysShown: Float = 1f,
) {
    Box(
        modifier
            .fillMaxSize()
            .padding(start = 10.dp, end = 10.dp, bottom = 6.dp),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.verticalGradient(listOf(PearlKp.plateTop, PearlKp.plateBottom)))
                .border(1.dp, PearlKp.rim, RoundedCornerShape(22.dp)),
        ) {
            PearlNavSection(onKey, soft, Modifier.fillMaxWidth().weight(0.36f))
            SlidingNumberKeys(keysShown) {
                Column(Modifier.fillMaxSize()) {
                    PearlHLine()
                    PearlNumberGrid(onKey, Modifier.fillMaxWidth().weight(1f))
                }
            }
        }
    }
}

// ---------------- 네비게이션부 ----------------

@Composable
private fun PearlNavSection(onKey: (FolderKey) -> Unit, soft: SoftLabels, modifier: Modifier) {
    Row(modifier) {
        Column(Modifier.weight(1f).fillMaxHeight()) {
            PearlKeyArea(FolderKey.SOFT_LEFT, onKey, Modifier.weight(1f)) { pressed -> PearlSoftBar(soft.left, pressed) }
            PearlKeyArea(FolderKey.CALL, onKey, Modifier.weight(1f)) { pressed ->
                Icon(
                    Icons.Filled.Call,
                    contentDescription = "통화",
                    tint = if (pressed) PearlKp.glow else PearlKp.call,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
        Box(Modifier.weight(1.2f).fillMaxHeight(), contentAlignment = Alignment.Center) {
            PearlDPad(onKey, soft.center)
        }
        Column(Modifier.weight(1f).fillMaxHeight()) {
            PearlKeyArea(FolderKey.SOFT_RIGHT, onKey, Modifier.weight(1f)) { pressed -> PearlSoftBar(soft.right, pressed) }
            PearlKeyArea(FolderKey.END, onKey, Modifier.weight(1f)) { pressed ->
                Icon(
                    Icons.Filled.Call,
                    contentDescription = "종료",
                    tint = if (pressed) PearlKp.glow else PearlKp.end,
                    modifier = Modifier.size(28.dp).rotate(135f),
                )
            }
        }
    }
}

/** 소프트키: 지금 화면의 기능 이름 + 빛나는 짧은 파란 막대 */
@Composable
private fun PearlSoftBar(label: String, pressed: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            label,
            style = PearlkeyText(15.sp, if (pressed) PearlKp.glow else PearlKp.sub, FontWeight.Medium),
            maxLines = 1,
        )
        Spacer(Modifier.height(6.dp))
        PearlSoftBarGlow(pressed)
    }
}

@Composable
private fun PearlSoftBarGlow(pressed: Boolean) {
    Box(contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .width(46.dp)
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(PearlKp.soft.copy(alpha = if (pressed) 0.45f else 0.22f)),
        )
        Box(
            Modifier
                .width(34.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (pressed) PearlKp.glow else PearlKp.soft),
        )
    }
}

/** 가운데 확인 키를 감싼 고리 모양 방향키 */
@Composable
private fun PearlDPad(onKey: (FolderKey) -> Unit, centerLabel: String) {
    Box(
        Modifier
            .fillMaxHeight(0.92f)
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(Brush.radialGradient(listOf(PearlKp.plateTop, PearlKp.plateBottom)))
            .border(1.5.dp, PearlKp.rim, CircleShape),
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.weight(1f).fillMaxWidth()) {
                PearlSpacer1()
                PearlKeyArea(FolderKey.UP, onKey, Modifier.weight(1f)) { PearlChevron(0f, it) }
                PearlSpacer1()
            }
            Row(Modifier.weight(1f).fillMaxWidth()) {
                PearlKeyArea(FolderKey.LEFT, onKey, Modifier.weight(1f)) { PearlChevron(270f, it) }
                PearlSpacer1()
                PearlKeyArea(FolderKey.RIGHT, onKey, Modifier.weight(1f)) { PearlChevron(90f, it) }
            }
            Row(Modifier.weight(1f).fillMaxWidth()) {
                PearlSpacer1()
                PearlKeyArea(FolderKey.DOWN, onKey, Modifier.weight(1f)) { PearlChevron(180f, it) }
                PearlSpacer1()
            }
        }
        // 가운데 확인 키 (고리 안쪽 원)
        PearlKeyArea(
            FolderKey.OK,
            onKey,
            Modifier
                .align(Alignment.Center)
                .fillMaxSize(0.42f)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(PearlKp.plateTop, PearlKp.plateBottom)))
                .border(1.dp, PearlKp.rim, CircleShape),
            shape = CircleShape,
        ) { pressed ->
            Text(
                centerLabel.ifEmpty { "확인" },
                style = PearlkeyText(14.sp, if (pressed) PearlKp.glow else PearlKp.glow.copy(alpha = 0.9f), FontWeight.Bold),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun RowScope.PearlSpacer1() = Box(Modifier.weight(1f))

/** 작은 삼각형 화살표. 누르면 파랗게 빛남 */
@Composable
private fun PearlChevron(rotation: Float, pressed: Boolean) {
    val color = if (pressed) PearlKp.soft else PearlKp.chevron
    Canvas(Modifier.size(10.dp).rotate(rotation)) {
        val p = Path().apply {
            moveTo(size.width / 2, 0f)
            lineTo(size.width, size.height * 0.8f)
            lineTo(0f, size.height * 0.8f)
            close()
        }
        drawPath(p, color)
    }
}

// ---------------- 숫자부 ----------------

@Composable
private fun PearlNumberGrid(onKey: (FolderKey) -> Unit, modifier: Modifier) {
    val rows = listOf(
        listOf(FolderKey.D1, FolderKey.D2, FolderKey.D3),
        listOf(FolderKey.D4, FolderKey.D5, FolderKey.D6),
        listOf(FolderKey.D7, FolderKey.D8, FolderKey.D9),
        listOf(FolderKey.STAR, FolderKey.D0, FolderKey.HASH),
    )
    Column(modifier) {
        rows.forEachIndexed { r, row ->
            Row(Modifier.fillMaxWidth().weight(1f)) {
                row.forEachIndexed { c, k ->
                    val lineColor = PearlKp.divider
                    val starlight = LocalFolderTheme.current.starlight
                    val numberFace = PearlKp.numberFace
                    val numberRim = PearlKp.numberRim
                    PearlKeyArea(
                        k,
                        onKey,
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .drawBehind {
                                if (starlight) {
                                    val inset = Offset(size.width * 0.09f, size.height * 0.08f)
                                    val keySize = androidx.compose.ui.geometry.Size(size.width - inset.x * 2, size.height - inset.y * 2)
                                    drawRoundRect(numberFace, inset, keySize, androidx.compose.ui.geometry.CornerRadius(keySize.height / 2))
                                    drawRoundRect(numberRim, inset, keySize, androidx.compose.ui.geometry.CornerRadius(keySize.height / 2), style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
                                    return@drawBehind
                                }
                                val w = 1.dp.toPx()
                                // 칸 사이 가는 선 (오른쪽·아래)
                                if (c < 2) drawRect(lineColor, Offset(size.width - w, size.height * 0.12f), androidx.compose.ui.geometry.Size(w, size.height * 0.76f))
                                if (r < 3) drawRect(lineColor, Offset(size.width * 0.08f, size.height - w), androidx.compose.ui.geometry.Size(size.width * 0.84f, w))
                            },
                    ) { pressed -> PearlNumberLabel(k, pressed) }
                }
            }
        }
    }
}

@Composable
private fun PearlNumberLabel(k: FolderKey, pressed: Boolean) {
    val main = if (pressed) PearlKp.soft else PearlKp.glow.copy(alpha = 0.92f)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            k.char.toString(),
            style = PearlkeyText(if (k.digit != null) 25.sp else 24.sp, main, FontWeight.Medium),
        )
        val sub = k.digit?.let { PearlJAMO[it] }
        if (sub != null) {
            Text(
                sub,
                style = PearlkeyText(12.sp, if (pressed) PearlKp.glow else PearlKp.sub, FontWeight.Normal),
                modifier = Modifier.padding(start = 6.dp),
            )
        }
    }
}

@Composable
private fun PearlkeyText(size: androidx.compose.ui.unit.TextUnit, color: Color, weight: FontWeight) =
    TextStyle(fontFamily = LocalAppFont.current.family, fontSize = size, color = color, fontWeight = weight, shadow = null)

@Composable
private fun PearlHLine() = Box(
    Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp)
        .height(1.dp)
        .background(PearlKp.divider),
)

@Composable
private fun PearlKeyArea(key: FolderKey, onKey: (FolderKey) -> Unit, modifier: Modifier = Modifier, shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(14.dp), content: @Composable BoxScope.(Boolean) -> Unit) {
    KeyArea(key, onKey, modifier, shape, PearlKp.pressed, content)
}
