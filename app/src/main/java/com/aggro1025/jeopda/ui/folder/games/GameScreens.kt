package com.aggro1025.jeopda.ui.folder.games

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.aggro1025.jeopda.ui.Scr
import com.aggro1025.jeopda.ui.folder.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.min

private val boardCream = Color(0xFFEAD3A5)
private val boardInk = Color(0xFF263248)
private val focusGold = Color(0xFFFFCB67)
private val arcadeBg = Color(0xFF152A35)
private val arcadeGrid = Color(0xFF29454D)

private const val BLOCKS_CHALLENGE_SECONDS = 120
private const val NANOS_PER_SECOND = 1_000_000_000L
private val gameChoices = GameKind.entries.map { it to false } + (GameKind.BLOCKS to true)
private val Screen.PlayGame.hubIndex: Int get() = if (timed) gameChoices.lastIndex else game.ordinal
private val Screen.PlayGame.gameTitle: String get() = if (timed) "블록 2분 도전" else game.title

@Composable
internal fun GameHub(screen: Screen.Games, onScreen: (Screen) -> Unit, router: KeyRouter) {
    val context = LocalContext.current
    val selected = screen.selected.coerceIn(gameChoices.indices)
    fun gameAt(index: Int, difficulty: GameDifficulty = screen.difficulty): Screen.PlayGame {
        val (game, timed) = gameChoices[index]
        return Screen.PlayGame(screen.returnSlot, game, difficulty, timed = timed)
    }
    fun choose(index: Int) = onScreen(gameAt(index))
    val savedGames = remember(context, screen.returnSlot) {
        buildMap {
            for (difficulty in GameDifficulty.entries) {
                for (index in gameChoices.indices) {
                    val play = gameAt(index, difficulty)
                    GameSaves.read(context, play)?.let { put(play, it.optLong("savedAt")) }
                }
            }
        }
    }
    val latest = savedGames.maxByOrNull { it.value }?.key
    val details = remember(context, screen.difficulty, savedGames) {
        gameChoices.indices.map { index ->
            val play = gameAt(index)
            if (play in savedGames) "이어하기"
            else {
                val key = when (play.game) {
                    GameKind.GOMOKU, GameKind.CHESS -> "wins"
                    GameKind.SUDOKU -> "time"
                    else -> if (play.timed) "timed_score" else "score"
                }
                val record = GameRecords.best(context, GameRecords.key(play.game, play.difficulty, key))
                when {
                    record == null -> if (play.timed) "2분 동안 최고점 도전" else play.game.description
                    key == "wins" -> "컴퓨터전 ${record}승"
                    key == "time" -> "최단 ${clock(record)}"
                    else -> "최고 ${record}점"
                }
            }
        }
    }
    fun level(direction: Int) = onScreen(screen.copy(difficulty = GameDifficulty.entries[Math.floorMod(screen.difficulty.ordinal + direction, 3)]))
    var soundOpen by remember { mutableStateOf(false) }
    val soundPanel = rememberGameSoundPanel()
    val onKey: (FolderKey) -> Unit = { k ->
        if (soundOpen) {
            if (k == FolderKey.SOFT_RIGHT || k == FolderKey.END) soundOpen = false else soundPanel.key(k)
        } else when {
            k == FolderKey.STAR -> soundOpen = true
            k == FolderKey.SOFT_RIGHT || k == FolderKey.END -> onScreen(Screen.Menu(screen.returnSlot))
            k == FolderKey.OK || k == FolderKey.SOFT_LEFT -> choose(selected)
            k == FolderKey.LEFT -> level(-1)
            k == FolderKey.RIGHT -> level(1)
            k == FolderKey.HASH && latest != null -> onScreen(latest)
            k == FolderKey.UP -> onScreen(screen.copy(selected = Math.floorMod(selected - 1, gameChoices.size)))
            k == FolderKey.DOWN -> onScreen(screen.copy(selected = (selected + 1) % gameChoices.size))
            k.digit in 1..gameChoices.size -> choose(k.digit!! - 1)
        }
    }
    BindKeys(router, onKey)
    FolderPhone("미니게임", if (soundOpen) SoftLabels("바꾸기", "바꾸기", "닫기") else SoftLabels("시작", "선택", "뒤로"), onKey) {
        Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 2.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                GameDifficulty.entries.forEach { level ->
                    Text(level.label, style = scrText(13.sp, weight = if (screen.difficulty == level) FontWeight.Bold else FontWeight.Normal),
                        modifier = Modifier.weight(1f).padding(2.dp).clip(RoundedCornerShape(9.dp))
                            .folderChoiceBackground(9.dp, screen.difficulty == level)
                            .clickable { onScreen(screen.copy(difficulty = level)) }.touchHeight(44.dp), textAlign = TextAlign.Center)
                }
                // 소리·진동 설정 (* 키로도 연다)
                Text("* 소리", style = scrText(13.sp, Scr.accent, FontWeight.Bold), maxLines = 1, textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f).padding(2.dp).clip(RoundedCornerShape(9.dp)).folderChoiceBackground(9.dp, false)
                        .clickable(role = Role.Button) { soundOpen = true }.touchHeight(44.dp))
            }
            if (latest != null) {
                Text(
                    "# 이어하기 · ${latest.gameTitle} · ${latest.difficulty.label}",
                    style = scrText(12.sp, Scr.accent, FontWeight.Bold),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp))
                        .folderChoiceBackground(6.dp, false).clickable { onScreen(latest) }.touchHeight(44.dp),
                )
            }
            // Both a numeric shortcut and a touch target remain available for each card.
            gameChoices.chunked(2).forEachIndexed { row, pair ->
                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    pair.forEachIndexed { col, (game, timed) ->
                        val index = row * 2 + col
                        Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(10.dp))
                            .folderChoiceBackground(10.dp, index == selected).clickable { choose(index) }.padding(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Text(game.symbol, style = scrText(23.sp, if (index == selected) Scr.text else Scr.accent, FontWeight.Bold))
                            Text("${index + 1}  ${if (timed) "블록 2분 도전" else game.title}", style = scrText(14.sp, weight = FontWeight.Bold), maxLines = 1)
                            Text(details[index], style = scrText(10.sp, if (index == selected) Scr.text else Scr.dim), maxLines = 1)
                        }
                    }
                }
            }
        }
        if (soundOpen) GameSoundSettings(soundPanel) { soundOpen = false }
        }
    }
}

/** 게임 중 일시정지 창이 열려 있는지. 열려 있으면 타이머·컴퓨터 차례·움직임이 모두 멈춘다 */
private val LocalGamePause = compositionLocalOf<MutableState<Boolean>> { mutableStateOf(false) }
private val LocalGameSave = compositionLocalOf<JSONObject?> { null }

@Composable
internal fun PlayGameScreen(screen: Screen.PlayGame, onScreen: (Screen) -> Unit, router: KeyRouter) {
    val context = LocalContext.current
    val restored = remember(context, screen) { GameSaves.read(context, screen) }
    val pause = remember(screen) { mutableStateOf(restored != null) }
    CompositionLocalProvider(LocalGamePause provides pause, LocalGameSave provides restored) { key(screen) {
        when (screen.game) {
            GameKind.GOMOKU -> GomokuGame(screen, onScreen, router)
            GameKind.CHESS -> ChessGame(screen, onScreen, router)
            GameKind.SNAKE -> SnakeGame(screen, onScreen, router)
            GameKind.SUDOKU -> SudokuGame(screen, onScreen, router)
            GameKind.BLOCKS -> BlocksGame(screen, onScreen, router)
        }
    } }
}

private val pauseChoices = listOf("계속하기", "다시 시작", "게임 목록으로", "소리·진동")

@Composable
private fun GameFrame(screen: Screen.PlayGame, onScreen: (Screen) -> Unit, router: KeyRouter,
                      center: String, onGameKey: (FolderKey) -> Unit, finished: Boolean,
                      saveProgress: () -> JSONObject?, saveOnPause: Boolean = false,
                      content: @Composable ColumnScope.() -> Unit) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val pause = LocalGamePause.current
    val latestProgress by rememberUpdatedState(saveProgress)
    val gameFinished by rememberUpdatedState(finished)
    val restored = LocalGameSave.current != null
    var saved by remember { mutableStateOf<Boolean?>(true.takeIf { restored }) }
    var choice by remember { mutableIntStateOf(0) }
    var soundOpen by remember { mutableStateOf(false) }
    val soundPanel = rememberGameSoundPanel()

    // saveProgress가 null이면 아직 한 수도 안 둔 판: 저장하지 않아서 빈 판에 "이어하기"가 뜨지 않게 한다
    fun save() {
        if (gameFinished) return
        latestProgress()?.let { saved = GameSaves.write(context, screen, it) }
    }
    fun restart() {
        GameSaves.clear(context, screen)
        onScreen(screen.copy(round = screen.round + 1))
    }
    fun choose(index: Int) {
        when (index) {
            0 -> pause.value = false
            1 -> restart()
            3 -> soundOpen = true
            else -> {
                save()
                onScreen(Screen.Games(screen.returnSlot, screen.hubIndex, screen.difficulty))
            }
        }
    }

    LaunchedEffect(finished) { if (finished) GameSaves.clear(context, screen) }
    LaunchedEffect(saveOnPause) { if (saveOnPause) save() }
    DisposableEffect(lifecycle, screen) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_PAUSE) save() }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    val onKey: (FolderKey) -> Unit = { key ->
        if (pause.value && soundOpen) {
            if (key == FolderKey.SOFT_RIGHT || key == FolderKey.END) soundOpen = false else soundPanel.key(key)
        } else if (pause.value) when {
            key == FolderKey.SOFT_RIGHT || key == FolderKey.END -> pause.value = false
            key == FolderKey.UP -> choice = Math.floorMod(choice - 1, pauseChoices.size)
            key == FolderKey.DOWN -> choice = (choice + 1) % pauseChoices.size
            key == FolderKey.OK || key == FolderKey.SOFT_LEFT -> choose(choice)
            key.digit in 1..pauseChoices.size -> choose(key.digit!! - 1)
        } else when (key) {
            // 뒤로: 바로 나가지 않고 일시정지 창을 연다
            FolderKey.SOFT_RIGHT, FolderKey.END -> { choice = 0; pause.value = true; save() }
            FolderKey.SOFT_LEFT -> restart()
            else -> onGameKey(key)
        }
    }
    BindKeys(router, onKey)
    LaunchedEffect(pause.value) { if (!pause.value) soundOpen = false }
    val labels = when {
        pause.value && soundOpen -> SoftLabels("바꾸기", "바꾸기", "닫기")
        pause.value -> SoftLabels("선택", "선택", "계속")
        else -> SoftLabels("다시", center, "뒤로")
    }
    // 게임 중에는 숫자 키패드를 가려서 게임판과 버튼을 크게 쓴다 (숫자 기능은 모두 화면 버튼·터치로도 된다)
    FolderPhone("${screen.gameTitle} · ${screen.difficulty.label}", labels, onKey, numberKeys = false) {
        Box(Modifier.fillMaxSize()) {
            // 판·상태·버튼을 한 덩어리로 가운데에 모은다 (정사각형 판은 너비에 막혀서 위아래에 빈 띠가 생기지 않게)
            Column(Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 3.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically), content = content)
            if (pause.value) {
                // 테마의 화면 바탕색을 그대로 써서 어느 테마에서나 글자가 읽히게 한다 (밝은 테마에서 어두운 막을 쓰면 글자가 묻힌다)
                Box(Modifier.matchParentSize().clip(RoundedCornerShape(8.dp))
                    .background(Brush.verticalGradient(listOf(Scr.wallTop.copy(alpha = .97f), Scr.wallBottom.copy(alpha = .97f))))
                    .clickable { }, contentAlignment = Alignment.Center) {
                    Column(Modifier.fillMaxWidth(.78f), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("일시정지", style = scrText(20.sp, weight = FontWeight.Bold))
                        val status = when {
                            finished -> "게임 종료"
                            saved == true -> "기기에 저장됨"
                            saved == false -> "저장하지 못했어요"
                            else -> "${screen.game.title} · ${screen.difficulty.label}"
                        }
                        Text(status, style = scrText(13.sp, if (saved == false) Scr.warn else Scr.dim))
                        pauseChoices.forEachIndexed { i, label ->
                            Text("${i + 1}  $label", style = scrText(15.sp, weight = FontWeight.Bold), textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).folderChoiceBackground(10.dp, i == choice)
                                    .clickable { choose(i) }.touchHeight(48.dp))
                        }
                    }
                }
                if (soundOpen) GameSoundSettings(soundPanel) { soundOpen = false }
            }
        }
    }
}

