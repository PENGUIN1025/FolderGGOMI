package com.aggro1025.jeopda.ui.folder

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.aggro1025.jeopda.ads.UnlockAds
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.zIndex
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aggro1025.jeopda.data.Contact
import com.aggro1025.jeopda.data.UnlockRules
import com.aggro1025.jeopda.data.UnlockRules.ReasonCheck
import com.aggro1025.jeopda.session.UnlockMethod
import com.aggro1025.jeopda.ui.JeopdaTheme
import com.aggro1025.jeopda.ui.Scr
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 화면의 버튼부와 물리 키 입력을 지금 보이는 화면으로 보낸다 */
class KeyRouter {
    var handler: ((FolderKey) -> Unit)? = null
    fun dispatch(key: FolderKey): Boolean = handler?.let { it(key); true } ?: false
}

data class MenuEntry(
    val slot: Int,
    val label: String,
    val empty: Boolean = false,
    val icon: ImageBitmap? = null,
    val miniGames: Boolean = false,
)

interface FolderActions {
    fun openMenuSlot(slot: Int)
    /** 바로 전화 걸기 (긴급번호는 기본 전화 앱으로 넘김) */
    fun call(number: String)
    fun openRecentCalls()
    /** 기본 문자 앱의 작성 화면으로 넘김 */
    fun sms(number: String)
    fun hasContactsPermission(): Boolean
    fun requestContactsPermission()
    fun openSettings()
    fun isFreeAvailable(): Boolean = freeRemaining() > 0
    /** 오늘 남은 무료 해제 횟수 */
    fun freeRemaining(): Int
    /** 500원 결제로 오늘 무료 해제 다시 채우기 */
    fun buyRefill() = Unit
    /** 알림 차단(알림 접근 권한)이 켜져 있는지 */
    fun isNotificationBlockOn(): Boolean
    /** 다른 앱 막기(사용 기록·다른 앱 위에 표시 권한)가 켜져 있는지 */
    fun isAppGuardOn(): Boolean = true
    fun unlock(minutes: Int, reason: String, method: UnlockMethod)
    /** 보상형 광고를 차례로 보여 준다. 결과는 한 번만 온다 */
    fun playUnlockAds(onProgress: (Int) -> Unit, onResult: (com.aggro1025.jeopda.ads.UnlockAds.Result) -> Unit)
}

private data class MethodOption(val method: UnlockMethod, val title: String, val note: String, val enabled: Boolean)

private val QUICK_REASONS = listOf("업무 연락 확인", "길찾기", "결제·송금", "사진 정리")

@Composable
fun FolderApp(
    screen: Screen,
    onScreen: (Screen) -> Unit,
    menu: List<MenuEntry>,
    actions: FolderActions,
    router: KeyRouter,
    devUnlock: Boolean,
    contacts: List<Contact> = emptyList(),
) {
    // 숫자 키패드가 보이는 정도(1 = 보임, 0 = 가림). 화면이 바뀌어도 이어지게 여기서 들고 있어서
    // 미니게임에 들어가면 키패드가 아래로 내려가며 화면이 넓어지고, 나오면 다시 올라온다
    val keysShown = remember { androidx.compose.animation.core.Animatable(if (screen is Screen.PlayGame) 0f else 1f) }
    androidx.compose.runtime.CompositionLocalProvider(LocalKeysShown provides keysShown) {
        FolderAppScreens(screen, onScreen, menu, actions, router, devUnlock, contacts)
    }
}

