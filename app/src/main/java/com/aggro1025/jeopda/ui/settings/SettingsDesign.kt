package com.aggro1025.jeopda.ui.settings

import androidx.core.content.edit

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.aggro1025.jeopda.ui.LocalAppFont
import com.aggro1025.jeopda.ui.AppFont
import com.aggro1025.jeopda.ui.AppTextSize
import com.aggro1025.jeopda.ui.LocalAppTextSize
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aggro1025.jeopda.data.AppPrefs
import com.aggro1025.jeopda.ui.folder.Screen
import com.aggro1025.jeopda.R
import com.aggro1025.jeopda.ui.Lcd
import com.aggro1025.jeopda.ui.ScrPalette
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext

private val LightSettings = ScrPalette(Color(0xFFF5F3EE),Color(0xFFF5F3EE),Color(0xFF292D29),Color(0xFF626B60),Color(0xFF737C70),Color(0xFF496344),Color(0xFF3C5538),Color(0xFF96541E),Color.White,Color.Transparent)
private val DarkSettings = ScrPalette(Color(0xFF151719),Color(0xFF151719),Color(0xFFF1F3EF),Color(0xFFADB6AF),Color(0xFF929D94),Color(0xFFA9C7A2),Color(0xFF91B48A),Color(0xFFFFC98A),Color(0xFF242927),Color.Transparent)
private val LocalSettingsPalette = staticCompositionLocalOf { DarkSettings }
private val ScrFixed: ScrPalette @Composable get() = LocalSettingsPalette.current
private val ActionText: Color @Composable get() = if(ScrFixed == LightSettings) Color.White else Color(0xFF18271A)
private val SoftFill: Color @Composable get() = if(ScrFixed == LightSettings) Color(0xFFE5E9E0) else Color(0xFF343C37)


/** 설정 화면 (폴더폰 화면과 같은 남색 스타일) */

enum class StepId { HOME, NOTIF_ACCESS, USAGE_ACCESS, OVERLAY, POST_NOTIF, EXACT_ALARM, CONTACTS, CALL }

data class SetupStep(val id: StepId, val title: String, val desc: String, val done: Boolean, val required: Boolean)
data class SlotItem(val slot: Int, val label: String, val icon: ImageBitmap? = null, val empty: Boolean = false)
data class NotifApp(val pkg: String, val label: String)

data class SettingsUi(
    val version: String,
    val modeText: String,
    val setupDone: Boolean,
    /** 스마트폰 모드면 "오후 3:20에 끝나요" 같은 문구, 아니면 null */
    val smartEndText: String?,
    /** 최초 설정 뒤 접다가 기본 홈 앱이 아니게 된 경우 */
    val homeLost: Boolean,
    val steps: List<SetupStep>,
    val slots: List<SlotItem>,
    val allowedNotifApps: List<NotifApp>,
    val editable: Boolean,
    val smartHomeLabel: String,
    /** 지금 적용된 폴더폰 테마 이름 */
    val themeLabel: String = "기본",
)

interface SettingsCallbacks {
    fun onStep(id: StepId)
    fun onStart()
    fun onReturnToFolder()
    fun onSlot(slot: Int)
    fun onMoveSlot(from: Int, to: Int) = Unit
    fun onClearSlot(slot: Int)
    fun onAddNotifApp()
    fun onRemoveNotifApp(pkg: String)
    fun onSmartHome()
    fun onAdPrivacy() = Unit
    fun onPrivacy()
    fun onLicenses()
    fun onHistory()
    fun onTheme() = Unit
    fun onBedtime() = Unit
}

object NoCallbacks : SettingsCallbacks {
    override fun onStep(id: StepId) = Unit
    override fun onStart() = Unit
    override fun onReturnToFolder() = Unit
    override fun onSlot(slot: Int) = Unit
    override fun onClearSlot(slot: Int) = Unit
    override fun onAddNotifApp() = Unit
    override fun onRemoveNotifApp(pkg: String) = Unit
    override fun onSmartHome() = Unit
    override fun onPrivacy() = Unit
    override fun onLicenses() = Unit
    override fun onHistory() = Unit
}

@Composable
private fun t(size: TextUnit, color: Color = ScrFixed.text, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = LocalAppFont.current.family, fontSize = size, color = color, fontWeight = weight)