/**
 * 미니게임 소리·진동 설정 (게임 목록의 "* 소리", 일시정지 창의 "4 소리·진동").
 * 1 효과음 켬/끔 · 2 음량(10% 단위, 좌우키/−+) · 3 진동 켬/끔. 바꿀 때마다 바로 들려주고 느끼게 한다.
 */
private class GameSoundPanel(context: android.content.Context, private val fx: GameFeedback) {
    private val app = context.applicationContext
    var sound by mutableStateOf(GameFeedbackPrefs.sound(app))
    var volume by mutableIntStateOf(GameFeedbackPrefs.volume(app))
    var vibration by mutableStateOf(GameFeedbackPrefs.vibration(app))
    var row by mutableIntStateOf(0)

    fun toggleSound() {
        row = 0
        sound = !sound
        GameFeedbackPrefs.setSound(app, sound)
        if (sound) fx.play(GameSound.POINT, haptic = false)
    }
    fun changeVolume(step: Int, wrap: Boolean = false) {
        row = 1
        val next = volume + step * 10
        volume = if (wrap && next > 100) 10 else next.coerceIn(0, 100)
        GameFeedbackPrefs.setVolume(app, volume)
        fx.play(GameSound.POINT, haptic = false)
    }
    fun toggleVibration() {
        row = 2
        vibration = !vibration
        GameFeedbackPrefs.setVibration(app, vibration)
        if (vibration) fx.play(GameSound.WIN, audio = false)
    }
    fun activate(index: Int) = when (index) { 0 -> toggleSound(); 1 -> changeVolume(1, wrap = true); else -> toggleVibration() }
    /** 설정 창이 열려 있을 때의 키. 닫기(뒤로·종료)는 부르는 쪽에서 처리한다 */
    fun key(key: FolderKey) {
        when {
            key == FolderKey.UP -> row = Math.floorMod(row - 1, 3)
            key == FolderKey.DOWN -> row = (row + 1) % 3
            key == FolderKey.LEFT && row == 1 -> changeVolume(-1)
            key == FolderKey.RIGHT && row == 1 -> changeVolume(1)
            key == FolderKey.LEFT || key == FolderKey.RIGHT -> activate(row)
            key == FolderKey.OK || key == FolderKey.SOFT_LEFT -> activate(row)
            key.digit in 1..3 -> activate(key.digit!! - 1)
        }
    }
}

@Composable
private fun rememberGameSoundPanel(): GameSoundPanel {
    val context = LocalContext.current
    val fx = rememberGameFeedback()
    return remember(context, fx) { GameSoundPanel(context, fx) }
}

/** 화면 위를 덮는 설정 창 (일시정지 창과 같은 바탕: 테마의 화면색) */
@Composable
private fun GameSoundSettings(panel: GameSoundPanel, onClose: () -> Unit) {
    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp))
        .background(Brush.verticalGradient(listOf(Scr.wallTop, Scr.wallBottom))) // 불투명: 일시정지 창 위에 열려도 뒤 글자가 비치지 않게
        .clickable { }.testTag("game_sound_settings"), contentAlignment = Alignment.Center) {
        Column(Modifier.fillMaxWidth(.84f), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("소리·진동", style = scrText(20.sp, weight = FontWeight.Bold))
            Text("미니게임에만 적용돼요", style = scrText(13.sp, Scr.dim))
            SoundSettingRow("1  효과음", if (panel.sound) "켬" else "끔", panel.row == 0) { panel.toggleSound() }
            // 음량: − / 칸 막대 / + (효과음을 끄면 흐리게)
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).folderChoiceBackground(10.dp, panel.row == 1).touchHeight(48.dp),
                verticalAlignment = Alignment.CenterVertically) {
                val tone = if (panel.sound) Scr.text else Scr.dim
                Text("−", style = scrText(20.sp, tone, FontWeight.Bold), textAlign = TextAlign.Center,
                    modifier = Modifier.width(48.dp).clickable(role = Role.Button) { panel.changeVolume(-1) }.touchHeight(48.dp)
                        .semantics { contentDescription = "음량 줄이기" })
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("2  음량 ${panel.volume}%", style = scrText(15.sp, tone, FontWeight.Bold), maxLines = 1)
                    Row(Modifier.padding(top = 3.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        repeat(10) { i ->
                            Box(Modifier.size(width = 9.dp, height = 5.dp).clip(RoundedCornerShape(2.dp))
                                .background(if (i < panel.volume / 10) tone else tone.copy(alpha = .22f)))
                        }
                    }
                }
                Text("+", style = scrText(20.sp, tone, FontWeight.Bold), textAlign = TextAlign.Center,
                    modifier = Modifier.width(48.dp).clickable(role = Role.Button) { panel.changeVolume(1) }.touchHeight(48.dp)
                        .semantics { contentDescription = "음량 키우기" })
            }
            SoundSettingRow("3  진동", if (panel.vibration) "켬" else "끔", panel.row == 2) { panel.toggleVibration() }
            Text("닫기", style = scrText(14.sp, Scr.dim, FontWeight.Bold), textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button, onClick = onClose).touchHeight(44.dp))
        }
    }
}

@Composable
private fun SoundSettingRow(label: String, value: String, selected: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).folderChoiceBackground(10.dp, selected)
        .clickable(role = Role.Switch, onClick = onClick).touchHeight(48.dp).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = scrText(15.sp, weight = FontWeight.Bold), modifier = Modifier.weight(1f), maxLines = 1)
        Text(value, style = scrText(15.sp, if (value == "켬") Scr.accent else Scr.dim, FontWeight.Bold))
    }
}

@Composable
private fun GameStatus(text: String) = Text(text, style = scrText(16.sp, weight = FontWeight.Bold), textAlign = TextAlign.Center,
    modifier = Modifier.fillMaxWidth(), maxLines = 2)

@Composable
private fun GameHint(text: String) = Text(text, style = scrText(13.sp, Scr.dim), textAlign = TextAlign.Center,
    modifier = Modifier.fillMaxWidth(), maxLines = 2)

/** 손가락으로 누르기 쉬운 최소 높이를 주고 글자는 가운데에 (배경·터치 영역은 이 높이 전체) */
private fun Modifier.touchHeight(min: Dp): Modifier = heightIn(min = min).wrapContentHeight(Alignment.CenterVertically)

private fun moveCursor(point: Cell, key: FolderKey, width: Int, height: Int = width): Cell = when (key) {
    FolderKey.UP -> point.copy(y = (point.y - 1).coerceAtLeast(0))
    FolderKey.DOWN -> point.copy(y = (point.y + 1).coerceAtMost(height - 1))
    FolderKey.LEFT -> point.copy(x = (point.x - 1).coerceAtLeast(0))
    FolderKey.RIGHT -> point.copy(x = (point.x + 1).coerceAtMost(width - 1))
    else -> point
}

@Composable
private fun GridBoard(columns: Int, rows: Int, modifier: Modifier, onTap: (Cell) -> Unit,
                      description: String = "게임판", draw: DrawScope.(Float) -> Unit) {
    val tap by rememberUpdatedState(onTap)
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val cell = min(maxWidth.value / columns, maxHeight.value / rows).dp
        Canvas(Modifier.size(cell * columns, cell * rows).clip(RoundedCornerShape(5.dp)).testTag("mini_game_board")
            .semantics { contentDescription = description }
            .pointerInput(columns, rows) { detectTapGestures { p ->
                val point = Cell((p.x / (size.width.toFloat() / columns)).toInt().coerceIn(0, columns - 1),
                    (p.y / (size.height.toFloat() / rows)).toInt().coerceIn(0, rows - 1))
                tap(point)
            } }) { draw(size.width / columns) }
    }
}