@Composable
private fun FolderAppScreens(
    screen: Screen,
    onScreen: (Screen) -> Unit,
    menu: List<MenuEntry>,
    actions: FolderActions,
    router: KeyRouter,
    devUnlock: Boolean,
    contacts: List<Contact>,
) {
    when (screen) {
        Screen.Home -> {
            val onKey: (FolderKey) -> Unit = { k ->
                when {
                    k == FolderKey.SOFT_LEFT -> onScreen(Screen.UnlockMethod())
                    k == FolderKey.OK -> onScreen(Screen.Menu())
                    k == FolderKey.SOFT_RIGHT -> actions.openSettings()
                    k == FolderKey.CALL -> onScreen(Screen.Dialer())
                    k.char != null -> onScreen(Screen.Dialer(k.char.toString()))
                }
            }
            BindKeys(router, onKey)
            FolderPhone(null, SoftLabels("해제", "메뉴", "설정"), onKey, scene = true) {
                HomeDisplay(
                    actions.freeRemaining(),
                    actions.isNotificationBlockOn() && actions.isAppGuardOn(),
                    onFixNotif = { actions.openSettings() },
                )
            }
        }

        is Screen.Menu -> {
            val onKey: (FolderKey) -> Unit = { key ->
                val slot = key.digit?.let(screen::slotForKey)
                when {
                    slot != null -> actions.openMenuSlot(slot)
                    key == FolderKey.OK -> actions.openMenuSlot(screen.selected)
                    key == FolderKey.SOFT_LEFT -> onScreen(screen.otherPage())
                    key == FolderKey.SOFT_RIGHT || key == FolderKey.END -> onScreen(Screen.Home)
                    key == FolderKey.UP -> onScreen(screen.move(-3))
                    key == FolderKey.DOWN -> onScreen(screen.move(3))
                    key == FolderKey.LEFT -> onScreen(screen.move(-1))
                    key == FolderKey.RIGHT -> onScreen(screen.move(1))
                    key == FolderKey.CALL -> onScreen(Screen.Dialer())
                    key == FolderKey.HASH -> onScreen(Screen.Games(screen.selected))
                }
            }
            BindKeys(router, onKey)
            val pageLabel = if (screen.page == 0) "다음" else "이전"
            FolderPhone("메뉴 ${screen.page + 1}/2", SoftLabels(pageLabel, "열기", "뒤로"), onKey) {
                MenuDisplay(
                    menu, screen, onTap = actions::openMenuSlot,
                    onGames = { onScreen(Screen.Games(screen.selected)) },
                    onPageChange = { onScreen(screen.otherPage()) },
                )
            }
        }

        is Screen.Games -> com.aggro1025.jeopda.ui.folder.games.GameHub(screen, onScreen, router)
        is Screen.PlayGame -> com.aggro1025.jeopda.ui.folder.games.PlayGameScreen(screen, onScreen, router)

        is Screen.UnlockMethod -> {
            val options = buildList {
                val left = actions.freeRemaining()
                add(
                    MethodOption(
                        UnlockMethod.FREE, "하루 ${UnlockRules.FREE_PER_DAY}회 무료",
                        if (left > 0) "오늘 ${left}회 남았어요" else "오늘은 다 썼어요", left > 0,
                    ),
                )
                add(MethodOption(UnlockMethod.AD, "광고 보고 폴더폰 모드 해제하기", "광고를 보는 동안 스마트폰이 정말 필요한지 생각해요", true))
                // 500원 결제 = 오늘 무료 해제를 다시 채우기 (무료가 남아 있으면 살 필요가 없어서 흐리게)
                add(
                    MethodOption(
                        UnlockMethod.PAY, "500원으로 무료 해제 초기화",
                        if (left > 0) "무료가 ${left}회 남아 있어요" else "",
                        left == 0,
                    ),
                )
                if (devUnlock) add(MethodOption(UnlockMethod.DEV, "개발용 해제", "디버그 빌드에만 보여요", true))
            }
            val sel = screen.selected.coerceIn(options.indices)
            val choose: (Int) -> Unit = { i ->
                val o = options.getOrNull(i)
                if (o != null && o.enabled && o.method == UnlockMethod.PAY) actions.buyRefill()
                else if (o != null && o.enabled) onScreen(Screen.UnlockInput(o.method))
                else if (o != null) onScreen(Screen.UnlockMethod(i))
            }
            val onKey: (FolderKey) -> Unit = { k ->
                val d = k.digit
                when {
                    d != null && d in 1..options.size -> choose(d - 1)
                    k == FolderKey.OK || k == FolderKey.SOFT_LEFT -> choose(sel)
                    k == FolderKey.UP -> onScreen(Screen.UnlockMethod((sel - 1 + options.size) % options.size))
                    k == FolderKey.DOWN -> onScreen(Screen.UnlockMethod((sel + 1) % options.size))
                    k == FolderKey.SOFT_RIGHT || k == FolderKey.END -> onScreen(Screen.Home)
                }
            }
            BindKeys(router, onKey)
            FolderPhone("해제 방법", SoftLabels("", "선택", "뒤로"), onKey) {
                Column(Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 8.dp)) {
                    options.forEachIndexed { i, o ->
                        ListRow(
                            number = i + 1,
                            title = o.title,
                            note = o.note,
                            selected = i == sel,
                            enabled = o.enabled,
                            onClick = { choose(i) },
                        )
                    }
                }
            }
        }

        is Screen.UnlockInput -> UnlockInputScreen(screen, onScreen, actions, router)
        is Screen.Dialer -> DialerScreen(screen.number, contacts, onScreen, actions, router)
        is Screen.Contacts -> ContactsScreen(screen, contacts, onScreen, actions, router)
        is Screen.UnlockWait -> UnlockWaitScreen(screen, onScreen, actions, router)
        is Screen.UnlockAd -> UnlockAdScreen(screen, onScreen, actions, router)
        is Screen.Blocked -> {
            val onKey: (FolderKey) -> Unit = { k ->
                when (k) {
                    FolderKey.SOFT_LEFT -> onScreen(Screen.UnlockMethod())
                    FolderKey.OK, FolderKey.SOFT_RIGHT, FolderKey.END -> onScreen(Screen.Home)
                    else -> Unit
                }
            }
            BindKeys(router, onKey)
            FolderPhone("쓸 수 없는 앱", SoftLabels("해제", "확인", "닫기"), onKey) {
                Column(
                    Modifier.fillMaxSize().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(screen.label, style = scrText(22.sp, weight = FontWeight.Bold), textAlign = TextAlign.Center)
                    Spacer(Modifier.height(8.dp))
                    Text("폴더폰 모드에서는 쓸 수 없는 앱이에요", style = scrText(15.sp, Scr.dim))
                    Spacer(Modifier.height(18.dp))
                    Text("쓰려면 '해제'를 눌러 스마트폰 모드로 바꿔요", style = scrText(13.sp, Scr.faint))
                }
            }
        }
    }
}

