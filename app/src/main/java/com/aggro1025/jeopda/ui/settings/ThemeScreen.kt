package com.aggro1025.jeopda.ui.settings

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.aggro1025.jeopda.ui.ScrPalette
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import com.aggro1025.jeopda.ui.folder.ThemePreview
import com.aggro1025.jeopda.ui.theme.FolderTheme

/** 테마 하나의 상태 */
data class ThemeItem(val theme: FolderTheme, val owned: Boolean, val applied: Boolean, val price: String?)

private val ShopLight = ScrPalette(Color(0xFFF5F3EE),Color(0xFFF5F3EE),Color(0xFF292D29),Color(0xFF626B60),Color(0xFF737C70),Color(0xFF496344),Color(0xFF3C5538),Color(0xFF96541E),Color.White,Color.Transparent)
private val ShopDark = ScrPalette(Color(0xFF151719),Color(0xFF151719),Color(0xFFF1F3EF),Color(0xFFADB6AF),Color(0xFF929D94),Color(0xFFA9C7A2),Color(0xFF91B48A),Color(0xFFFFC98A),Color(0xFF242927),Color.Transparent)
private val LocalShop = staticCompositionLocalOf { ShopLight }
private val ScrFixed: ScrPalette @Composable get() = LocalShop.current
private val ShopSoft: Color @Composable get() = if(ScrFixed == ShopLight) Color(0xFFE5E9E0) else Color(0xFF343C37)
private val ShopAction: Color @Composable get() = if(ScrFixed == ShopLight) Color.White else Color(0xFF18271A)
@Composable
private fun t(size: TextUnit, color: Color = ScrFixed.text, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontSize = size, color = color, fontWeight = weight)

/**
 * 설정 > 폴더폰 테마. 위에서 테마를 고르면 가운데에 실제 홈 화면이 움직이는 그대로 보이고,
 * 아래 버튼으로 적용하거나 산다. 스크롤 없이 한 화면에 들어가게 미리보기 크기를 남은 높이에 맞춘다.
 */