private fun DrawScope.focus(p: Cell, size: Float, color: Color = focusGold) = drawRect(color,
    Offset(p.x * size + 1f, p.y * size + 1f), Size(size - 2f, size - 2f), style = Stroke(2.dp.toPx()))

private fun DrawScope.cellText(text: String, p: Cell, side: Float, color: Color, size: Float, bold: Boolean = false, outline: Color? = null) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color.toArgb(); textAlign = Paint.Align.CENTER; textSize = side * size
        typeface = if (bold) Typeface.create(Typeface.DEFAULT, Typeface.BOLD) else Typeface.DEFAULT
    }
    val x = (p.x + .5f) * side
    val y = (p.y + .5f) * side - (paint.ascent() + paint.descent()) / 2f
    if (outline != null) {
        paint.style = Paint.Style.STROKE; paint.strokeWidth = side * .045f; paint.color = outline.toArgb()
        drawContext.canvas.nativeCanvas.drawText(text, x, y, paint)
        paint.style = Paint.Style.FILL; paint.color = color.toArgb()
    }
    drawContext.canvas.nativeCanvas.drawText(text, x, y, paint)
}

private fun clock(seconds: Int) = "%d:%02d".format(seconds / 60, seconds % 60)

/** 게임판 위 글자 (가운데 정렬, [y]는 글자 세로 가운데) */
private fun DrawScope.label(text: String, x: Float, y: Float, sizePx: Float, color: Color, bold: Boolean = true) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color.toArgb(); textAlign = Paint.Align.CENTER; textSize = sizePx
        typeface = if (bold) Typeface.create(Typeface.DEFAULT, Typeface.BOLD) else Typeface.DEFAULT
    }
    drawContext.canvas.nativeCanvas.drawText(text, x, y - (paint.ascent() + paint.descent()) / 2f, paint)
}

/** 게임이 끝났을 때 결과와 기록 */
@Composable
private fun ResultBanner(title: String, detail: String) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).folderChoiceBackground(8.dp, true).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, style = scrText(17.sp, weight = FontWeight.Bold), textAlign = TextAlign.Center, maxLines = 1)
        Text(detail, style = scrText(13.sp), textAlign = TextAlign.Center, maxLines = 1)
    }
}

/** 끝났을 때 한 번 기록을 남긴다. 반환: (기록, 이번에 새 기록인지) */
@Composable
private fun rememberBest(key: String, finished: Boolean, value: Int, higherIsBetter: Boolean = true): Pair<Int?, Boolean> {
    val context = LocalContext.current
    var best by remember(key) { mutableStateOf(GameRecords.best(context, key)) }
    var isNew by remember(key) { mutableStateOf(false) }
    LaunchedEffect(finished) {
        if (finished) {
            isNew = GameRecords.submit(context, key, value, higherIsBetter)
            best = GameRecords.best(context, key)
        }
    }
    return best to isNew
}

/** 이긴 횟수: 이긴 순간 한 번 늘린다 */
@Composable
private fun rememberWins(key: String, won: Boolean): Int {
    val context = LocalContext.current
    var wins by remember(key) { mutableIntStateOf(GameRecords.best(context, key) ?: 0) }
    LaunchedEffect(won) { if (won) wins = GameRecords.increment(context, key) }
    return wins
}

/** 오목 대국 방식 */
private enum class GomokuMode { BLACK, WHITE, SOLO }

@Composable
private fun PlayModeButtons(
    solo: Boolean,
    onModeSelected: (Boolean) -> Unit,
    extra: @Composable RowScope.() -> Unit = {},
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        PlayModeButton("혼자 하기", solo, { onModeSelected(true) }, Modifier.weight(1f))
        PlayModeButton("컴퓨터랑 하기", !solo, { onModeSelected(false) }, Modifier.weight(1f))
        extra()
    }
}

@Composable
private fun PlayModeButton(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Text(
        label,
        style = scrText(14.sp, weight = if (selected) FontWeight.Bold else FontWeight.Normal),
        textAlign = TextAlign.Center,
        maxLines = 1,
        modifier = modifier.clip(RoundedCornerShape(6.dp))
            .folderChoiceBackground(6.dp, selected)
            .then(if (selected) Modifier.border(1.dp, Scr.accent, RoundedCornerShape(6.dp)) else Modifier)
            .selectable(selected = selected, role = Role.Button, onClick = onClick)
            .touchHeight(48.dp).padding(horizontal = 6.dp),
    )
}

@Composable
private fun GomokuGame(screen: Screen.PlayGame, onScreen: (Screen) -> Unit, router: KeyRouter) {
    val n = GomokuRules.SIZE
    val renju = screen.difficulty != GameDifficulty.EASY
    val saved = LocalGameSave.current
    var board by remember { mutableStateOf(saved?.let { readGameData { it.gameBoard("board", n * n, 0..2) } } ?: IntArray(n * n)) }
    var cursor by remember { mutableStateOf(saved?.let { readGameData { it.gameCell("cursor", n) } } ?: Cell(7, 7)) }
    var last by remember { mutableStateOf(saved?.let { readGameData { it.gameCell("last", n) } }) }
    val count = remember { board.count { it != 0 } }
    var turn by remember { mutableIntStateOf(if (count % 2 == 0) 1 else 2) }
    var mode by remember { mutableStateOf(GomokuMode.entries.getOrNull(saved?.optInt("mode") ?: 0) ?: GomokuMode.BLACK) }
    var computerMatchMode by remember {
        mutableStateOf(if (saved?.optInt("computerMode") == GomokuMode.WHITE.ordinal) GomokuMode.WHITE else GomokuMode.BLACK)
    }
    var started by remember { mutableStateOf(count > 0 || saved?.optBoolean("started") == true) }
    var result by remember { mutableStateOf<String?>(null) }
    var line by remember { mutableStateOf<List<Cell>?>(null) }
    var moves by remember { mutableIntStateOf(count) }
    var notice by remember { mutableStateOf<String?>(null) }
    val drop = remember { Animatable(1f) }
    val solo = mode == GomokuMode.SOLO
    val player = when (mode) { GomokuMode.BLACK -> 1; GomokuMode.WHITE -> 2; GomokuMode.SOLO -> turn }
    val computer = if (solo) 0 else 3 - player
    val myTurn = turn != computer
    val banned = remember(board, mode, turn) {
        if (renju && myTurn && turn == 1) (0 until n * n).filter { board[it] == 0 && GomokuRules.forbidden(board, Cell(it % n, it / n)) }
        else emptyList()
    }
    fun outcome(winner: Int): String = if (solo) {
        if (winner == 1) "흑 승리!" else "백 승리!"
    } else if (winner == computer) "컴퓨터 승리" else "이겼어요!"
    // 터치로 겨냥한 자리 (흐린 돌이 진하게 보이고, 같은 자리를 한 번 더 누르면 놓인다)
    var aimed by remember { mutableStateOf(false) }
    val fx = rememberGameFeedback()
    fun place(p: Cell, color: Int) {
        if (board[p.index(n)] != 0 || result != null || color != turn) return
        aimed = false
        if (color == 1 && renju && GomokuRules.forbidden(board, p)) { notice = "흑은 3-3 자리에 둘 수 없어요"; fx.play(GameSound.ERROR); return }
        started = true
        fx.play(GameSound.PLACE)
        board = board.copyOf().also { it[p.index(n)] = color }
        last = p
        moves++
        notice = null
        val win = GomokuRules.winningLine(board, p, color)
        line = win
        result = when {
            win != null -> outcome(color)
            board.none { it == 0 } -> "무승부"
            renju && color == 2 && board.indices.none { i ->
                board[i] == 0 && !GomokuRules.forbidden(board, Cell(i % n, i / n))
            } -> outcome(2)
            else -> null
        }
        turn = 3 - color
    }
    // 입력 순간의 차례를 직접 읽는다 (그릴 때 계산한 값을 붙잡지 않게)
    fun humanTurn(): Boolean = mode == GomokuMode.SOLO || turn == (if (mode == GomokuMode.BLACK) 1 else 2)
    fun startOrPlace(p: Cell) {
        if (!started && mode == GomokuMode.WHITE) started = true
        else if (humanTurn()) place(p, turn)
    }
    // 판 터치: 칸이 작아서 잘못 놓지 않게 두 번 눌러 놓는다. 첫 터치는 겨냥, 같은 자리를 한 번 더 누르면 놓기 (중앙키는 바로 놓기)
    fun tapBoard(p: Cell) {
        if (!started && mode == GomokuMode.WHITE) { cursor = p; started = true; return }
        if (aimed && cursor == p) { startOrPlace(p); return }
        cursor = p
        aimed = humanTurn() && result == null && board[p.index(n)] == 0
        if (aimed) fx.play(GameSound.AIM)
    }
    // The player confirms the mode before the computer is allowed to make its opening move.
    fun selectMode(next: GomokuMode) {
        if (started || result != null) return
        mode = next
        if (next != GomokuMode.SOLO) computerMatchMode = next
    }
    val wins = rememberWins(GameRecords.key(screen.game, screen.difficulty, "wins"), !solo && result == "이겼어요!")
    val active = activeScreen()
    LaunchedEffect(board, turn, result, active, mode, started) {
        if (started && !solo && turn == computer && result == null && active) {
            delay(if (moves == 0) 400 else 250)
            val current = board
            val move = withContext(Dispatchers.Default) { GomokuRules.computerMove(current, screen.difficulty, me = computer, renju = renju) }
            move?.let { place(it, computer) }
        }
    }
    LaunchedEffect(last) { if (last != null) { drop.snapTo(0f); drop.animateTo(1f, tween(170)) } }
    OnChange(result) { _, now ->
        if (now != null) { delay(180); fx.play(when { now == "무승부" -> GameSound.DRAW; !solo && now == "컴퓨터 승리" -> GameSound.LOSE; else -> GameSound.WIN }) }
    }
    LaunchedEffect(notice) { if (notice != null) { delay(1600); notice = null } }
    val stoneName = if (turn == 1) "흑돌" else "백돌"
    GameFrame(screen, onScreen, router, if (!started && mode == GomokuMode.WHITE) "시작" else "놓기", { key ->
        val moved = moveCursor(cursor, key, n)
        if (moved != cursor) { cursor = moved; aimed = false }
        when (key) {
            FolderKey.OK -> startOrPlace(cursor)
            FolderKey.HASH -> selectMode(GomokuMode.entries[(mode.ordinal + 1) % GomokuMode.entries.size])
            else -> Unit
        }
    }, finished = result != null, saveProgress = {
        if (board.none { it != 0 }) null else gameData(
            "board" to board.toGameData(), "cursor" to cursor.toGameData(), "last" to last?.toGameData(),
            "mode" to mode.ordinal, "computerMode" to computerMatchMode.ordinal, "started" to started,
        )
    }) {
        GameStatus(result ?: notice ?: when {
            !started && mode == GomokuMode.WHITE -> "컴퓨터 선공 · 중앙키/판 터치로 시작"
            solo -> "$stoneName 차례 · 혼자 두기 · ${moves}수"
            myTurn -> "내 차례 · $stoneName · ${moves}수"
            else -> "컴퓨터 생각 중… · ${moves}수"
        })
        GridBoard(n, n, Modifier.weight(1f, fill = false).fillMaxWidth(), { p -> tapBoard(p) },
            "오목판, 흑돌 ${board.count { it == 1 }}개, 백돌 ${board.count { it == 2 }}개") { s ->
            fun at(p: Cell) = Offset((p.x + .5f) * s, (p.y + .5f) * s)
            drawRect(boardCream)
            repeat(7) { i -> // 나뭇결
                val y = size.height * (i + .5f) / 7f
                drawLine(Color(0x12A0703A), Offset(0f, y), Offset(size.width, y + s * .6f), s * .5f)
            }
            repeat(n) { i ->
                val v = (i + .5f) * s
                drawLine(boardInk.copy(alpha = .70f), Offset(s / 2, v), Offset((n - .5f) * s, v), 1.dp.toPx())
                drawLine(boardInk.copy(alpha = .70f), Offset(v, s / 2), Offset(v, (n - .5f) * s), 1.dp.toPx())
            }
            GomokuRules.starPoints.forEach { drawCircle(boardInk.copy(alpha = .75f), s * .1f, at(it)) }
            banned.forEach { i ->
                val c = at(Cell(i % n, i / n)); val k = s * .2f
                drawLine(Color(0xAAB72D44), c - Offset(k, k), c + Offset(k, k), 1.5.dp.toPx())
                drawLine(Color(0xAAB72D44), c + Offset(-k, k), c + Offset(k, -k), 1.5.dp.toPx())
            }
            // 내 차례에 커서 자리에 놓일 돌을 흐리게 미리 보여 준다
            if (myTurn && result == null && board[cursor.index(n)] == 0) {
                // 터치로 겨냥하면 더 진하게 + 테두리: "여기에 놓을까요?"
                val ghost = if (turn == 1) Color(if (aimed) 0xAA151720 else 0x55151720) else Color(if (aimed) 0xDDFFFFFF else 0x88FFFFFF)
                drawCircle(ghost, s * .40f, at(cursor))
                if (aimed) drawCircle(Color(0xFFB16D20), s * .46f, at(cursor), style = Stroke(1.5.dp.toPx()))
            }
            for (i in board.indices) if (board[i] != 0) {
                val p = Cell(i % n, i / n)
                val c = at(p)
                val r = s * .42f * if (p == last) .55f + .45f * drop.value else 1f
                drawCircle(Color(0x33000000), r, c + Offset(s * .04f, s * .06f))
                val shine = c - Offset(r * .35f, r * .35f)
                if (board[i] == 1) {
                    drawCircle(Brush.radialGradient(listOf(Color(0xFF61677A), Color(0xFF15171D)), shine, r * 1.25f), r, c)
                } else {
                    drawCircle(Brush.radialGradient(listOf(Color.White, Color(0xFFE2D9C4)), shine, r * 1.3f), r, c)
                    drawCircle(boardInk.copy(alpha = .40f), r, c, style = Stroke(1.dp.toPx()))
                }
                if (p == last) drawCircle(if (board[i] == 1) focusGold else Color(0xFFC0392B), s * .11f, c)
            }
            line?.let { cells -> drawLine(Color(0xCCE0533D), at(cells.first()), at(cells.last()), s * .16f, cap = StrokeCap.Round) }
            focus(cursor, s, Color(0xFFB16D20))
        }
        val finished = result
        when {
            finished != null -> ResultBanner(finished, if (solo) "혼자 두기 · ${moves}수 · 다시: 왼쪽 키"
                else "${screen.difficulty.label}에서 이긴 횟수 ${wins}번 · 다시: 왼쪽 키")
            !started -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                // 안내 줄은 늘 자리를 잡아 둔다: 겨냥할 때 글이 새로 생기면 가운데 정렬된 판이 밀려 두 번째 터치가 빗나간다
                GameHint(if (aimed) "같은 자리를 한 번 더 누르면 놓아요 · 중앙키로도 놓기" else "칸을 두 번 눌러 돌을 놓아요")
                PlayModeButtons(solo, { playSolo ->
                selectMode(if (playSolo) GomokuMode.SOLO else computerMatchMode)
            }) {
                if (!solo) {
                    val black = mode == GomokuMode.BLACK
                    Text(
                        if (black) "나는 흑 ↔" else "나는 백 ↔",
                        style = scrText(14.sp),
                        maxLines = 1,
                        modifier = Modifier.clip(RoundedCornerShape(6.dp)).folderChoiceBackground(6.dp, false)
                            .clickable(role = Role.Button) { selectMode(if (black) GomokuMode.WHITE else GomokuMode.BLACK) }
                            .touchHeight(48.dp).padding(horizontal = 10.dp),
                    )
                }
            }
            }
            aimed -> GameHint("같은 자리를 한 번 더 누르면 놓아요 · 중앙키로도 놓기")
            else -> GameHint("두 번 눌러 놓기 · 방향키+중앙키${if (renju && (solo || mode == GomokuMode.BLACK)) " · ✕는 흑 3-3 금지" else ""}")
        }
    }
}