/** 지금 화면의 키 처리 함수를 물리 키 입력에도 연결 */
@Composable
internal fun BindKeys(router: KeyRouter, onKey: (FolderKey) -> Unit) {
    SideEffect { router.handler = onKey }
}

// ---------------- 홈 (대기 화면) ----------------

@Composable
internal fun HomeDisplay(freeLeft: Int, notifBlockOn: Boolean, onFixNotif: () -> Unit, animateScene: Boolean = true) {
    val freeAvailable = freeLeft > 0
    val now = rememberNow()
    val date = remember(now / 60_000) { Date(now) }

    // 구름 고양이 테마: 글자는 오른쪽 위에 모으고 아래는 그림에 양보. 무료 해제 표시는 넣지 않음(그림과 안 어울림)
    val homeTheme = com.aggro1025.jeopda.ui.theme.LocalFolderTheme.current
    if (homeTheme.starlight) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().zIndex(1f).padding(horizontal = 20.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("폴더폰 모드", style = scrText(14.sp, weight = FontWeight.Bold))
                    Text(SimpleDateFormat("M월 d일 (E)", Locale.KOREA).format(date), style = scrText(12.sp, Scr.dim))
                }
                Text(SimpleDateFormat("a h:mm", Locale.KOREA).format(date), style = scrText(22.sp, weight = FontWeight.Medium))
            }
            Text(
                if (notifBlockOn) "오늘 무료 해제 ${freeLeft}회 남음" else "알림·앱 차단이 꺼져 있어요 · 눌러서 켜기",
                style = scrText(12.sp, Scr.dim),
                modifier = Modifier.align(Alignment.CenterHorizontally).zIndex(1f)
                    .then(if (notifBlockOn) Modifier else Modifier.clickable(onClick = onFixNotif))
                    .padding(vertical = 2.dp),
            )
            StarlightScene(homeTheme, Modifier.weight(1f).fillMaxWidth(), animateScene)
        }
        return
    }
    if (homeTheme.id == "pixel_chick" || homeTheme.character || homeTheme == com.aggro1025.jeopda.ui.theme.FolderTheme.LITTLE_GHOST) {
        Box(Modifier.fillMaxSize()) {
        if (homeTheme.character) KkomiRoom(homeTheme, Modifier.fillMaxSize()) else if (homeTheme.id == "pixel_chick") ChickScene(Modifier.fillMaxSize()) else GhostScene(Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 2.dp)) {
            Text("폴더폰 모드", style = scrText(15.sp, weight = FontWeight.Bold))
            Text(SimpleDateFormat("M월 d일 (E)", Locale.KOREA).format(date), style = scrText(12.sp, Scr.dim))
            // 꼬미, 꼬돌: 왼쪽 위 창문 그림과 겹치지 않게 시계를 오른쪽으로
            val clockAlign = if (homeTheme == com.aggro1025.jeopda.ui.theme.FolderTheme.KKOMI_DUO) Alignment.End else Alignment.CenterHorizontally
            Row(Modifier.align(clockAlign), verticalAlignment = Alignment.Bottom) {
                Text(SimpleDateFormat("a", Locale.KOREA).format(date), style = scrText(15.sp), modifier = Modifier.padding(bottom = 8.dp, end = 6.dp))
                Text(SimpleDateFormat("h:mm", Locale.KOREA).format(date), style = scrText(46.sp, weight = FontWeight.Light))
            }
            Spacer(Modifier.weight(1f))
            Text(if (!notifBlockOn) "알림·앱 차단이 꺼져 있어요 · 눌러서 켜기" else "오늘 무료 해제 ${freeLeft}회 남음", style = scrText(12.sp, Scr.dim), modifier = Modifier.align(Alignment.CenterHorizontally).then(if (!notifBlockOn) Modifier.clickable(onClick = onFixNotif) else Modifier).padding(vertical = 4.dp))
        }
        }
        return
    }
    if (homeTheme.cloud || homeTheme.najeon) {
        // 나전칠기: 시계에 진주빛, 숫자 사이를 조금 넓게
        val clockStyle = if (homeTheme.najeon) scrText(52.sp, weight = FontWeight.Light).copy(brush = com.aggro1025.jeopda.ui.theme.NJ.pearlText, letterSpacing = 1.5.sp) else scrText(52.sp, weight = FontWeight.Light)
        Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 2.dp), horizontalAlignment = Alignment.End) {
            Text("폴더폰 모드", style = scrText(15.sp, weight = FontWeight.Bold))
            Text(SimpleDateFormat("M월 d일 (E)", Locale.KOREA).format(date), style = scrText(12.sp, Scr.text.copy(alpha = 0.9f)))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    SimpleDateFormat("a", Locale.KOREA).format(date),
                    style = scrText(15.sp),
                    modifier = Modifier.padding(bottom = 10.dp, end = 6.dp),
                )
                Text(SimpleDateFormat("h:mm", Locale.KOREA).format(date), style = clockStyle)
            }
            Spacer(Modifier.weight(1f))
            if (!notifBlockOn) {
                Text(
                    "알림·앱 차단이 꺼져 있어요 · 눌러서 켜기",
                    style = scrText(12.sp, Scr.warn),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x993A2E4D))
                        .clickable(onClick = onFixNotif)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                )
                Spacer(Modifier.height(8.dp))
            }
        }
        return
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 6.dp)) {
        // 실제 폴더폰의 "통신사 이름 + 날짜" 자리
        Text("폴더폰 모드", style = scrText(17.sp, weight = FontWeight.Bold))
        Text(
            SimpleDateFormat("M월 d일 (E)", Locale.KOREA).format(date),
            style = scrText(14.sp, Scr.dim),
        )
        Spacer(Modifier.weight(0.8f))
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    SimpleDateFormat("a", Locale.KOREA).format(date),
                    style = scrText(20.sp, Scr.dim),
                    modifier = Modifier.padding(bottom = 14.dp, end = 6.dp),
                )
                Text(
                    SimpleDateFormat("h:mm", Locale.KOREA).format(date),
                    style = scrText(76.sp, weight = FontWeight.Light),
                )
            }
        }
        Spacer(Modifier.weight(1f))
        // 알림 차단이 꺼져 있으면 그 안내를 먼저 (누르면 설정으로)
        val chipBase = Modifier
            .align(Alignment.CenterHorizontally)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x33000000))
        Row(
            (if (notifBlockOn) chipBase else chipBase.clickable(onClick = onFixNotif))
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val dot = when {
                !notifBlockOn -> Scr.warn
                freeAvailable -> Scr.accent
                else -> Scr.faint
            }
            Box(Modifier.size(7.dp).clip(CircleShape).background(dot))
            Text(
                when {
                    !notifBlockOn -> "  알림·앱 차단이 꺼져 있어요 · 눌러서 켜기"
                    freeAvailable -> "  오늘 무료 해제 ${freeLeft}회 남음"
                    else -> "  오늘 무료 해제를 썼어요"
                },
                style = scrText(12.sp, if (notifBlockOn) Scr.dim else Scr.warn),
            )
        }
        Spacer(Modifier.height(4.dp))
    }
}