private val Card: Color @Composable get() = ScrFixed.panel
private val CardLine: Color @Composable get() = if(ScrFixed == LightSettings) Color(0xFFE2E5DE) else Color(0xFF39413C)

/**
 * 설정 화면. 두 페이지로 나눈다.
 * - 0: 권한 (정보 안내 + 권한 체크리스트)
 * - 1: 앱 설정 (메뉴, 알림 받을 앱, 기타)
 * 처음 설정 때는 1/2 → 2/2 단계로 넘어가고, 그 뒤에는 위쪽 탭으로 오간다.
 */
@Composable
fun SettingsDesign(
    ui: SettingsUi,
    cb: SettingsCallbacks = NoCallbacks,
    page: Int = 0,
    onPage: (Int) -> Unit = {},
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(AppFont.PREFERENCES, android.content.Context.MODE_PRIVATE) }
    var appearance by remember(prefs) { mutableStateOf(prefs.getString("mode","system") ?: "system") }
    val setAppearance: (String) -> Unit = { mode ->
        appearance = mode
        prefs.edit { putString("mode", mode) }
    }
    val dark = when(appearance) { "light" -> false; "dark" -> true; else -> isSystemInDarkTheme() }
    CompositionLocalProvider(LocalSettingsPalette provides if(dark) DarkSettings else LightSettings) {
    var detail by remember(ui.setupDone) { mutableStateOf<String?>(null) }
    androidx.activity.compose.BackHandler(enabled = ui.setupDone && detail != null) { detail = null }
    val requiredDone = ui.steps.filter { it.required }.all { it.done }
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(ScrFixed.wallTop, ScrFixed.wallBottom))),
    ) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            // 머리말 (고정)
            Column(
                Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(androidx.compose.ui.graphics.Color.White),
                        contentAlignment = Alignment.Center,
                    ) {
                        androidx.compose.ui.viewinterop.AndroidView(
                            factory = { context ->
                                android.widget.ImageView(context).apply {
                                    setImageDrawable(context.packageManager.getApplicationIcon(context.applicationInfo))
                                    scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
                                }
                            },
                            modifier = Modifier.size(38.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("접다.", style = t(26.sp, weight = FontWeight.Bold))
                        Text("버전 ${ui.version} · ${ui.modeText}", style = t(12.sp, ScrFixed.dim))
                    }
                }
                if (ui.homeLost) {
                    Banner(
                        "접다가 기본 홈 앱이 아니에요",
                        "지금은 폴더폰 화면이 뜨지 않아요. 눌러서 다시 홈 앱으로 지정하세요",
                    ) { cb.onStep(StepId.HOME) }
                }
                if (ui.smartEndText != null) {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Card).padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("스마트폰 모드", style = t(15.sp, weight = FontWeight.Bold))
                            Text(ui.smartEndText, style = t(13.sp, ScrFixed.dim))
                        }
                        Text(
                            "폴더폰으로",
                            style = t(14.sp, ActionText, FontWeight.Bold),
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(Brush.verticalGradient(listOf(ScrFixed.accent, ScrFixed.accentDeep)))
                                .clickable(onClick = cb::onReturnToFolder)
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                }
                if (!ui.setupDone) StepHeader(page)
                else if (detail != null) {
                    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("‹  설정", style = t(16.sp, ScrFixed.accent, FontWeight.Bold), modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(SoftFill).clickable { detail = null }.padding(12.dp))
                        Spacer(Modifier.width(16.dp))
                        Text(if(detail == "기타") "스마트폰 모드 설정" else detail.orEmpty(), style = t(20.sp, weight = FontWeight.Bold))
                    }
                }

            }

            // 페이지 내용 (이 부분만 스크롤)
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!ui.setupDone && page == 0) AppearancePicker(appearance, setAppearance)
                if (ui.setupDone && detail == null) {
                    Text("잠시 접고, 일상에 집중하세요.", style = t(14.sp, ScrFixed.dim))
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(SoftFill).padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("현재 사용 모드", style = t(12.sp, ScrFixed.accent, FontWeight.Medium))
                        Text(ui.modeText, style = t(23.sp, weight = FontWeight.Bold))
                        Text("현재 테마 · ${ui.themeLabel}", style = t(13.sp, ScrFixed.dim))
                    }
                    Section("나만의 접다")
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Card)) {
                        HomeMenu("◇", "테마 꾸미기", ui.themeLabel, cb::onTheme)
                        Divider()
                        HomeMenu("▦", "폴더폰 메뉴", "앱 배치") { detail = "폴더폰 메뉴" }
                        Divider()
                        HomeMenu("◉", "알림 관리", "${ui.allowedNotifApps.size}/3") { detail = "알림 관리" }
                    }
                    Section("사용 환경")
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Card)) {
                        HomeMenu("✓", "권한 관리", "${ui.steps.count { it.done }}/${ui.steps.size}") { detail = "권한 관리" }
                        Divider()
                        HomeMenu("◐", "화면 스타일", when(appearance) { "light" -> "라이트"; "dark" -> "다크"; else -> "시스템" }) { detail = "화면 스타일" }
                        Divider()
                        HomeMenu("♪", "소리 및 진동", "") { detail = "소리 및 진동" }
                        Divider()
                        HomeMenu("◷", "해제 기록", "", cb::onHistory)
                        HomeMenu("☾", "취침 모드", "", cb::onBedtime)
                        Divider()
                        HomeMenu("⌂", "스마트폰 모드 설정", "") { detail = "기타" }
                    }
                    Section("앱 정보")
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Card)) {
                        HomeMenu("·", "개인정보처리방침", "", cb::onPrivacy)
                        Divider()
                        HomeMenu("·", "광고 개인정보 설정", "", cb::onAdPrivacy)
                        Divider()
                        HomeMenu("·", "오픈소스 라이선스", "", cb::onLicenses)
                    }
                    Text("JEOPDA · ${ui.version}", style = t(12.sp, ScrFixed.dim), modifier = Modifier.align(Alignment.CenterHorizontally).padding(12.dp))
                } else if ((ui.setupDone && detail == "권한 관리") || (!ui.setupDone && page == 0)) PermissionPage(ui, cb) else {
                    if (ui.setupDone && detail != null) {
                        val description = when(detail) {
                            "폴더폰 메뉴" -> "자주 쓰는 앱을 폴더폰 메뉴에 배치하세요."
                            "알림 관리" -> "필요한 알림만 받아보세요."
                            "소리 및 진동" -> "폴더폰 버튼의 효과음과 진동을 조절하세요."
                            "화면 스타일" -> "화면 색상, 글꼴, 글자 크기를 조절하세요."
                            else -> "스마트폰 모드의 홈 화면을 설정하세요."
                        }
                        Text(description, style = t(14.sp, ScrFixed.dim), modifier = Modifier.padding(vertical = 8.dp))
                    }
                    if (ui.setupDone && detail == "화면 스타일") {
                        AppearancePicker(appearance, setAppearance)
                        TextSizePicker(LocalAppTextSize.current) { size ->
                            prefs.edit { putString(AppTextSize.KEY, size.id) }
                        }
                        FontPicker(LocalAppFont.current) { font ->
                            prefs.edit { putString(AppFont.KEY, font.id) }
                        }
                    }
                    if (ui.setupDone && detail == "소리 및 진동") FeedbackSettings()
                    if (!ui.setupDone || detail !in listOf("화면 스타일", "소리 및 진동")) AppSettingsPage(ui, cb, if(ui.setupDone) detail else null)
                }
            }

            // 처음 설정 때의 다음·이전 버튼 (고정)
            if (!ui.setupDone) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    if (page == 0) {
                        PrimaryButton(
                            if (requiredDone) "다음: 앱 설정" else "필수 권한을 먼저 켜 주세요",
                            enabled = requiredDone,
                        ) { onPage(1) }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(Modifier.weight(0.4f)) { SecondaryButton("이전") { onPage(0) } }
                            Box(Modifier.weight(0.6f)) { PrimaryButton("폴더폰 모드 시작", enabled = requiredDone, onClick = cb::onStart) }
                        }
                    }
                }
            }
        }
    }
}
}