private val chessGlyphs = mapOf(ChessRules.PAWN to "♟", ChessRules.KNIGHT to "♞", ChessRules.BISHOP to "♝",
    ChessRules.ROOK to "♜", ChessRules.QUEEN to "♛", ChessRules.KING to "♚")
private val chessOutline = mapOf(ChessRules.PAWN to "♙", ChessRules.KNIGHT to "♘", ChessRules.BISHOP to "♗",
    ChessRules.ROOK to "♖", ChessRules.QUEEN to "♕")

/** 체스 기물을 칸 사이 어디든 그린다 (움직이는 동안) */
private fun DrawScope.chessPiece(piece: Int, center: Offset, side: Float) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; textSize = side * .82f }
    val y = center.y - (paint.ascent() + paint.descent()) / 2f
    paint.style = Paint.Style.STROKE; paint.strokeWidth = side * .045f
    paint.color = (if (piece > 0) boardInk else Color(0xFFC9D4CD)).toArgb()
    drawContext.canvas.nativeCanvas.drawText(chessGlyphs.getValue(abs(piece)), center.x, y, paint)
    paint.style = Paint.Style.FILL
    paint.color = (if (piece > 0) Color(0xFFFFF7E7) else boardInk).toArgb()
    drawContext.canvas.nativeCanvas.drawText(chessGlyphs.getValue(abs(piece)), center.x, y, paint)
}