// ---------------- 메뉴 (아이콘 격자) ----------------

@Composable
private fun MenuDisplay(
    menu: List<MenuEntry>,
    screen: Screen.Menu,
    onTap: (Int) -> Unit,
    onGames: () -> Unit,
    onPageChange: () -> Unit,
) {
    val pager = rememberPagerState(initialPage = screen.page) { Screen.Menu.PAGES.size }
    val currentPage by rememberUpdatedState(screen.page)
    val changePage by rememberUpdatedState(onPageChange)
    LaunchedEffect(screen.page) {
        if (pager.settledPage != screen.page) pager.requestScrollToPage(screen.page)
    }
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }.collect { page ->
            if (page != currentPage) changePage()
        }
    }

    val entries = remember(menu) { menu.associateBy { it.slot } }
    Column(Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 6.dp)) {
        HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth().testTag("menu_pager")) { page ->
            val slots = Screen.Menu.PAGES[page]
            Column(Modifier.fillMaxSize()) {
                slots.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth().weight(1f)) {
                        row.forEach { slot ->
                            val entry = entries[slot] ?: MenuEntry(slot, "", empty = true)
                            MenuCell(entry, slot - slots.first + 1, slot == screen.selected, Modifier.weight(1f).fillMaxHeight()) {
                                onTap(slot)
                            }
                        }
                    }
                }
            }
        }
        if (menu.none { it.miniGames }) {
            Text("# 미니게임", style = scrText(12.sp, Scr.accent),
                modifier = Modifier.align(Alignment.End).clickable(onClick = onGames).padding(horizontal = 8.dp, vertical = 4.dp))
        }
    }
}