/** 처음 설정: 1/2 권한 → 2/2 앱 설정 */
@Composable
private fun StepHeader(page: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        listOf("권한 설정", "앱 설정").forEachIndexed { i, label ->
            val on = i == page
            Box(
                Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (on) ScrFixed.accent else SoftFill),
                contentAlignment = Alignment.Center,
            ) { Text("${i + 1}", style = t(13.sp, weight = FontWeight.Bold)) }
            Spacer(Modifier.width(6.dp))
            Text(label, style = t(14.sp, if (on) ScrFixed.text else ScrFixed.dim, if (on) FontWeight.Bold else FontWeight.Normal))
            if (i == 0) {
                Box(Modifier.padding(horizontal = 10.dp).width(24.dp).height(1.dp).background(SoftFill))
            }
        }
    }
}

/** 설정이 끝난 뒤: 권한 / 앱 설정 탭 */
@Composable
private fun Tabs(page: Int, onPage: (Int) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SoftFill)
            .padding(4.dp),
    ) {
        listOf("권한", "앱 설정").forEachIndexed { i, label ->
            val on = i == page
            val base = Modifier.weight(1f).clip(RoundedCornerShape(9.dp))
            Box(
                (if (on) base.background(Brush.verticalGradient(listOf(ScrFixed.accent, ScrFixed.accentDeep))) else base)
                    .clickable { onPage(i) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) { Text(label, style = t(15.sp, if (on) ActionText else ScrFixed.dim, FontWeight.Bold)) }
        }
    }
}