@Composable
private fun ChessGame(screen: Screen.PlayGame, onScreen: (Screen) -> Unit, router: KeyRouter) {
    val saved = LocalGameSave.current
    var position by remember {
        mutableStateOf(saved?.let { readGameData { it.getJSONObject("position").chessPosition() } } ?: ChessRules.initial())
    }
    var selected by remember { mutableStateOf(saved?.optInt("selected", -1)?.takeIf { it in 0..63 }) }
    var cursor by remember { mutableStateOf(saved?.let { readGameData { it.gameCell("cursor", 8) } } ?: Cell(4, 6)) }
    var promotion by remember {
        mutableStateOf<List<ChessRules.Move>>(saved?.optJSONArray("promotion")?.let { list ->
            readGameData { List(list.length()) { list.getJSONArray(it).chessMove() } }
        } ?: emptyList())
    }
    var history by remember {
        mutableStateOf<List<String>>(saved?.optJSONArray("history")?.let { list ->
            readGameData { List(list.length()) { list.getString(it) } }
        } ?: listOf(position.key()))
    }
    var record by remember {
        mutableStateOf<List<String>>(saved?.optJSONArray("record")?.let { list ->
            readGameData { List(list.length()) { list.getString(it) } }
        } ?: emptyList())
    }
    var lastMove by remember { mutableStateOf(saved?.optJSONArray("lastMove")?.let { readGameData { it.chessMove() } }) }
    var hint by remember { mutableStateOf(saved?.optJSONArray("hint")?.let { readGameData { it.chessMove() } }) }
    var hints by remember { mutableIntStateOf(saved?.optInt("hints", 3)?.coerceIn(0, 3) ?: 3) }
    var thinkingHint by remember { mutableStateOf(false) }
    var solo by remember { mutableStateOf(saved?.optBoolean("solo") == true) } // 혼자 두기: 한 폰으로 백·흑 모두
    val slide = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    val legal = remember(position) { ChessRules.legalMoves(position) }
    val checkedKing = remember(position) { ChessRules.checkedKing(position) }
    val captured = remember(position) { ChessRules.capturedPieces(position) }
    val result = when {
        legal.isEmpty() -> if (!ChessRules.checked(position)) "스테일메이트 · 무승부"
            else if (solo) (if (position.turn == 1) "체크메이트 · 흑 승리" else "체크메이트 · 백 승리")
            else if (position.turn == 1) "체크메이트 · 컴퓨터 승리" else "체크메이트 · 내 승리"
        position.halfMoves >= 100 || history.count { it == position.key() } >= 3 || ChessRules.insufficient(position) -> "무승부"
        else -> null
    }
    val wins = rememberWins(GameRecords.key(screen.game, screen.difficulty, "wins"), !solo && result == "체크메이트 · 내 승리")
    val myTurn = solo || position.turn == 1
    val fx = rememberGameFeedback()
    fun play(move: ChessRules.Move) {
        val next = ChessRules.apply(position, move)
        val taken = next.whiteLost.size + next.blackLost.size > position.whiteLost.size + position.blackLost.size
        fx.play(if (taken) GameSound.CAPTURE else GameSound.MOVE)
        record = record + ChessRules.notation(position, move)
        position = next
        history = history + position.key()
        lastMove = move
        selected = null
        promotion = emptyList()
        hint = null
    }
    // 터치·키 입력은 화면을 그릴 때 계산한 값이 아니라 그 순간의 판을 직접 읽는다
    // (함수 참조가 처음 판의 둘 수 있는 수 목록을 붙잡고 있으면 첫 수 이후 기물이 안 움직였다)
    fun ended(now: ChessRules.Position): Boolean = ChessRules.legalMoves(now).isEmpty() || now.halfMoves >= 100 ||
        history.count { it == now.key() } >= 3 || ChessRules.insufficient(now)
    fun pick(p: Cell) {
        cursor = p
        val now = position
        if (!(solo || now.turn == 1) || promotion.isNotEmpty() || ended(now)) return
        val index = p.index(8)
        val choices = ChessRules.legalMoves(now).filter { it.from == selected && it.to == index }
        if (choices.size > 1) promotion = choices
        else if (choices.size == 1) play(choices.first())
        else if (now.board[index] * now.turn > 0) { selected = if (selected == index) null else index; if (selected != null) fx.play(GameSound.AIM) }
        else selected = null
    }
    // 추천 수: 보통 난이도 컴퓨터가 내 편에서 고른 수를 화살표로 보여 준다 (3번)
    val pause = LocalGamePause.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    fun askHint() {
        if (hints <= 0 || thinkingHint || hint != null || !(solo || position.turn == 1) || ended(position)) return
        thinkingHint = true
        val current = position
        scope.launch {
            val move = withContext(Dispatchers.Default) { ChessRules.computerMove(current, GameDifficulty.NORMAL) }
            if (position === current && !pause.value && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) { hint = move; hints-- }
            thinkingHint = false
        }
    }
    val active = activeScreen()
    LaunchedEffect(position, result, active) {
        if (!solo && position.turn == -1 && result == null && active) {
            delay(250)
            val current = position
            withContext(Dispatchers.Default) { ChessRules.computerMove(current, screen.difficulty) }?.let(::play)
        }
    }
    LaunchedEffect(lastMove) { if (lastMove != null) { slide.snapTo(0f); slide.animateTo(1f, tween(200)) } }
    OnChange(result) { _, now ->
        if (now != null) { delay(220); fx.play(when { "무승부" in now -> GameSound.DRAW; "컴퓨터 승리" in now -> GameSound.LOSE; else -> GameSound.WIN }) }
    }
    // 현재 남은 기물 점수 차이 (+면 백이 앞섬). 승격으로 늘어난 기물 가치도 반영한다.
    val lead = ChessRules.materialLead(position)
    GameFrame(screen, onScreen, router, "선택", { key ->
        cursor = moveCursor(cursor, key, 8)
        if (promotion.isNotEmpty() && key.digit in 1..4) play(promotion[key.digit!! - 1])
        else if (key == FolderKey.OK) {
            if (promotion.isNotEmpty()) play(promotion.first()) else pick(cursor)
        } else if (key == FolderKey.STAR) askHint()
        else if (key == FolderKey.HASH && record.isEmpty()) solo = !solo
    }, finished = result != null, saveProgress = {
        if (record.isEmpty()) null else gameData(
            "position" to position.toGameData(), "selected" to selected, "cursor" to cursor.toGameData(),
            "promotion" to JSONArray(promotion.map { it.toGameData() }),
            "history" to JSONArray(history), "record" to JSONArray(record),
            "lastMove" to lastMove?.toGameData(), "hint" to hint?.toGameData(), "hints" to hints, "solo" to solo,
        )
    }) {
        val side = if (position.turn == 1) "백" else "흑"
        GameStatus(result ?: when {
            promotion.isNotEmpty() -> "승격할 기물을 골라요"
            !myTurn -> "컴퓨터 생각 중…"
            checkedKing >= 0 -> if (solo) "체크! $side 왕을 지켜요" else "체크! 왕을 지켜요"
            solo -> "$side 차례 · 혼자 두기"
            else -> "내 차례 · 백색"
        })
        // 기보: 마지막 몇 수만 한 줄로
        // 최근 수만 보여 주되 항상 백의 수(번호)부터 시작해서 "Nf6 2. Nf3"처럼 중간부터 잘리지 않게
        val from = (record.size - 4).coerceAtLeast(0).let { it - it % 2 }
        val recent = record.withIndex().drop(from).joinToString(" ") { (i, text) -> if (i % 2 == 0) "${i / 2 + 1}. $text" else text }
        Text(recent.ifEmpty { "기보가 여기에 적혀요" }, style = scrText(13.sp, Scr.dim), maxLines = 1, modifier = Modifier.fillMaxWidth())
        GridBoard(8, 8, Modifier.weight(1f, fill = false).fillMaxWidth(), { p -> pick(p) }) { s ->
            fun centerOf(i: Int) = Offset((i % 8 + .5f) * s, (i / 8 + .5f) * s)
            val move = lastMove
            val sliding = move != null && slide.value < 1f
            for (i in 0..63) {
                val p = Cell(i % 8, i / 8)
                val corner = Offset(p.x * s, p.y * s)
                drawRect(if ((p.x + p.y) % 2 == 0) Color(0xFFE8D8B4) else Color(0xFF718A86), corner, Size(s, s))
                if (move != null && (i == move.from || i == move.to)) drawRect(Color(0x77F3D35E), corner, Size(s, s))
                if (i == checkedKing) drawCircle(Brush.radialGradient(listOf(Color(0xEEE04B4B), Color(0x00E04B4B)),
                    centerOf(i), s * .62f), s * .62f, centerOf(i))
                if (i == selected) drawRect(Color(0x88F8CB58), corner, Size(s, s))
                if (legal.any { it.from == selected && it.to == i }) {
                    if (position.board[i] != 0) drawCircle(Color(0xAF294F38), s * .44f, centerOf(i), style = Stroke(s * .07f))
                    else drawCircle(Color(0xAF294F38), s * .13f, centerOf(i))
                }
                val piece = position.board[i]
                if (piece != 0 && !(sliding && i == move?.to)) chessPiece(piece, centerOf(i), s)
            }
            if (sliding && move != null) {
                val t = slide.value
                chessPiece(position.board[move.to], centerOf(move.from) + (centerOf(move.to) - centerOf(move.from)) * t, s)
            }
            hint?.let { h ->
                val a = centerOf(h.from); val b = centerOf(h.to)
                val dir = (b - a) / (b - a).getDistance().coerceAtLeast(1f)
                drawLine(Color(0xCC2F8F5B), a, b - dir * (s * .25f), s * .14f, cap = StrokeCap.Round)
                val side = Offset(-dir.y, dir.x)
                val head = Path().apply {
                    moveTo(b.x, b.y)
                    (b - dir * (s * .38f) + side * (s * .2f)).let { lineTo(it.x, it.y) }
                    (b - dir * (s * .38f) - side * (s * .2f)).let { lineTo(it.x, it.y) }
                    close()
                }
                drawPath(head, Color(0xCC2F8F5B))
            }
            // 칸 이름 (a~h, 1~8)
            for (k in 0..7) {
                label("${'a' + k}", (k + .88f) * s, 7.86f * s, s * .2f, boardInk.copy(alpha = .65f))
                label("${8 - k}", .1f * s, (k + .14f) * s, s * .2f, boardInk.copy(alpha = .65f))
            }
            focus(cursor, s, Color(0xFFFFC34A))
        }
        Text((if (solo) "백이 잡음 " else "잡음 ") + captured.second.joinToString("") { chessGlyphs.getValue(it) }.ifEmpty { "-" } +
            (if (solo) " · 흑이 잡음 " else " · 잃음 ") + captured.first.joinToString("") { chessOutline.getValue(it) }.ifEmpty { "-" } +
            if (lead != 0) "  ${if (lead > 0) "+" else ""}$lead" else "", style = scrText(13.sp, Scr.dim), maxLines = 1, modifier = Modifier.fillMaxWidth())
        if (promotion.isNotEmpty()) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            promotion.forEachIndexed { i, move -> Text("${i + 1} ${chessGlyphs.getValue(move.promotion)}", style = scrText(15.sp),
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(5.dp)).folderChoiceBackground(5.dp, true).clickable { play(move) }.touchHeight(48.dp), textAlign = TextAlign.Center) }
        } else if (result != null) ResultBanner(result, if (solo) "혼자 두기 · ${(record.size + 1) / 2}수 · 다시: 왼쪽 키"
            else "${screen.difficulty.label}에서 이긴 횟수 ${wins}번 · 다시: 왼쪽 키")
        else if (record.isEmpty()) PlayModeButtons(solo, { solo = it })
        else Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("기물을 터치하고 이동 칸을 선택하세요", style = scrText(13.sp, Scr.dim), maxLines = 1, modifier = Modifier.weight(1f))
            Text(if (thinkingHint) "찾는 중…" else "힌트 $hints", style = scrText(14.sp, weight = FontWeight.Bold), maxLines = 1,
                modifier = Modifier.clip(RoundedCornerShape(5.dp)).folderChoiceBackground(5.dp, hint != null)
                    .clickable { askHint() }.touchHeight(44.dp).padding(horizontal = 14.dp))
        }
    }
}

/** [index]를 채워서 다 맞게 채워진 줄·칸·상자의 칸들 */
private fun completedUnits(board: IntArray, solution: IntArray, index: Int): Set<Int> {
    val row = index / 9
    val column = index % 9
    val units = listOf(
        (0 until 9).map { row * 9 + it },
        (0 until 9).map { it * 9 + column },
        (0 until 9).map { (row / 3 * 3 + it / 3) * 9 + column / 3 * 3 + it % 3 },
    )
    return units.filter { unit -> unit.all { board[it] == solution[it] } }.flatten().toSet()
}