@Composable
private fun MenuCell(entry: MenuEntry, shortcut: Int, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    val base = modifier.padding(3.dp).clip(shape)
    val fs = frameStyle()
    val framed = if (selected) {
        if (com.aggro1025.jeopda.ui.theme.LocalFolderTheme.current.starlight) {
            base.folderChoiceBackground(12.dp, true, entry.slot)
        } else base
            .background(Brush.verticalGradient(listOf(Scr.accent.copy(alpha = 0.4f), Scr.accentDeep.copy(alpha = 0.2f))))
            .then(if (fs != 0) Modifier.inkFrame(fs, 12.dp, strong = true, seed = entry.slot) else Modifier.border(2.dp, Scr.accent, shape))
    } else {
        base
    }
    BoxWithConstraints(framed.clickable(onClick = onClick)) {
        // 칸 높이에 맞춰 아이콘 크기를 줄인다 (세로가 짧은 폰에서 이름이 잘리지 않게)
        val iconSize = (maxHeight - 34.dp).coerceIn(24.dp, 46.dp)
        Column(
            Modifier.fillMaxSize().padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            MenuIcon(entry, iconSize)
            Spacer(Modifier.height(4.dp))
            Text(
                entry.label,
                style = scrText(
                    13.sp,
                    color = if (entry.empty) Scr.faint else Scr.text,
                    weight = if (selected) FontWeight.Bold else FontWeight.Normal,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
        // 숫자키 번호
        Text(
            "$shortcut",
            style = scrText(11.sp, if (selected) Scr.text else Scr.dim, FontWeight.Bold),
            modifier = Modifier.padding(start = 7.dp, top = 4.dp),
        )
    }
}

/** 실제 앱 아이콘. 읽지 못하면(미리보기, 기본 앱을 못 찾은 경우) 색 사각형 + 기호 */
@Composable
private fun MenuIcon(entry: MenuEntry, size: Dp) {
    if (entry.miniGames) {
        Image(androidx.compose.ui.res.painterResource(com.aggro1025.jeopda.R.drawable.ic_mini_games), null, Modifier.size(size))
        return
    }
    if (isCatTheme()) {
        CatMenuIcon(entry.slot, entry.icon, entry.empty, size, entry.label)
        return
    }
    if (frameStyle() == 2) {
        NajeonMenuIcon(entry.slot, entry.icon, entry.empty, size, entry.label)
        return
    }
    when {
        entry.icon != null -> Image(entry.icon, contentDescription = null, modifier = Modifier.size(size))
        entry.empty -> Box(
            Modifier
                .size(size)
                .border(1.5.dp, Scr.faint, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) { Text("+", style = scrText(22.sp, Scr.faint)) }
        else -> {
            val colors = FALLBACK_COLORS[(entry.slot - 1) % FALLBACK_COLORS.size]
            Box(
                Modifier
                    .size(size)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(colors)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Symbols.forSlot(entry.slot),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.56f),
                )
            }
        }
    }
}

private val FALLBACK_COLORS = listOf(
    listOf(Color(0xFF4CD964), Color(0xFF1E9E48)),
    listOf(Color(0xFFFFD54F), Color(0xFFF2A100)),
    listOf(Color(0xFF64B5F6), Color(0xFF1E6FD9)),
    listOf(Color(0xFFFF8A65), Color(0xFFE0452B)),
    listOf(Color(0xFFB0BEC5), Color(0xFF607D8B)),
    listOf(Color(0xFF9575CD), Color(0xFF5E35B1)),
    listOf(Color(0xFF4DD0E1), Color(0xFF00838F)),
)

// ---------------- 목록 행 (해제 방법) ----------------

@Composable
private fun ListRow(
    number: Int,
    title: String,
    note: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(8.dp)
    val base = Modifier.fillMaxWidth().padding(vertical = 2.dp).clip(shape)
    val bar = if (selected) base.folderChoiceBackground(8.dp, true, number) else base
    Row(
        bar
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val fg = if (enabled || selected) Scr.text else Scr.faint
        Box(
            Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(if (selected) Color(0x40FFFFFF) else Color(0x26FFFFFF)),
            contentAlignment = Alignment.Center,
        ) { Text("$number", style = scrText(13.sp, fg, FontWeight.Bold)) }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, style = scrText(16.sp, fg, if (selected) FontWeight.Bold else FontWeight.Normal))
            // 설명이 없으면 제목만 (예: 결제 가능할 때의 500원 초기화)
            if (note.isNotEmpty()) Text(note, style = scrText(12.sp, if (selected) Scr.text.copy(alpha = 0.85f) else Scr.faint))
        }
    }
}

// ---------------- 시간·사유 입력 ----------------