@Composable
private fun AppearancePicker(appearance: String, onSelect: (String) -> Unit) {
    Section("화면 스타일")
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Card).padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        listOf("system" to "시스템", "light" to "라이트", "dark" to "다크").forEach { (id, label) ->
            val selected = appearance == id
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                    .background(if (selected) ScrFixed.accent else Color.Transparent)
                    .clickable { onSelect(id) }.padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, style = t(14.sp, if (selected) ActionText else ScrFixed.text, FontWeight.Medium))
            }
        }
    }
}

@Composable
private fun TextSizePicker(selected: AppTextSize, onSelect: (AppTextSize) -> Unit) {
    Section("글자 크기")
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Card).padding(6.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        AppTextSize.entries.forEach { size ->
            val active = size == selected
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                    .background(if (active) ScrFixed.accent else Color.Transparent)
                    .selectable(active, role = Role.RadioButton) { onSelect(size) }
                    .padding(horizontal = 2.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    size.title,
                    style = t(13.sp, if (active) ActionText else ScrFixed.text, FontWeight.Medium),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
    }
    Text(
        "글자 크기 미리보기 · 오후 7:24",
        style = t(15.sp, ScrFixed.dim),
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
    )
}

@Composable
private fun FontPicker(selected: AppFont, onSelect: (AppFont) -> Unit) {
    Section("글꼴")
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Card).selectableGroup()) {
        AppFont.entries.forEach { font ->
            Row(
                Modifier.fillMaxWidth().selectable(font == selected, role = Role.RadioButton) { onSelect(font) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(font.title, style = t(15.sp, weight = FontWeight.Bold))
                    Text(
                        "별빛 여행 · 오후 7:24",
                        style = t(14.sp, ScrFixed.dim).copy(fontFamily = font.family ?: androidx.compose.ui.text.font.FontFamily.Default),
                    )
                }
                if (font == selected) Text("✓", style = t(16.sp, ScrFixed.accent, FontWeight.Bold))
            }
        }
    }
}

@Composable
private fun PermissionPage(ui: SettingsUi, cb: SettingsCallbacks) {
    // 안심 문구 (짧게)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SoftFill)
            .border(1.dp, CardLine, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Lock, null, tint = ScrFixed.accent, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Column {
            Text("폴더폰 모드에 필요한 설정이에요", style = t(13.sp, weight = FontWeight.Bold))
            Text("이 권한으로 확인하는 정보는 휴대폰에서 폴더폰 모드를 작동시키는 데만 사용하며, 외부로 전송하지 않아요.", style = t(12.sp, ScrFixed.text.copy(alpha = 0.85f)))
        }
    }
    val doneCount = ui.steps.count { it.done }
    Section("폴더폰 준비 ${doneCount}/${ui.steps.size}")
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Card)) {
        ui.steps.forEachIndexed { i, s ->
            StepRow(i + 1, s) { cb.onStep(s.id) }
            if (i < ui.steps.lastIndex) Divider()
        }
    }
}