@Composable
private fun SudokuGame(screen: Screen.PlayGame, onScreen: (Screen) -> Unit, router: KeyRouter) {
    val saved = LocalGameSave.current
    var session by remember {
        mutableStateOf(saved?.let { readGameData {
            SudokuPuzzle(it.gameBoard("clues", 81, 0..9), it.gameBoard("solution", 81, 1..9)) to it.gameBoard("board", 81, 0..9)
        } })
    }
    val emptyBoard = remember { IntArray(81) }
    val puzzle = session?.first
    val board = session?.second ?: emptyBoard
    var cursor by remember { mutableStateOf(saved?.let { readGameData { it.gameCell("cursor", 9) } } ?: Cell(0, 0)) }
    var memos by remember { mutableStateOf(saved?.let { readGameData { it.gameBoard("memos", 81, 0..1022) } } ?: IntArray(81)) }
    var memoMode by remember { mutableStateOf(saved?.optBoolean("memoMode") == true) }
    var mistakes by remember { mutableIntStateOf(saved?.optInt("mistakes")?.coerceIn(0, SudokuRules.MAX_MISTAKES) ?: 0) }
    var hints by remember { mutableIntStateOf(saved?.optInt("hints", SudokuRules.HINTS)?.coerceIn(0, SudokuRules.HINTS) ?: SudokuRules.HINTS) }
    var hinted by remember {
        mutableStateOf<Set<Int>>(saved?.optJSONArray("hinted")?.let { readGameData { it.intList().filter { index -> index in 0..80 }.toSet() } } ?: emptySet())
    }
    var seconds by remember { mutableIntStateOf(saved?.optInt("seconds")?.coerceAtLeast(0) ?: 0) }
    var flash by remember { mutableStateOf(emptySet<Int>()) } // 막 완성한 줄·칸·상자
    LaunchedEffect(Unit) {
        if (session != null) return@LaunchedEffect
        val created = withContext(Dispatchers.Default) { SudokuRules.create(screen.difficulty) }
        session = created to created.clues.copyOf()
        val i = created.clues.indexOf(0).coerceAtLeast(0)
        cursor = Cell(i % 9, i / 9)
    }
    val clues = puzzle?.clues
    val solved = puzzle != null && board.indices.all { board[it] == puzzle.solution[it] }
    val failed = mistakes >= SudokuRules.MAX_MISTAKES
    val active = activeScreen()
    LaunchedEffect(puzzle, solved, failed, active) {
        if (puzzle == null || solved || failed || !active) return@LaunchedEffect
        while (true) { delay(1000); seconds++ }
    }
    LaunchedEffect(flash) { if (flash.isNotEmpty()) { delay(500); flash = emptySet() } }
    val fx = rememberGameFeedback()
    OnChange(solved) { _, now -> if (now) fx.play(GameSound.WIN) }
    OnChange(failed) { _, now -> if (now) { delay(150); fx.play(GameSound.LOSE) } }
    val (bestTime, newBest) = rememberBest(GameRecords.key(screen.game, screen.difficulty, "time"), solved, seconds, higherIsBetter = false)
    fun locked(index: Int) = clues == null || clues[index] != 0 || index in hinted || solved || failed
    fun enter(digit: Int) {
        val index = cursor.index(9)
        val current = session ?: return
        if (locked(index)) return
        if (memoMode && digit != 0) {
            if (current.second[index] == 0) memos = memos.copyOf().also { it[index] = it[index] xor (1 shl digit) }
            return
        }
        if (current.second[index] == digit) return
        val next = current.second.copyOf().also { it[index] = digit }
        session = current.first to next
        if (digit == 0) return
        val right = digit == current.first.solution[index]
        memos = memos.copyOf().also { m ->
            m[index] = 0
            if (right) SudokuRules.peers(index).forEach { m[it] = m[it] and (1 shl digit).inv() }
        }
        if (right) flash = completedUnits(next, current.first.solution, index) else mistakes++
        val done = right && next.indices.all { next[it] == current.first.solution[it] }
        if (!done) fx.play(when { !right -> GameSound.ERROR; flash.isNotEmpty() -> GameSound.CLEAR; else -> GameSound.POINT })
    }
    fun hint() {
        val current = session ?: return
        if (hints <= 0 || solved || failed) return
        val index = SudokuRules.hintCell(current.second, current.first, cursor.index(9)) ?: return
        val next = current.second.copyOf().also { it[index] = current.first.solution[index] }
        session = current.first to next
        memos = memos.copyOf().also { it[index] = 0 }
        hinted = hinted + index
        hints--
        cursor = Cell(index % 9, index / 9)
        flash = completedUnits(next, current.first.solution, index)
    }
    GameFrame(screen, onScreen, router, "지우기", { key ->
        cursor = moveCursor(cursor, key, 9)
        key.digit?.let(::enter)
        when (key) {
            FolderKey.OK -> enter(0)
            FolderKey.STAR -> hint()
            FolderKey.HASH -> memoMode = !memoMode
            else -> Unit
        }
    }, finished = solved || failed, saveProgress = {
        session?.takeIf { (currentPuzzle, currentBoard) ->
            !currentBoard.contentEquals(currentPuzzle.clues) || memos.any { it != 0 } || mistakes > 0 || hinted.isNotEmpty()
        }?.let { (currentPuzzle, currentBoard) ->
            gameData(
                "clues" to currentPuzzle.clues.toGameData(), "solution" to currentPuzzle.solution.toGameData(),
                "board" to currentBoard.toGameData(), "cursor" to cursor.toGameData(), "memos" to memos.toGameData(),
                "memoMode" to memoMode, "mistakes" to mistakes, "hints" to hints,
                "hinted" to JSONArray(hinted), "seconds" to seconds,
            )
        }
    }) {
        GameStatus(when {
            puzzle == null -> "문제 만드는 중…"
            solved -> "완성했어요! · ${clock(seconds)}"
            failed -> "실수 ${SudokuRules.MAX_MISTAKES}번 · 게임 종료"
            else -> "남은 칸 ${board.count { it == 0 }}개 · 실수 $mistakes/${SudokuRules.MAX_MISTAKES} · ${clock(seconds)}"
        })
        GridBoard(9, 9, Modifier.weight(1f, fill = false).fillMaxWidth(), { cursor = it }) { s ->
            drawRect(Color(0xFFF1E9D8))
            val focusValue = board[cursor.index(9)]
            for (i in board.indices) {
                val p = Cell(i % 9, i / 9)
                val corner = Offset(p.x * s, p.y * s)
                val sameBox = p.x / 3 == cursor.x / 3 && p.y / 3 == cursor.y / 3
                if (p.x == cursor.x || p.y == cursor.y || sameBox) drawRect(Color(0xFFE2DAC3), corner, Size(s, s))
                if (focusValue != 0 && board[i] == focusValue) drawRect(Color(0xFFCFE3D6), corner, Size(s, s))
                if (i in flash) drawRect(Color(0xFFFFE7A3), corner, Size(s, s))
                if (p == cursor) drawRect(if (memoMode) Color(0xFFC9DDF2) else Color(0xFFFFDB83), corner, Size(s, s))
                val value = board[i]
                if (value != 0) {
                    val wrong = puzzle != null && value != puzzle.solution[i]
                    val color = when {
                        wrong -> Color(0xFFB72D44)
                        clues?.get(i) != 0 -> boardInk
                        i in hinted -> Color(0xFF7A5AA6)
                        else -> Color(0xFF256C7D)
                    }
                    cellText(value.toString(), p, s, color, .57f, bold = clues?.get(i) != 0)
                } else if (memos[i] != 0) {
                    for (d in 1..9) if (memos[i] and (1 shl d) != 0) {
                        label("$d", corner.x + ((d - 1) % 3 + .5f) * s / 3f, corner.y + ((d - 1) / 3 + .5f) * s / 3f,
                            s * .25f, Color(0xFF5F6F86), bold = false)
                    }
                }
            }
            repeat(10) { i ->
                val w = if (i % 3 == 0) 2.dp.toPx() else 1.dp.toPx()
                drawLine(boardInk, Offset(i * s, 0f), Offset(i * s, 9 * s), w)
                drawLine(boardInk, Offset(0f, i * s), Offset(9 * s, i * s), w)
            }
            focus(cursor, s, if (memoMode) Color(0xFF4F7FB8) else Color(0xFFDA922E))
        }
        // 숫자 버튼: 아래 작은 숫자는 판에 더 넣어야 할 개수
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            (1..9).forEach { d ->
                val left = (9 - board.count { it == d }).coerceAtLeast(0)
                Column(Modifier.weight(1f).clip(RoundedCornerShape(4.dp)).folderChoiceBackground(4.dp, false)
                    .clickable { enter(d) }.heightIn(min = 48.dp).padding(vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text("$d", style = scrText(15.sp, if (left == 0) Scr.dim else Scr.text, FontWeight.Bold))
                    Text(if (left == 0) "✓" else "$left", style = scrText(9.sp, Scr.dim))
                }
            }
        }
        if (solved || failed) {
            ResultBanner(if (solved && newBest) "최고 기록! ${clock(seconds)}" else if (solved) "완성 · ${clock(seconds)}" else "아쉬워요, 다시 도전해요",
                "${screen.difficulty.label} 최고 기록 ${bestTime?.let(::clock) ?: "-"}")
        } else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            listOf("지우기" to { enter(0) }, "메모 ${if (memoMode) "켬" else "끔"}" to { memoMode = !memoMode },
                "힌트 $hints" to { hint() }).forEachIndexed { i, (text, action) ->
                Text(text, style = scrText(14.sp, weight = FontWeight.Bold), textAlign = TextAlign.Center, maxLines = 1,
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(5.dp)).folderChoiceBackground(5.dp, i == 1 && memoMode)
                        .clickable { action() }.touchHeight(44.dp))
            }
        }
    }
}

/** 게임이 움직여도 되는지: 화면이 앞에 있고 일시정지 창이 닫혀 있을 때 */
@Composable
private fun activeScreen(): Boolean = LocalLifecycleOwner.current.lifecycle.currentStateAsState().value.isAtLeast(Lifecycle.State.RESUMED) &&
    !LocalGamePause.current.value

private fun direction(key: FolderKey): Cell? = when (key) {
    FolderKey.UP, FolderKey.D2 -> Cell(0, -1)
    FolderKey.DOWN, FolderKey.D8 -> Cell(0, 1)
    FolderKey.LEFT, FolderKey.D4 -> Cell(-1, 0)
    FolderKey.RIGHT, FolderKey.D6 -> Cell(1, 0)
    else -> null
}