/**
 * 해제 입력: 스크롤 없이 두 단계로 나눈다.
 * 1단계 시간(시계) → [다음] → 2단계 사유 → [해제]
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UnlockInputScreen(
    screen: Screen.UnlockInput,
    onScreen: (Screen) -> Unit,
    actions: FolderActions,
    router: KeyRouter,
) {
    val method = screen.method
    val minutes = screen.minutes
    var reason by rememberSaveable(method) { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    fun setMinutes(v: Int) {
        onScreen(screen.copy(minutes = v.coerceIn(UnlockRules.MIN_MINUTES, UnlockRules.MAX_MINUTES)))
        error = null
    }

    fun submit() {
        if (method == UnlockMethod.FREE && !actions.isFreeAvailable()) {
            error = "오늘 무료 해제는 다 썼어요"
            return
        }
        when (val c = UnlockRules.checkReason(reason)) {
            is ReasonCheck.TooShort -> error = "사유를 ${UnlockRules.MIN_REASON_CHARS}글자 이상 적어 주세요 (지금 ${c.count}글자)"
            ReasonCheck.Repetitive -> error = "같은 글자만 반복할 수는 없어요"
            ReasonCheck.Ok ->
                if (method == UnlockMethod.AD) {
                    onScreen(Screen.UnlockAd(minutes, reason.trim()))
                } else {
                    actions.unlock(minutes, reason, method)
                }
        }
    }

    val title = "스마트폰 모드 해제 · ${method.label}"

    if (screen.step == 0) {
        // ---- 1단계: 시간 ----
        val next = { onScreen(screen.copy(step = 1)) }
        val onKey: (FolderKey) -> Unit = { k ->
            when (k) {
                FolderKey.UP -> setMinutes(minutes + 60)
                FolderKey.DOWN -> setMinutes(minutes - 60)
                FolderKey.RIGHT -> setMinutes(minutes + UnlockRules.MINUTE_STEP)
                FolderKey.LEFT -> setMinutes(minutes - UnlockRules.MINUTE_STEP)
                FolderKey.SOFT_LEFT, FolderKey.OK -> next()
                FolderKey.SOFT_RIGHT, FolderKey.END -> onScreen(Screen.UnlockMethod())
                else -> Unit
            }
        }
        BindKeys(router, onKey)
        FolderPhone(title, SoftLabels("다음", "다음", "취소"), onKey) {
            Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 6.dp)) {
                Label("1/2 · 스마트폰 모드를 얼마 동안 쓸까요? (${UnlockRules.MIN_MINUTES}분~${UnlockRules.MAX_MINUTES / 60}시간)", Modifier.fillMaxWidth())
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    val size = minOf(maxWidth, maxHeight, 270.dp)
                    DialPicker(minutes, onChange = { setMinutes(it) }, size = size)
                }
                Text(
                    "바늘을 돌리면 5분 단위 · 가운데를 누르면 1분 단위",
                    style = scrText(11.sp, Scr.faint),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                )
            }
        }
        return
    }

    // ---- 2단계: 사유 ----
    val back = { onScreen(screen.copy(step = 0)) }
    val onKey: (FolderKey) -> Unit = { k ->
        when (k) {
            FolderKey.SOFT_LEFT, FolderKey.OK -> submit()
            FolderKey.SOFT_RIGHT, FolderKey.END -> back()
            else -> Unit
        }
    }
    BindKeys(router, onKey)
    FolderPhone(title, SoftLabels("해제", "", "이전"), onKey) {
        Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 6.dp)) {
            Text(
                "${durationText(minutes)} · ${SimpleDateFormat("a h:mm", Locale.KOREA).format(Date(System.currentTimeMillis() + minutes * 60_000L))}까지",
                style = scrText(14.sp, Scr.accent, FontWeight.Bold),
            )
            Spacer(Modifier.height(10.dp))
            val count = UnlockRules.reasonCharCount(reason)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Label("2/2 · 왜 스마트폰이 필요한가요?", Modifier.weight(1f))
                Text(
                    "$count/${UnlockRules.MIN_REASON_CHARS}",
                    style = scrText(13.sp, if (count >= UnlockRules.MIN_REASON_CHARS) Scr.accent else Scr.dim, FontWeight.Bold),
                )
            }
            Text(
                "솔직하게 적어 주세요. 사유는 이 폰 안에만 저장되고 밖으로 나가지 않아요",
                style = scrText(12.sp, Scr.faint),
                modifier = Modifier.padding(top = 2.dp),
            )
            BasicTextField(
                value = reason,
                onValueChange = { reason = it.take(200); error = null },
                textStyle = scrText(16.sp).copy(shadow = null),
                cursorBrush = SolidColor(Scr.accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0x59000000))
                    .then(if (frameStyle() != 0) Modifier.inkFrame(frameStyle(), 8.dp, strong = false) else Modifier.border(1.dp, Scr.dim.copy(alpha = 0.6f), RoundedCornerShape(8.dp)))
                    .padding(10.dp),
                minLines = 2,
                maxLines = 3,
                decorationBox = { inner ->
                    Box {
                        if (reason.isEmpty()) {
                            Text("${UnlockRules.MIN_REASON_CHARS}글자 이상 적어 주세요", style = scrText(15.sp, Scr.faint).copy(shadow = null))
                        }
                        inner()
                    }
                },
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                QUICK_REASONS.forEach { q ->
                    Chip(q) {
                        reason = if (reason.isBlank()) "$q " else "${reason.trimEnd()} $q "
                        error = null
                    }
                }
            }
            error?.let {
                Text(it, style = scrText(13.sp, Scr.warn), modifier = Modifier.padding(top = 8.dp))
            }
            Spacer(Modifier.weight(1f))
            // 키보드가 올라오면 아래 버튼부가 숨겨지므로 화면 안에도 버튼
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 4.dp)) {
                Button("이전", Modifier.weight(1f), primary = false) { back() }
                Button("해제하기", Modifier.weight(1f), primary = true) { submit() }
            }
        }
    }
}

// ---------------- 1분 기다리기 ----------------

/** 90 → "1시간 30분", 30 → "30분", 120 → "2시간" */
internal fun durationText(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return listOfNotNull(if (h > 0) "${h}시간" else null, if (m > 0 || h == 0) "${m}분" else null).joinToString(" ")
}