@Composable
private fun AppSettingsPage(ui: SettingsUi, cb: SettingsCallbacks, detail: String? = null) {
    if(detail == null || detail == "폴더폰 메뉴") {
        MenuLayoutEditor(ui.slots, ui.editable, cb)
    }
    if(detail == null || detail == "알림 관리") {
    Section("알림을 받을 앱 ${ui.allowedNotifApps.size}/3")
    Text("기본 전화·문자·알람 알림은 따로 추가하지 않아도 받아요.", style = t(12.sp, ScrFixed.dim))
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Card).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text("전화·문자·알람·재난문자는 항상 와요", style = t(12.sp, ScrFixed.dim))
        ui.allowedNotifApps.forEach { app ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(app.label, style = t(15.sp), modifier = Modifier.weight(1f).padding(vertical = 12.dp))
                if (ui.editable) {
                    Text(
                        "빼기",
                        style = t(13.sp, ScrFixed.dim),
                        modifier = Modifier.clickable { cb.onRemoveNotifApp(app.pkg) }.padding(horizontal = 6.dp, vertical = 3.dp),
                    )
                }
            }
        }
        if (ui.allowedNotifApps.size < 3 && ui.editable) {
            Text(
                "+ 앱 추가",
                style = t(14.sp, ScrFixed.accent, FontWeight.Bold),
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(SoftFill).clickable(onClick = cb::onAddNotifApp).padding(14.dp),
            )
        }
        if (!ui.editable) Text("폴더폰 모드에서는 보기만 할 수 있어요", style = t(12.sp, ScrFixed.dim))
    }

    }
    if(detail == null || detail == "기타") {
    Section(if(detail == null) "기타" else "홈 화면")
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Card)) {
        if(detail == null) {
            LinkRow("해제 기록", "사유·사용 시간", cb::onHistory)
            Divider()
        }
        LinkRow("취침 모드", "자동 전환", cb::onBedtime)
        LinkRow("스마트폰 모드 홈 화면", ui.smartHomeLabel, cb::onSmartHome)
        if(detail == null) {
            Divider()
            LinkRow("개인정보처리방침", "", cb::onPrivacy)
            Divider()
            LinkRow("광고 개인정보 설정", "", cb::onAdPrivacy)
            Divider()
            LinkRow("오픈소스 라이선스", "", cb::onLicenses)
        }
    }
    }
}

@Composable
private fun HomeMenu(symbol: String, title: String, subtitle: String, action: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = action).padding(horizontal = 14.dp, vertical = 15.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(SoftFill), contentAlignment = Alignment.Center) { Text(symbol, style = t(20.sp, ScrFixed.accent, FontWeight.Bold)) }
        Spacer(Modifier.width(12.dp))
        Text(title, style = t(15.sp, weight = FontWeight.Medium), modifier = Modifier.weight(1f))
        Text(subtitle, style = t(12.sp, ScrFixed.dim))
        Spacer(Modifier.width(8.dp))
        Text("›", style = t(20.sp, ScrFixed.dim))
    }
}

@Composable
private fun SecondaryButton(text: String, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(SoftFill)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = t(16.sp, weight = FontWeight.Bold)) }
}

@Composable
private fun Section(text: String) =
    Text(text, style = t(13.sp, ScrFixed.accent, FontWeight.Bold), modifier = Modifier.padding(start = 4.dp, top = 2.dp))

@Composable
private fun Divider() = Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp).height(1.dp).background(CardLine))

@Composable
private fun StepRow(n: Int, s: SetupStep, onClick: () -> Unit) {
    val row = Modifier.fillMaxWidth()
    Row(
        (if (s.done) row else row.clickable(onClick = onClick)).padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(if (s.done) ScrFixed.accent else SoftFill),
            contentAlignment = Alignment.Center,
        ) {
            if (s.done) {
                Icon(Icons.Filled.Check, null, tint = ActionText, modifier = Modifier.size(16.dp))
            } else {
                Text("$n", style = t(13.sp, weight = FontWeight.Bold))
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(s.title, style = t(14.sp, weight = FontWeight.Bold))
                Spacer(Modifier.width(6.dp))
                Text(if (s.required) "필수" else "선택", style = t(11.sp, if (s.required) ScrFixed.warn else ScrFixed.dim))
            }
            Text(s.desc, style = t(12.sp, ScrFixed.dim), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        if (s.done) {
            Text("완료", style = t(13.sp, ScrFixed.accent, FontWeight.Bold))
        } else {
            Text(
                "켜기",
                style = t(13.sp, ActionText, FontWeight.Bold),
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.verticalGradient(listOf(ScrFixed.accent, ScrFixed.accentDeep)))
                    .padding(horizontal = 12.dp, vertical = 5.dp),
            )
        }
    }
}