@Composable
private fun ArcadeBoard(columns: Int, rows: Int, modifier: Modifier, onSwipe: (Cell) -> Unit, onTap: () -> Unit, draw: DrawScope.(Float) -> Unit) {
    val swipe by rememberUpdatedState(onSwipe)
    val tap by rememberUpdatedState(onTap)
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val cell = min(maxWidth.value / columns, maxHeight.value / rows).dp
        Canvas(Modifier.size(cell * columns, cell * rows).clip(RoundedCornerShape(6.dp)).testTag("mini_game_board")
            .pointerInput(Unit) { detectTapGestures { tap() } }
            .pointerInput(Unit) {
                var total = Offset.Zero
                detectDragGestures(onDragStart = { total = Offset.Zero }, onDragEnd = {
                    if (total.getDistance() >= 12.dp.toPx()) swipe(if (abs(total.x) > abs(total.y)) Cell(if (total.x > 0) 1 else -1, 0)
                        else Cell(0, if (total.y > 0) 1 else -1))
                }) { change, amount -> change.consume(); total += amount }
            }) {
            drawRect(arcadeBg)
            draw(size.width / columns)
        }
    }
}

/** 칸 단위 좌표(소수 가능)에 둥근 칸 하나 */
private fun DrawScope.arcadeCellAt(x: Float, y: Float, s: Float, color: Color) = drawRoundRect(color,
    Offset(x * s + 1.5f, y * s + 1.5f), Size(s - 3f, s - 3f), androidx.compose.ui.geometry.CornerRadius(s * .14f))

private fun DrawScope.arcadeCell(point: Cell, s: Float, color: Color) = arcadeCellAt(point.x.toFloat(), point.y.toFloat(), s, color)

/** 위는 밝고 아래는 어두운 입체 블록 */
private fun DrawScope.blockCell(point: Cell, s: Float, color: Color) {
    arcadeCell(point, s, color)
    val radius = androidx.compose.ui.geometry.CornerRadius(s * .1f)
    drawRoundRect(Color.White.copy(alpha = .30f), Offset(point.x * s + 3.5f, point.y * s + 3.5f), Size(s - 7f, s * .26f), radius)
    drawRoundRect(Color.Black.copy(alpha = .16f), Offset(point.x * s + 3.5f, point.y * s + s * .70f), Size(s - 7f, s * .22f), radius)
}

private val snakeHead = Color(0xFFC6EBAE)
private val snakeTail = Color(0xFF3E8A78)

@Composable
private fun SnakeGame(screen: Screen.PlayGame, onScreen: (Screen) -> Unit, router: KeyRouter) {
    val saved = LocalGameSave.current
    var state by remember { mutableStateOf(saved?.let { readGameData { it.snakeState() } } ?: SnakeState.start(difficulty = screen.difficulty)) }
    var previous by remember { mutableStateOf(state.body) } // 한 칸 움직이기 전 몸통 (부드럽게 잇기용)
    var requested by remember { mutableStateOf(state.direction) }
    var started by remember { mutableStateOf(saved?.optBoolean("started") == true) }
    var paused by remember { mutableStateOf(!started || saved?.optBoolean("paused") == true) }
    var countdown by remember { mutableIntStateOf(0) }
    var pop by remember { mutableStateOf<Pair<Cell, Int>?>(null) } // 먹은 자리와 점수
    var blink by remember { mutableStateOf(false) }
    val step = remember { Animatable(1f) }
    val active = activeScreen()
    val fx = rememberGameFeedback()
    fun steer(d: Cell) {
        if (d.x != -state.direction.x || d.y != -state.direction.y) requested = d
        if (!state.ended) paused = false
    }
    LaunchedEffect(paused, active, state.ended) {
        if (paused || !active || state.ended) return@LaunchedEffect
        if (!started) {
            try {
                for (c in 3 downTo 1) { countdown = c; fx.play(GameSound.TICK); delay(450) }
                started = true
            } finally { countdown = 0 }
        }
        val base = when (screen.difficulty) { GameDifficulty.EASY -> 260L; GameDifficulty.NORMAL -> 180L; GameDifficulty.HARD -> 125L }
        while (!state.ended) {
            val interval = (base - (state.level - 1) * 14L).coerceAtLeast(70L)
            val before = state
            previous = before.body
            state = before.tick(requested)
            val gained = state.score - before.score
            if (gained > 0) { pop = state.body.first() to gained; fx.play(if (state.level > before.level) GameSound.LEVEL_UP else GameSound.POINT) }
            step.snapTo(0f)
            step.animateTo(1f, tween(interval.toInt(), easing = LinearEasing))
        }
    }
    LaunchedEffect(pop) { if (pop != null) { delay(650); pop = null } }
    LaunchedEffect(state.ended) {
        if (state.ended) { repeat(6) { blink = !blink; delay(150) }; blink = false }
    }
    val (best, newBest) = rememberBest(GameRecords.key(screen.game, screen.difficulty, "score"), state.ended, state.score)
    val newBestNow by rememberUpdatedState(newBest)
    // 끝나면 부딪힌 소리, 최고 기록이면 축하 소리 (기록 저장이 먼저 끝나도록 잠깐 기다린다)
    OnChange(state.ended) { _, now -> if (now) { delay(120); fx.play(if (newBestNow) GameSound.WIN else GameSound.LOSE) } }
    GameFrame(screen, onScreen, router, if (paused) "시작" else "멈춤", { k ->
        direction(k)?.let(::steer)
        if (k == FolderKey.OK || k == FolderKey.D5) paused = !paused
    }, finished = state.ended, saveProgress = {
        if (!started) null else state.toGameData().put("started", started).put("paused", paused)
    }, saveOnPause = started && paused) {
        GameStatus(when {
            state.ended -> "게임 종료 · 점수 ${state.score}"
            else -> "점수 ${state.score} · Lv ${state.level} · 최고 ${best ?: 0}${if (paused && started) " · 일시정지" else ""}"
        })
        ArcadeBoard(SnakeState.WIDTH, SnakeState.HEIGHT, Modifier.weight(1f, fill = false).fillMaxWidth(), ::steer, { paused = !paused }) { s ->
            for (y in 0 until SnakeState.HEIGHT) for (x in 0 until SnakeState.WIDTH) if ((x + y) % 2 == 0) {
                drawRect(Color(0x0EFFFFFF), Offset(x * s, y * s), Size(s, s))
            }
            state.obstacles.forEach { p ->
                arcadeCell(p, s, Color(0xFF566770))
                drawRoundRect(Color(0xFF7F939B), Offset(p.x * s + s * .2f, p.y * s + s * .18f), Size(s * .42f, s * .2f),
                    androidx.compose.ui.geometry.CornerRadius(s * .1f))
            }
            state.food?.let { f ->
                val c = Offset((f.x + .5f) * s, (f.y + .55f) * s)
                drawCircle(Brush.radialGradient(listOf(Color(0xFFFFD39A), Color(0xFFF2894E)), c - Offset(s * .1f, s * .1f), s * .4f), s * .3f, c)
                drawOval(Color(0xFF8FCB7E), Offset(c.x, c.y - s * .42f), Size(s * .22f, s * .12f))
            }
            state.bonus?.let { b ->
                val c = Offset((b.x + .5f) * s, (b.y + .5f) * s)
                val star = Path().apply {
                    for (k in 0 until 10) {
                        val r = if (k % 2 == 0) s * .42f else s * .18f
                        val a = Math.toRadians(-90.0 + k * 36.0)
                        val point = Offset(c.x + (r * kotlin.math.cos(a)).toFloat(), c.y + (r * kotlin.math.sin(a)).toFloat())
                        if (k == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
                    }
                    close()
                }
                drawPath(star, Color(0xFFFFD45C))
                drawArc(Color(0xFFFFD45C), -90f, 360f * state.bonusTicks / SnakeState.BONUS_TICKS, false,
                    Offset(b.x * s - s * .1f, b.y * s - s * .1f), Size(s * 1.2f, s * 1.2f), style = Stroke(1.5.dp.toPx()))
            }
            // 몸통: 이전 칸에서 지금 칸으로 미끄러지듯 그린다
            val t = step.value
            val count = state.body.size
            val alpha = if (blink) .25f else 1f
            fun place(i: Int): Offset {
                val to = state.body[i]
                val from = previous.getOrElse(i) { previous.lastOrNull() ?: to }
                return Offset(from.x + (to.x - from.x) * t, from.y + (to.y - from.y) * t)
            }
            for (i in count - 1 downTo 0) {
                val at = place(i)
                arcadeCellAt(at.x, at.y, s, lerp(snakeHead, snakeTail, if (count <= 1) 0f else i.toFloat() / (count - 1)).copy(alpha = alpha))
            }
            val head = place(0)
            val c = Offset((head.x + .5f) * s, (head.y + .5f) * s)
            val d = Offset(state.direction.x.toFloat(), state.direction.y.toFloat())
            val side = Offset(-d.y, d.x)
            for (sign in listOf(-1f, 1f)) {
                val eye = c + d * (s * .14f) + side * (s * .18f * sign)
                drawCircle(Color.White.copy(alpha = alpha), s * .11f, eye)
                drawCircle(Color(0xFF1C2A30).copy(alpha = alpha), s * .055f, eye + d * (s * .03f))
            }
            pop?.let { (cell, points) ->
                label("+$points", (cell.x + .5f) * s, (cell.y - .4f) * s, s * .75f, if (points > 1) Color(0xFFFFD45C) else Color.White)
            }
            // 멈춰 있을 때는 판을 어둡게 덮어 가운데 글자가 뱀 몸통에 묻히지 않게 한다
            if (countdown > 0 || paused && !state.ended) drawRect(Color.Black.copy(alpha = .42f))
            if (countdown > 0) label("$countdown", size.width / 2f, size.height / 2f, size.width * .3f, Color.White.copy(alpha = .85f))
            else if (paused && !state.ended) label(if (started) "일시정지" else "시작을 눌러요", size.width / 2f, size.height / 2f, s * 1.1f, Color.White.copy(alpha = .9f))
        }
        if (state.ended) ResultBanner(if (newBest) "최고 기록! ${state.score}점" else "게임 종료 · ${state.score}점",
            "${screen.difficulty.label} 최고 ${best ?: state.score}점 · Lv ${state.level} · 다시: 왼쪽 키")
        else GameHint("방향키 또는 스와이프 · 중앙키/터치로 일시정지 · ★ 보너스는 곧 사라져요")
    }
}

private val blockColors = listOf(Color.Transparent, Color(0xFF94D6AF), Color(0xFFF2C16F), Color(0xFF9CB9ED),
    Color(0xFFC0A7DA), Color(0xFFE89593), Color(0xFF75C6C5), Color(0xFFF1D6A2))

/** 다음·보관 칸에 작은 블록 하나 */
@Composable
private fun MiniPiece(title: String, piece: List<Cell>?, color: Color, highlighted: Boolean, onClick: (() -> Unit)? = null) {
    Row(Modifier.clip(RoundedCornerShape(5.dp)).folderChoiceBackground(5.dp, highlighted)
        .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier).heightIn(min = 40.dp).padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = scrText(13.sp, Scr.dim))
        Canvas(Modifier.size(30.dp, 22.dp)) {
            if (piece == null) return@Canvas
            val columns = piece.maxOf { it.x } + 1
            val rows = piece.maxOf { it.y } + 1
            val s = min(size.width / 3f, size.height / 3f)
            val shift = Offset((size.width - columns * s) / 2f, (size.height - rows * s) / 2f)
            piece.forEach { p -> drawRoundRect(color, shift + Offset(p.x * s + 1f, p.y * s + 1f), Size(s - 2f, s - 2f),
                androidx.compose.ui.geometry.CornerRadius(s * .15f)) }
        }
    }
}