/** 카운트다운만 보여주고, 끝나면 해제. 취소하거나 화면을 떠나면 폴더폰 모드에 남는다 (4장 공통 규칙 5) */
@Composable
private fun UnlockWaitScreen(
    screen: Screen.UnlockWait,
    onScreen: (Screen) -> Unit,
    actions: FolderActions,
    router: KeyRouter,
) {
    val startedAt = remember(screen) { android.os.SystemClock.elapsedRealtime() }
    var left by remember(screen) { mutableIntStateOf(UnlockRules.WAIT_SECONDS) }
    val inspection = LocalInspectionMode.current
    LaunchedEffect(screen) {
        if (inspection) return@LaunchedEffect
        while (left > 0) {
            kotlinx.coroutines.delay(250)
            val passed = ((android.os.SystemClock.elapsedRealtime() - startedAt) / 1000).toInt()
            left = (UnlockRules.WAIT_SECONDS - passed).coerceAtLeast(0)
        }
        actions.unlock(screen.minutes, screen.reason, if (screen.adFailed) UnlockMethod.AD_WAIT else UnlockMethod.WAIT)
    }
    val cancel = { onScreen(Screen.Home) }
    val onKey: (FolderKey) -> Unit = { k ->
        if (k == FolderKey.SOFT_RIGHT || k == FolderKey.END) cancel()
    }
    BindKeys(router, onKey)
    FolderPhone(if (screen.adFailed) "광고를 불러오지 못했어요" else "잠시 기다려요", SoftLabels("", "", "취소"), onKey) {
        val passed = UnlockRules.WAIT_SECONDS - left
        Column(
            Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text("$left", style = scrText(80.sp, weight = FontWeight.Light))
            Spacer(Modifier.height(12.dp))
            // 문구는 10초마다 바뀐다
            Text(
                MINDFUL_LINES[(passed / 10 + screen.reason.length) % MINDFUL_LINES.size],
                style = scrText(18.sp, weight = FontWeight.Bold),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            Text("초 뒤에 스마트폰 모드가 켜져요", style = scrText(13.sp, Scr.dim))
            Spacer(Modifier.height(14.dp))
            Text(
                "적어 둔 이유: ${screen.reason} · ${durationText(screen.minutes)}",
                style = scrText(12.sp, Scr.faint),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

// ---------------- 광고 1개 보기 ----------------

@Composable
private fun UnlockAdScreen(
    screen: Screen.UnlockAd,
    onScreen: (Screen) -> Unit,
    actions: FolderActions,
    router: KeyRouter,
) {
    var index by remember(screen) { mutableIntStateOf(1) }
    var cancelledNote by remember(screen) { mutableStateOf(false) }
    val inspection = LocalInspectionMode.current
    // 화면을 떠난 뒤 늦게 온 결과는 무시
    var active by remember(screen) { mutableStateOf(true) }
    DisposableEffect(screen) { onDispose { active = false } }
    LaunchedEffect(screen) {
        if (inspection) return@LaunchedEffect
        actions.playUnlockAds(onProgress = { index = it }) { result ->
            if (!active) return@playUnlockAds
            when (result) {
                UnlockAds.Result.DONE -> actions.unlock(screen.minutes, screen.reason, UnlockMethod.AD)
                UnlockAds.Result.CANCELLED -> cancelledNote = true
                UnlockAds.Result.FAILED -> onScreen(Screen.UnlockWait(screen.minutes, screen.reason, adFailed = true))
            }
        }
    }
    val onKey: (FolderKey) -> Unit = { k ->
        when (k) {
            FolderKey.SOFT_RIGHT, FolderKey.END -> onScreen(Screen.Home)
            FolderKey.SOFT_LEFT, FolderKey.OK -> if (cancelledNote) onScreen(screen.copy(attempt = screen.attempt + 1))
            else -> Unit
        }
    }
    BindKeys(router, onKey)
    FolderPhone("잠깐 멈추는 시간", SoftLabels(if (cancelledNote) "다시 보기" else "", "", "취소"), onKey) {
        Column(
            Modifier.fillMaxSize().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (cancelledNote) {
                Text("광고를 끝까지 봐야 해제돼요", style = scrText(17.sp, weight = FontWeight.Bold))
                Spacer(Modifier.height(8.dp))
                Text("다시 보기를 누르면 처음부터 다시 봐요", style = scrText(13.sp, Scr.dim))
            } else {
                Text("$index / ${UnlockAds.COUNT}", style = scrText(56.sp, weight = FontWeight.Light))
                Text("광고를 불러오는 중이에요", style = scrText(15.sp, Scr.dim))
                Spacer(Modifier.height(18.dp))
                Text(
                    MINDFUL_LINES[(index + screen.attempt + screen.reason.length) % MINDFUL_LINES.size],
                    style = scrText(17.sp, weight = FontWeight.Bold),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(16.dp))
                Text("광고 ${UnlockAds.COUNT}개를 끝까지 보면 스마트폰 모드가 켜져요", style = scrText(13.sp, Scr.faint))
            }
            Spacer(Modifier.height(20.dp))
            Text(
                "${durationText(screen.minutes)} · ${screen.reason}",
                style = scrText(13.sp, Scr.faint),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

// ---------------- 공통 부품 ----------------

@Composable
private fun Label(text: String, modifier: Modifier = Modifier) =
    Text(text, style = scrText(14.sp, Scr.dim), modifier = modifier)

@Composable
private fun Chip(text: String, selected: Boolean = false, onClick: () -> Unit) {
    Text(
        text,
        style = scrText(13.sp, weight = if (selected) FontWeight.Bold else FontWeight.Normal),
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .folderChoiceBackground(14.dp, selected, text.length)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 5.dp),
    )
}

@Composable
private fun Button(text: String, modifier: Modifier, primary: Boolean, onClick: () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .folderChoiceBackground(10.dp, primary, text.length + 3)
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = scrText(16.sp, weight = FontWeight.Bold))
    }
}

// ---------------- Android Studio 미리보기 ----------------
// 파일을 열고 오른쪽 위 "Split" 또는 "Design"을 누르면 기기 없이 화면을 볼 수 있다.

internal object PreviewActions : FolderActions {
    override fun openMenuSlot(slot: Int) = Unit
    override fun call(number: String) = Unit
    override fun openRecentCalls() = Unit
    override fun sms(number: String) = Unit
    override fun hasContactsPermission() = true
    override fun requestContactsPermission() = Unit
    override fun openSettings() = Unit
    override fun freeRemaining() = 3
    override fun isNotificationBlockOn() = true
    override fun unlock(minutes: Int, reason: String, method: UnlockMethod) = Unit
    override fun playUnlockAds(onProgress: (Int) -> Unit, onResult: (com.aggro1025.jeopda.ads.UnlockAds.Result) -> Unit) = Unit
}

internal val previewMenu = listOf(
    MenuEntry(1, "전화"), MenuEntry(2, "문자"), MenuEntry(3, "연락처"),
    MenuEntry(4, "알람"), MenuEntry(5, "카메라"), MenuEntry(6, "카카오톡"),
    MenuEntry(7, "네이버 지도"), MenuEntry(8, "비어 있음", empty = true), MenuEntry(9, "비어 있음", empty = true),
)

@Composable
internal fun PreviewScreen(screen: Screen, devUnlock: Boolean = true) {
    CompositionLocalProvider(LocalInspectionMode provides true) {
        JeopdaTheme {
            FolderApp(screen, {}, previewMenu, PreviewActions, KeyRouter(), devUnlock = devUnlock, contacts = previewContacts)
        }
    }
}

@Preview(name = "1. 홈", device = "spec:width=384dp,height=832dp,dpi=500", showSystemUi = true)
@Composable
private fun HomePreview() = PreviewScreen(Screen.Home)

@Preview(name = "2. 메뉴", device = "spec:width=384dp,height=832dp,dpi=500", showSystemUi = true)
@Composable
private fun MenuPreview() = PreviewScreen(Screen.Menu(selected = 6))

@Preview(name = "3. 해제 방법", device = "spec:width=384dp,height=832dp,dpi=500", showSystemUi = true)
@Composable
private fun UnlockMethodPreview() = PreviewScreen(Screen.UnlockMethod())

@Preview(name = "4. 시간·사유 입력", device = "spec:width=384dp,height=832dp,dpi=500", showSystemUi = true)
@Composable
private fun UnlockInputPreview() = PreviewScreen(Screen.UnlockInput(UnlockMethod.FREE))

@Preview(name = "5. 전화", device = "spec:width=384dp,height=832dp,dpi=500", showSystemUi = true)
@Composable
private fun DialerPreview() = PreviewScreen(Screen.Dialer("01012345678"))

@Preview(name = "7. 1분 기다리기", device = "spec:width=384dp,height=832dp,dpi=500", showSystemUi = true)
@Composable
private fun WaitPreview() = PreviewScreen(Screen.UnlockWait(30, "회사 메일 확인해야 해요"))

@Preview(name = "6. 연락처", device = "spec:width=384dp,height=832dp,dpi=500", showSystemUi = true)
@Composable
private fun ContactsPreview() = PreviewScreen(Screen.Contacts(selected = 5))