@Composable
internal fun MenuLayoutEditor(slots: List<SlotItem>, editable: Boolean, cb: SettingsCallbacks = NoCallbacks) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    var moving by rememberSaveable(editable) { mutableStateOf(false) }
    var sourceSlot by rememberSaveable(editable) { mutableStateOf<Int?>(null) }
    val source = slots.firstOrNull { it.slot == sourceSlot && !it.empty }
    val visibleSlots = Screen.Menu.PAGES[page]
    val itemsBySlot = slots.associateBy { it.slot }
    val canMove = editable && slots.any { it.slot in AppPrefs.USER_SLOTS && !it.empty }

    BackHandler(enabled = moving) {
        sourceSlot = null
        moving = false
    }
    Section("폴더폰 메뉴")
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Card).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Screen.Menu.PAGES.indices.forEach { index ->
                val selected = index == page
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(9.dp))
                        .background(if (selected) ScrFixed.accent else SoftFill)
                        .selectable(selected = selected, onClick = { page = index })
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("${index + 1}페이지", style = t(14.sp, if (selected) ActionText else ScrFixed.text, FontWeight.Bold))
                }
            }
        }
        Text(
            when {
                !editable -> "스마트폰 모드에서 편집할 수 있어요."
                !moving -> "빈 칸을 눌러 앱을 추가하세요. 길게 누르면 칸을 비울 수 있어요."
                source == null -> "옮길 앱을 고르세요."
                else -> "‘${source.label}’ 앱을 놓을 칸을 고르세요. 이미 다른 앱이 있으면 두 앱의 자리가 바뀌어요."
            },
            style = t(12.sp, ScrFixed.dim),
        )
        visibleSlots.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { slot ->
                    val item = itemsBySlot[slot] ?: SlotItem(slot, "비어 있음", empty = true)
                    val enabled = editable && slot in AppPrefs.USER_SLOTS && (!moving || source != null || !item.empty)
                    SlotCell(
                        item, slot - visibleSlots.first + 1, enabled, Modifier.weight(1f),
                        selected = moving && slot == source?.slot,
                        onClick = {
                            if (!moving) cb.onSlot(slot)
                            else if (source == null) sourceSlot = slot
                            else if (source.slot == slot) sourceSlot = null
                            else {
                                cb.onMoveSlot(source.slot, slot)
                                sourceSlot = null
                                moving = false
                            }
                        },
                        onLong = if (moving || item.empty) null else { { cb.onClearSlot(slot) } },
                    )
                }
            }
        }
        if (canMove || moving) {
            SecondaryButton(if (moving) "이동 취소" else "앱 위치 옮기기") {
                sourceSlot = null
                moving = !moving
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SlotCell(item: SlotItem, shortcut: Int, editable: Boolean, modifier: Modifier, selected: Boolean, onClick: () -> Unit, onLong: (() -> Unit)?) {
    val userSlot = item.slot in AppPrefs.USER_SLOTS
    val base = modifier
        .clip(RoundedCornerShape(10.dp))
        .background(if (userSlot && editable) SoftFill else Color.Transparent)
        .then(if (selected) Modifier.border(2.dp, ScrFixed.accent, RoundedCornerShape(10.dp)) else Modifier)
    Column(
        (if (userSlot && editable) base.combinedClickable(onClick = onClick, onLongClick = onLong) else base)
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(30.dp), contentAlignment = Alignment.Center) {
            when {
                item.icon != null -> Image(item.icon, null, Modifier.size(30.dp))
                item.empty -> Box(
                    Modifier.size(30.dp).border(1.5.dp, ScrFixed.faint, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) { Text("+", style = t(18.sp, ScrFixed.faint)) }
                else -> Box(
                    Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(SoftFill),
                    contentAlignment = Alignment.Center,
                ) { Text(item.label.take(1), style = t(15.sp, weight = FontWeight.Bold)) }
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            "$shortcut ${item.label}",
            style = t(12.sp, if (item.empty) ScrFixed.faint else ScrFixed.text),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun LinkRow(title: String, value: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = t(14.sp), modifier = Modifier.weight(1f))
        if (value.isNotEmpty()) Text(value, style = t(13.sp, ScrFixed.dim))
        Text("  ›", style = t(16.sp, ScrFixed.dim))
    }
}

@Composable
private fun PrimaryButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    val base = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
    Box(
        (if (enabled) base.clickable(onClick = onClick) else base)
            .background(
                if (enabled) Brush.verticalGradient(listOf(ScrFixed.accent, ScrFixed.accentDeep))
                else Brush.verticalGradient(listOf(SoftFill, SoftFill)),
            )
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = t(16.sp, if (enabled) ActionText else ScrFixed.dim, FontWeight.Bold)) }
}

@Composable
private fun Banner(title: String, desc: String, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0x40FFC98A))
            .border(1.dp, ScrFixed.warn, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
    ) {
        Text(title, style = t(15.sp, ScrFixed.warn, FontWeight.Bold))
        Text(desc, style = t(13.sp))
    }
}