@Composable
fun ThemeScreen(
    items: List<ThemeItem>,
    busy: Boolean,
    onBack: () -> Unit,
    onApply: (FolderTheme) -> Unit,
    onBuy: (FolderTheme) -> Unit,
    onRestore: () -> Unit,
) {
    val context = LocalContext.current
    val mode = context.getSharedPreferences("jeopda_appearance", android.content.Context.MODE_PRIVATE).getString("mode","system")
    val dark = when(mode) { "light" -> false; "dark" -> true; else -> isSystemInDarkTheme() }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var filter by rememberSaveable { mutableIntStateOf(0) }
    var fullPreview by rememberSaveable { mutableStateOf(false) }
    val sel = items.firstOrNull { it.theme.id == selectedId }
    androidx.activity.compose.BackHandler(enabled = sel != null) { if (fullPreview) fullPreview = false else selectedId = null }
    CompositionLocalProvider(LocalShop provides if(dark) ShopDark else ShopLight) {
    if (fullPreview && sel != null) {
        Column(Modifier.fillMaxSize().background(ScrFixed.wallTop).safeDrawingPadding()) {
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("‹ 체험 종료", style = t(16.sp, ScrFixed.accent), modifier = Modifier.clickable { fullPreview = false }.padding(8.dp))
                Text(sel.theme.label + " · 무료 체험", style = t(14.sp, weight = FontWeight.Bold), modifier = Modifier.weight(1f))
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                LiveThemeExperience(sel.theme)
            }
        }
    } else Box(Modifier.fillMaxSize().background(ScrFixed.wallTop)) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("‹", style = t(26.sp, ScrFixed.accent), modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(ShopSoft).clickable { if(sel != null) selectedId = null else onBack() }.padding(horizontal = 14.dp, vertical = 4.dp))
                Text(sel?.theme?.label ?: "테마 꾸미기", style = t(21.sp, weight = FontWeight.Bold), modifier = Modifier.weight(1f))
                if(sel == null) Text("구매 복원", style = t(12.sp, ScrFixed.accent), modifier = Modifier.clickable(enabled = !busy, onClick = onRestore).padding(8.dp))
            }
            if(sel == null) {
                Text("일상을 접는 나만의 방식.", style = t(14.sp, ScrFixed.dim))
                    items.firstOrNull { it.applied }?.let { current ->
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(ShopSoft).clickable { selectedId = current.theme.id }.padding(18.dp)) {
                            Text("현재 적용 중인 테마", style = t(12.sp, ScrFixed.accent))
                            Text(current.theme.label, style = t(22.sp, weight = FontWeight.Bold))
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("전체","무료","프리미엄","보유").forEachIndexed { index, label ->
                            Box(Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).background(if(filter == index) ScrFixed.accent else ShopSoft).clickable { filter = index }.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                Text(label, style = t(12.sp, if(filter == index) ShopAction else ScrFixed.text))
                            }
                        }
                    }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    val groups = listOf("기본 컬렉션" to items.filter { !it.theme.paid }, "나전칠기 컬렉션" to items.filter { it.theme.najeon }, "꼬미와 꼬돌" to items.filter { it.theme.character }, "구름 컬렉션" to items.filter { it.theme.cloud })
                    groups.forEach { (title, group) ->
                        val visible = group.filter { when(filter) { 1 -> !it.theme.paid; 2 -> it.theme.paid; 3 -> it.owned; else -> true } }
                        if(visible.isNotEmpty()) {
                            Text(title, style = t(16.sp, ScrFixed.accent, FontWeight.Bold))
                            visible.chunked(2).forEach { pair ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    pair.forEach { item -> ShopTile(item, Modifier.weight(1f)) { selectedId = item.theme.id } }
                                    if(pair.size == 1) Box(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            } else {
                Text("구매 전에도 무료로 터치와 움직임을 체험할 수 있어요.", style = t(13.sp, ScrFixed.dim))
            // 움직이는 미리보기 (남은 높이에 맞춤)
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                val w = min(maxWidth, maxHeight * (384f / 832f))
                ThemePreview(sel.theme, w)
            }
            Text("전체 화면 무료 체험", style = t(15.sp, ScrFixed.accent, FontWeight.Bold),
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    .background(ShopSoft).clickable { fullPreview = true }.padding(12.dp))
            Text(sel.theme.note, style = t(13.sp, ScrFixed.dim), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            val label = when {
                busy -> "결제 창을 여는 중…"
                sel.applied -> "적용 중이에요"
                sel.owned -> "이 테마 적용하기"
                else -> "${sel.price ?: sel.theme.fallbackPrice}에 구매하기"
            }
            val enabled = !busy && !sel.applied
            val base = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            Box(
                (if (enabled) base.clickable { if (sel.owned) onApply(sel.theme) else onBuy(sel.theme) } else base)
                    .background(
                        if (enabled) Brush.verticalGradient(listOf(ScrFixed.accent, ScrFixed.accentDeep))
                        else Brush.verticalGradient(listOf(ShopSoft, ShopSoft)),
                    )
                    .padding(vertical = 13.dp),
                contentAlignment = Alignment.Center,
            ) { Text(label, style = t(16.sp, if (enabled) ShopAction else ScrFixed.dim, FontWeight.Bold)) }
            if (sel.theme.paid) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "한 번 사면 계속 써요 · 같은 구글 계정이면 다시 설치해도 그대로예요",
                        style = t(11.sp, ScrFixed.dim),
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        "구매 복원",
                        style = t(12.sp, ScrFixed.accent, FontWeight.Bold),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, ScrFixed.accent.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .clickable(onClick = onRestore)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
        }
    }
    }
    }
}

@Composable
private fun ShopTile(item: ThemeItem, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(modifier.clip(shape).background(ScrFixed.panel).border(1.dp, if(item.applied) ScrFixed.accent else ShopSoft, shape).clickable(onClick = onClick)) {
        BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(0.65f).background(ShopSoft).padding(6.dp), contentAlignment = Alignment.Center) {
            ThemePreview(item.theme, min(maxWidth, maxHeight * (384f / 832f)))
        }
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(item.theme.label, style = t(14.sp, weight = FontWeight.Bold))
            Text(when { item.applied -> "✓ 적용 중"; !item.theme.paid -> "무료"; item.owned -> "보유 중"; else -> item.price ?: item.theme.fallbackPrice.orEmpty() }, style = t(12.sp, ScrFixed.accent))
        }
    }
}

/** 실제 홈 장면을 사용하되 전화, 해제, 설정 및 구매 동작은 실행하지 않는다. */
@Composable
private fun LiveThemeExperience(theme: FolderTheme) {
    com.aggro1025.jeopda.ui.theme.ProvideFolderTheme(theme) {
        com.aggro1025.jeopda.ui.folder.FolderPhone(
            title = null,
            soft = com.aggro1025.jeopda.ui.folder.SoftLabels("해제", "메뉴", "설정"),
            onKey = {},
            scene = true,
            applyInsets = false,
        ) {
            com.aggro1025.jeopda.ui.folder.HomeDisplay(3, true, onFixNotif = {})
        }
    }
}