@Composable
private fun BlocksGame(screen: Screen.PlayGame, onScreen: (Screen) -> Unit, router: KeyRouter) {
    val saved = LocalGameSave.current
    var state by remember { mutableStateOf(saved?.let { readGameData { it.blocksState() } } ?: BlocksState.start()) }
    var paused by remember { mutableStateOf(saved?.optBoolean("paused", true) ?: true) }
    var started by remember { mutableStateOf(saved?.optBoolean("started") == true) }
    val duration = BLOCKS_CHALLENGE_SECONDS * NANOS_PER_SECOND
    var remaining by remember { mutableLongStateOf(saved?.optLong("remaining", duration)?.coerceIn(1, duration) ?: duration) }
    val secondsLeft by remember { derivedStateOf { ((remaining + NANOS_PER_SECOND - 1) / NANOS_PER_SECOND).toInt() } }
    val finished = state.ended || screen.timed && secondsLeft == 0
    var flashLock by remember { mutableIntStateOf(-1) }
    val flash = state.lastCleared > 0 && flashLock == state.locks
    var levelUp by remember { mutableStateOf(false) }
    var levelHeard by remember { mutableIntStateOf(state.level) } // 레벨 업과 줄 지움이 겹치면 레벨 업 소리만
    var trail by remember { mutableStateOf<Pair<List<Cell>, List<Cell>>?>(null) } // 바로 내리기 전 자리와 떨어진 자리
    val active = activeScreen()
    val fx = rememberGameFeedback()
    fun ended() = state.ended || screen.timed && remaining == 0L
    fun start() {
        if (ended()) return
        started = true
        paused = false
    }
    fun command(d: Cell) {
        if (ended()) return
        start()
        state = when { d.x != 0 -> state.move(d.x); d.y < 0 -> state.rotate(); else -> state.fall() }
    }
    fun hardDrop() {
        if (ended()) return
        trail = state.active to state.ghost
        state = state.drop()
        if (state.lastCleared == 0 || state.ended) fx.play(GameSound.PLACE)
    }
    fun hold() { if (!ended()) { start(); val before = state; state = state.hold(); if (state !== before) fx.play(GameSound.AIM) } }
    LaunchedEffect(paused, active, finished) {
        if (!screen.timed || paused || !active || finished) return@LaunchedEffect
        var previousFrame = withFrameNanos { it }
        while (!ended()) {
            val frame = withFrameNanos { it }
            remaining = (remaining - (frame - previousFrame)).coerceAtLeast(0)
            previousFrame = frame
        }
    }
    LaunchedEffect(paused, active, finished) {
        if (paused || !active || finished) return@LaunchedEffect
        val base = when (screen.difficulty) { GameDifficulty.EASY -> 850.0; GameDifficulty.NORMAL -> 570.0; GameDifficulty.HARD -> 370.0 }
        while (!ended()) {
            delay((base * Math.pow(.86, state.level - 1.0)).toLong().coerceAtLeast(120L))
            if (!ended()) state = state.fall()
        }
    }
    LaunchedEffect(state.locks) {
        if (state.lastCleared > 0) {
            if (state.level == levelHeard) fx.play(GameSound.CLEAR)
            flashLock = state.locks
            delay(280)
            flashLock = -1
        }
    }
    LaunchedEffect(state.level) { if (state.level > 1) { levelUp = true; delay(1300); levelUp = false } }
    OnChange(state.level) { old, now -> levelHeard = now; if (now > old) fx.play(GameSound.LEVEL_UP) }
    // 2분 도전: 마지막 10초는 초마다 똑딱
    OnChange(secondsLeft) { _, now -> if (screen.timed && now in 1..10 && !state.ended) fx.play(GameSound.TICK) }
    LaunchedEffect(trail) { if (trail != null) { delay(180); trail = null } }
    val record = GameRecords.key(screen.game, screen.difficulty, if (screen.timed) "timed_score" else "score")
    val (best, newBest) = rememberBest(record, finished, state.score)
    val newBestNow by rememberUpdatedState(newBest)
    OnChange(finished) { _, now ->
        if (now) { delay(120); fx.play(if (newBestNow || screen.timed && !state.ended) GameSound.WIN else GameSound.LOSE) }
    }
    GameFrame(screen, onScreen, router, if (paused) "시작" else "내리기", { key ->
        direction(key)?.let(::command)
        when (key) {
            FolderKey.OK, FolderKey.D5 -> if (paused) start() else hardDrop()
            FolderKey.HASH -> hold()
            FolderKey.STAR -> if (paused) start() else paused = true
            else -> Unit
        }
    }, finished = finished, saveProgress = {
        if (!started) null else state.toGameData().put("paused", paused).put("started", started).put("remaining", remaining)
    }, saveOnPause = paused && started) {
        GameStatus(when {
            screen.timed && secondsLeft == 0 -> "도전 완료 · ${state.score}점"
            state.ended -> "게임 종료 · ${state.score}점"
            levelUp -> "레벨 업! Lv ${state.level}"
            flash && state.combo > 1 -> "${state.lastCleared}줄! 콤보 ${state.combo} · ${state.score}점"
            flash -> "${state.lastCleared}줄 지움! · ${state.score}점"
            else -> "${state.score}점 · Lv ${state.level} · ${state.lines}줄${if (paused) " · 일시정지" else ""}"
        })
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MiniPiece("보관", state.heldShape, blockColors[state.held + 1].copy(alpha = if (state.canHold) 1f else .45f), false) { hold() }
            MiniPiece("다음", state.nextShape, blockColors[state.next + 1], false)
            Spacer(Modifier.weight(1f))
            Text(
                if (screen.timed) "${clock(secondsLeft)} · 최고 ${best ?: 0}" else "최고 ${best ?: 0}",
                style = scrText(13.sp, Scr.dim),
            )
        }
        ArcadeBoard(BlocksState.WIDTH, BlocksState.HEIGHT, Modifier.weight(1f, fill = false).fillMaxWidth(), ::command, { command(Cell(0, -1)) }) { s ->
            repeat(BlocksState.WIDTH + 1) { i -> drawLine(arcadeGrid, Offset(i * s, 0f), Offset(i * s, size.height), .7f) }
            repeat(BlocksState.HEIGHT + 1) { i -> drawLine(arcadeGrid, Offset(0f, i * s), Offset(size.width, i * s), .7f) }
            trail?.let { (from, to) ->
                // 바로 내린 블록이 지나간 자국
                for (x in from.map { it.x }.distinct()) {
                    val top = from.filter { it.x == x }.minOf { it.y }
                    val bottom = to.filter { it.x == x }.maxOfOrNull { it.y } ?: continue
                    drawRect(Brush.verticalGradient(listOf(Color(0x00FFFFFF), Color(0x55FFFFFF)), top * s, (bottom + 1) * s),
                        Offset(x * s + s * .2f, top * s), Size(s * .6f, (bottom + 1 - top) * s))
                }
            }
            state.board.forEachIndexed { i, color -> if (color != 0) blockCell(Cell(i % BlocksState.WIDTH, i / BlocksState.WIDTH), s, blockColors[color]) }
            if (!finished) {
                val pieceColor = blockColors[state.color]
                state.ghost.forEach { p ->
                    drawRoundRect(pieceColor.copy(alpha = .55f), Offset(p.x * s + 2.5f, p.y * s + 2.5f), Size(s - 5f, s - 5f),
                        androidx.compose.ui.geometry.CornerRadius(s * .14f), style = Stroke(1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(s * .18f, s * .12f))))
                }
                state.active.forEach { blockCell(it, s, pieceColor) }
                // 바닥에 닿아 굳기 직전이면 살짝 밝게
                if (state.grounded) state.active.forEach { p -> arcadeCell(p, s, Color.White.copy(alpha = .22f)) }
            }
            if (flash) drawRect(Color.White.copy(alpha = .26f))
            if (paused && !finished) {
                drawRect(Color.Black.copy(alpha = .42f))
                label("시작을 눌러요", size.width / 2f, size.height / 2f, s * .9f, Color.White.copy(alpha = .9f))
            }
        }
        if (finished) ResultBanner(
            if (newBest) "최고 기록! ${state.score}점" else "최종 ${state.score}점",
            "${screen.difficulty.label} 최고 ${best ?: state.score}점 · ${state.lines}줄 · 다시: 왼쪽 키",
        )
        else GameHint("↑/터치 회전 · ←→ 이동 · ↓ 한 칸 · 중앙키 바로 내리기 · 보관 칸 터치 · 뒤로 정지")
    }
}