// ---------------- 미리보기용 예시 데이터 ----------------

internal val previewSettingsFirstRun = SettingsUi(
    version = "0.4.0",
    modeText = "처음 설정 중",
    setupDone = false,
    smartEndText = null,
    homeLost = false,
    steps = listOf(
        SetupStep(StepId.HOME, "기본 홈 앱", "홈 버튼을 누르면 폴더폰 화면이 떠요", done = true, required = true),
        SetupStep(StepId.NOTIF_ACCESS, "알림 접근", "고른 앱 알림만 남기고 나머지는 지워요", done = false, required = true),
        SetupStep(StepId.USAGE_ACCESS, "사용 기록 접근", "다른 앱이 열리면 폴더폰으로 돌려보내요", done = false, required = true),
        SetupStep(StepId.OVERLAY, "다른 앱 위에 표시", "막힌 앱 대신 폴더폰 화면을 띄워요", done = false, required = true),
        SetupStep(StepId.POST_NOTIF, "알림 표시", "남은 시간, 종료 30분·10분 전 알림", done = true, required = false),
        SetupStep(StepId.EXACT_ALARM, "알람 및 리마인더", "종료 전 알림을 정확한 시각에", done = false, required = false),
        SetupStep(StepId.CONTACTS, "연락처", "폴더폰 화면에 연락처 보여주기", done = false, required = false),
        SetupStep(StepId.CALL, "전화 걸기", "번호를 누르면 바로 걸기", done = false, required = false),
    ),
    slots = listOf(
        SlotItem(1, "전화"), SlotItem(2, "문자"), SlotItem(3, "연락처"),
        SlotItem(4, "알람"), SlotItem(5, "카메라"), SlotItem(6, "카카오톡"),
        SlotItem(7, "지도"), SlotItem(8, "비어 있음", empty = true), SlotItem(9, "비어 있음", empty = true),
    ),
    allowedNotifApps = listOf(NotifApp("com.kakao.talk", "카카오톡")),
    editable = true,
    smartHomeLabel = "One UI 홈",
)

@Composable
private fun FeedbackSettings() {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("jeopda_feedback", android.content.Context.MODE_PRIVATE) }
    var sound by remember { mutableStateOf(prefs.getBoolean("sound", true)) }
    var vibration by remember { mutableStateOf(prefs.getBoolean("vibration", true)) }
    var volume by remember { mutableIntStateOf(prefs.getInt("volume", 30).coerceIn(0,100)) }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Card).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("버튼 효과음", style = t(16.sp, weight = FontWeight.Bold))
                Text("폴더폰 버튼을 누를 때 소리 재생", style = t(12.sp, ScrFixed.dim))
            }
            androidx.compose.material3.Switch(checked = sound, onCheckedChange = { sound=it; prefs.edit { putBoolean("sound",it) } })
        }
        Divider()
        Text("효과음 크기 · ${volume}%", style = t(14.sp))
        androidx.compose.material3.Slider(value=volume.toFloat(), onValueChange={ volume=it.toInt() }, onValueChangeFinished={ prefs.edit { putInt("volume",volume) } }, valueRange=0f..100f, steps=19, enabled=sound)
        Divider()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("터치 진동", style = t(16.sp, weight = FontWeight.Bold))
                Text("기기의 터치 진동 설정을 따릅니다.", style = t(12.sp, ScrFixed.dim))
            }
            androidx.compose.material3.Switch(checked=vibration,onCheckedChange={ vibration=it; prefs.edit { putBoolean("vibration",it) } })
        }
    }
}
