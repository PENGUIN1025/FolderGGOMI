package com.aggro1025.jeopda.ui.folder.games

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.aggro1025.jeopda.ui.Scr
import com.aggro1025.jeopda.ui.folder.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.min

private val boardCream = Color(0xFFEAD3A5)
private val boardInk = Color(0xFF263248)
private val focusGold = Color(0xFFFFCB67)
private val arcadeBg = Color(0xFF152A35)
private val arcadeGrid = Color(0xFF29454D)

@Composable
internal fun GameHub(screen: Screen.Games, onScreen: (Screen) -> Unit, router: KeyRouter) {
    val games = GameKind.entries
    val selected = screen.selected.coerceIn(games.indices)
    fun choose(index: Int) = onScreen(Screen.PlayGame(screen.returnSlot, games[index], screen.difficulty))
    fun level(direction: Int) = onScreen(screen.copy(difficulty = GameDifficulty.entries[Math.floorMod(screen.difficulty.ordinal + direction, 3)]))
    val onKey: (FolderKey) -> Unit = { k ->
        when {
            k == FolderKey.SOFT_RIGHT || k == FolderKey.END -> onScreen(Screen.Menu(screen.returnSlot))
            k == FolderKey.OK || k == FolderKey.SOFT_LEFT -> choose(selected)
            k == FolderKey.LEFT -> level(-1)
            k == FolderKey.RIGHT -> level(1)
            k == FolderKey.UP -> onScreen(screen.copy(selected = Math.floorMod(selected - 1, games.size)))
            k == FolderKey.DOWN -> onScreen(screen.copy(selected = (selected + 1) % games.size))
            k.digit in 1..games.size -> choose(k.digit!! - 1)
        }
    }
    BindKeys(router, onKey)
    FolderPhone("미니게임", SoftLabels("시작", "선택", "뒤로"), onKey) {
        Column(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 2.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                GameDifficulty.entries.forEach { level ->
                    Text(level.label, style = scrText(13.sp, weight = if (screen.difficulty == level) FontWeight.Bold else FontWeight.Normal),
                        modifier = Modifier.weight(1f).padding(2.dp).clip(RoundedCornerShape(9.dp))
                            .folderChoiceBackground(9.dp, screen.difficulty == level)
                            .clickable { onScreen(screen.copy(difficulty = level)) }.padding(vertical = 7.dp), textAlign = TextAlign.Center)
                }
            }
            // Both a numeric shortcut and a touch target remain available for each card.
            games.chunked(2).forEachIndexed { row, pair ->
                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    pair.forEachIndexed { col, game ->
                        val index = row * 2 + col
                        Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(10.dp))
                            .folderChoiceBackground(10.dp, index == selected).clickable { choose(index) }.padding(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Text(game.symbol, style = scrText(23.sp, if (index == selected) Scr.text else Scr.accent, FontWeight.Bold))
                            Text("${index + 1}  ${game.title}", style = scrText(14.sp, weight = FontWeight.Bold), maxLines = 1)
                            Text(game.description, style = scrText(10.sp, if (index == selected) Scr.text else Scr.dim), maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PlayGameScreen(screen: Screen.PlayGame, onScreen: (Screen) -> Unit, router: KeyRouter) {
    key(screen.game, screen.difficulty, screen.round) {
        when (screen.game) {
            GameKind.GOMOKU -> GomokuGame(screen, onScreen, router)
            GameKind.CHESS -> ChessGame(screen, onScreen, router)
            GameKind.SNAKE -> SnakeGame(screen, onScreen, router)
            GameKind.SUDOKU -> SudokuGame(screen, onScreen, router)
            GameKind.BASKETBALL -> BasketballGame(screen, onScreen, router)
            GameKind.BLOCKS -> BlocksGame(screen, onScreen, router)
        }
    }
}

@Composable
private fun GameFrame(screen: Screen.PlayGame, onScreen: (Screen) -> Unit, router: KeyRouter,
                      center: String, onGameKey: (FolderKey) -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val onKey: (FolderKey) -> Unit = { key ->
        when (key) {
            FolderKey.SOFT_RIGHT, FolderKey.END -> onScreen(Screen.Games(screen.returnSlot, screen.game.ordinal, screen.difficulty))
            FolderKey.SOFT_LEFT -> onScreen(screen.copy(round = screen.round + 1))
            else -> onGameKey(key)
        }
    }
    BindKeys(router, onKey)
    FolderPhone("${screen.game.title} · ${screen.difficulty.label}", SoftLabels("다시", center, "뒤로"), onKey) {
        Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 3.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp), content = content)
    }
}

@Composable
private fun GameStatus(text: String) = Text(text, style = scrText(13.sp, weight = FontWeight.Bold), textAlign = TextAlign.Center,
    modifier = Modifier.fillMaxWidth(), maxLines = 2)

@Composable
private fun GameHint(text: String) = Text(text, style = scrText(11.sp, Scr.dim), textAlign = TextAlign.Center,
    modifier = Modifier.fillMaxWidth(), maxLines = 2)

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

@Composable
private fun GomokuGame(screen: Screen.PlayGame, onScreen: (Screen) -> Unit, router: KeyRouter) {
    var board by remember { mutableStateOf(IntArray(GomokuRules.SIZE * GomokuRules.SIZE)) }
    var cursor by remember { mutableStateOf(Cell(7, 7)) }
    var last by remember { mutableStateOf<Cell?>(null) }
    var turn by remember { mutableIntStateOf(1) }
    var result by remember { mutableStateOf<String?>(null) }
    fun place(p: Cell, color: Int) {
        if (board[p.index(15)] != 0 || result != null) return
        board = board.copyOf().also { it[p.index(15)] = color }
        last = p
        result = when {
            GomokuRules.winner(board, p, color) -> if (color == 1) "이겼어요!" else "컴퓨터 승리"
            board.none { it == 0 } -> "무승부"
            else -> null
        }
        turn = 3 - color
    }
    val active = LocalLifecycleOwner.current.lifecycle.currentStateAsState().value.isAtLeast(Lifecycle.State.RESUMED)
    LaunchedEffect(board, turn, result, active) {
        if (turn == 2 && result == null && active) {
            delay(250)
            val move = withContext(Dispatchers.Default) { GomokuRules.computerMove(board, screen.difficulty) }
            move?.let { place(it, 2) }
        }
    }
    GameFrame(screen, onScreen, router, "놓기", { key ->
        cursor = moveCursor(cursor, key, 15)
        if (key == FolderKey.OK && turn == 1) place(cursor, 1)
    }) {
        GameStatus(result ?: if (turn == 1) "내 차례 · 흑돌" else "컴퓨터 차례 · 백돌")
        GridBoard(15, 15, Modifier.weight(1f).fillMaxWidth(), { p -> cursor = p; if (turn == 1) place(p, 1) },
            "오목판, 흑돌 ${board.count { it == 1 }}개, 백돌 ${board.count { it == 2 }}개") { s ->
            drawRect(boardCream)
            repeat(15) { i ->
                val v = (i + .5f) * s
                drawLine(boardInk.copy(alpha = .70f), Offset(s / 2, v), Offset(14.5f * s, v), 1.dp.toPx())
                drawLine(boardInk.copy(alpha = .70f), Offset(v, s / 2), Offset(v, 14.5f * s), 1.dp.toPx())
            }
            for (i in board.indices) if (board[i] != 0) {
                val p = Cell(i % 15, i / 15)
                val center = Offset((p.x + .5f) * s, (p.y + .5f) * s)
                drawCircle(if (board[i] == 1) Color(0xFF252833) else Color(0xFFFFF9EA), s * .40f, center)
                drawCircle(boardInk, s * .40f, center, style = Stroke(1.dp.toPx()))
                if (p == last) drawCircle(if (board[i] == 1) focusGold else boardInk, s * .105f, center)
            }
            focus(cursor, s, Color(0xFFB16D20))
        }
        GameHint("터치 또는 방향키로 선택 · 중앙키로 돌 놓기")
    }
}

private val chessGlyphs = mapOf(ChessRules.PAWN to "♟", ChessRules.KNIGHT to "♞", ChessRules.BISHOP to "♝",
    ChessRules.ROOK to "♜", ChessRules.QUEEN to "♛", ChessRules.KING to "♚")

@Composable
private fun ChessGame(screen: Screen.PlayGame, onScreen: (Screen) -> Unit, router: KeyRouter) {
    var position by remember { mutableStateOf(ChessRules.initial()) }
    var selected by remember { mutableStateOf<Int?>(null) }
    var cursor by remember { mutableStateOf(Cell(4, 6)) }
    var promotion by remember { mutableStateOf<List<ChessRules.Move>>(emptyList()) }
    var history by remember { mutableStateOf(listOf(position.key())) }
    val legal = remember(position) { ChessRules.legalMoves(position) }
    val result = when {
        legal.isEmpty() -> if (ChessRules.checked(position)) if (position.turn == 1) "체크메이트 · 컴퓨터 승리" else "체크메이트 · 내 승리" else "스테일메이트 · 무승부"
        position.halfMoves >= 100 || history.count { it == position.key() } >= 3 || ChessRules.insufficient(position) -> "무승부"
        else -> null
    }
    fun play(move: ChessRules.Move) {
        position = ChessRules.apply(position, move)
        history = history + position.key()
        selected = null
        promotion = emptyList()
    }
    fun pick(p: Cell) {
        cursor = p
        if (position.turn != 1 || result != null || promotion.isNotEmpty()) return
        val index = p.index(8)
        val choices = legal.filter { it.from == selected && it.to == index }
        if (choices.size > 1) promotion = choices
        else if (choices.size == 1) play(choices.first())
        else if (position.board[index] > 0) selected = if (selected == index) null else index
        else selected = null
    }
    val active = LocalLifecycleOwner.current.lifecycle.currentStateAsState().value.isAtLeast(Lifecycle.State.RESUMED)
    LaunchedEffect(position, result, active) {
        if (position.turn == -1 && result == null && active) {
            delay(250)
            val current = position
            withContext(Dispatchers.Default) { ChessRules.computerMove(current, screen.difficulty) }?.let(::play)
        }
    }
    GameFrame(screen, onScreen, router, "선택", { key ->
        cursor = moveCursor(cursor, key, 8)
        if (promotion.isNotEmpty() && key.digit in 1..4) play(promotion[key.digit!! - 1])
        else if (key == FolderKey.OK) {
            if (promotion.isNotEmpty()) play(promotion.first()) else pick(cursor)
        }
    }) {
        GameStatus(result ?: if (promotion.isNotEmpty()) "승격할 기물을 골라요" else if (position.turn == -1) "컴퓨터 생각 중…" else if (ChessRules.checked(position)) "체크! 왕을 지켜요" else "내 차례 · 백색")
        GridBoard(8, 8, Modifier.weight(1f).fillMaxWidth(), ::pick) { s ->
            for (i in 0..63) {
                val p = Cell(i % 8, i / 8)
                drawRect(if ((p.x + p.y) % 2 == 0) Color(0xFFE8D8B4) else Color(0xFF718A86),
                    Offset(p.x * s, p.y * s), Size(s, s))
                if (i == selected) drawRect(Color(0x88F8CB58), Offset(p.x * s, p.y * s), Size(s, s))
                if (legal.any { it.from == selected && it.to == i }) drawCircle(Color(0xAF294F38), s * .13f, Offset((p.x + .5f) * s, (p.y + .5f) * s))
                val piece = position.board[i]
                if (piece != 0) cellText(chessGlyphs.getValue(abs(piece)), p, s, if (piece > 0) Color(0xFFFFF7E7) else boardInk,
                    .82f, outline = if (piece > 0) boardInk else Color(0xFFC9D4CD))
            }
            focus(cursor, s, Color(0xFFFFC34A))
        }
        if (promotion.isNotEmpty()) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            promotion.forEachIndexed { i, move -> Text("${i + 1} ${chessGlyphs.getValue(move.promotion)}", style = scrText(15.sp),
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(5.dp)).folderChoiceBackground(5.dp, true).clickable { play(move) }.padding(4.dp), textAlign = TextAlign.Center) }
        } else GameHint("기물을 터치하고 이동 칸을 선택하세요")
    }
}

@Composable
private fun SudokuGame(screen: Screen.PlayGame, onScreen: (Screen) -> Unit, router: KeyRouter) {
    var session by remember { mutableStateOf<Pair<SudokuPuzzle, IntArray>?>(null) }
    val emptyBoard = remember { IntArray(81) }
    val puzzle = session?.first
    val board = session?.second ?: emptyBoard
    var cursor by remember { mutableStateOf(Cell(0, 0)) }
    LaunchedEffect(Unit) {
        val created = withContext(Dispatchers.Default) { SudokuRules.create(screen.difficulty) }
        session = created to created.clues.copyOf()
        val i = created.clues.indexOf(0).coerceAtLeast(0)
        cursor = Cell(i % 9, i / 9)
    }
    val clues = puzzle?.clues
    val solved = clues != null && board.none { it == 0 } && board.indices.none { SudokuRules.conflicts(board, it) }
    fun enter(digit: Int) {
        val index = cursor.index(9)
        val current = session ?: return
        if (current.first.clues[index] != 0 || solved) return
        session = current.first to current.second.copyOf().also { it[index] = digit }
    }
    GameFrame(screen, onScreen, router, "지우기", { key ->
        cursor = moveCursor(cursor, key, 9)
        key.digit?.let(::enter)
        if (key == FolderKey.STAR || key == FolderKey.OK) enter(0)
    }) {
        GameStatus(if (puzzle == null) "문제 만드는 중…" else if (solved) "완성했어요!" else "남은 칸 ${board.count { it == 0 }}개")
        GridBoard(9, 9, Modifier.weight(1f).fillMaxWidth(), { cursor = it }) { s ->
            drawRect(Color(0xFFF1E9D8))
            for (i in board.indices) {
                val p = Cell(i % 9, i / 9)
                if (p.x == cursor.x || p.y == cursor.y) drawRect(Color(0xFFE2DAC3), Offset(p.x * s, p.y * s), Size(s, s))
                if (p == cursor) drawRect(Color(0xFFFFDB83), Offset(p.x * s, p.y * s), Size(s, s))
                val n = board[i]
                if (n != 0) cellText(n.toString(), p, s,
                    if (SudokuRules.conflicts(board, i)) Color(0xFFB72D44) else if (clues?.get(i) != 0) boardInk else Color(0xFF256C7D),
                    .57f, bold = clues?.get(i) != 0)
            }
            repeat(10) { i ->
                val w = if (i % 3 == 0) 2.dp.toPx() else 1.dp.toPx()
                drawLine(boardInk, Offset(i * s, 0f), Offset(i * s, 9 * s), w)
                drawLine(boardInk, Offset(0f, i * s), Offset(9 * s, i * s), w)
            }
            focus(cursor, s, Color(0xFFDA922E))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            (1..9).forEach { n -> Text("$n", style = scrText(14.sp, weight = FontWeight.Bold), modifier = Modifier.weight(1f)
                .clip(RoundedCornerShape(4.dp)).folderChoiceBackground(4.dp, false).clickable { enter(n) }.padding(vertical = 7.dp), textAlign = TextAlign.Center) }
        }
        GameHint("숫자키 또는 화면 숫자 · 중앙키 / 0 지우기")
    }
}

@Composable
private fun activeScreen(): Boolean = LocalLifecycleOwner.current.lifecycle.currentStateAsState().value.isAtLeast(Lifecycle.State.RESUMED)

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

private fun DrawScope.arcadeCell(point: Cell, s: Float, color: Color) = drawRoundRect(color,
    Offset(point.x * s + 1.5f, point.y * s + 1.5f), Size(s - 3f, s - 3f), androidx.compose.ui.geometry.CornerRadius(s * .14f))

@Composable
private fun SnakeGame(screen: Screen.PlayGame, onScreen: (Screen) -> Unit, router: KeyRouter) {
    var state by remember { mutableStateOf(SnakeState.start()) }
    var requested by remember { mutableStateOf(state.direction) }
    var paused by remember { mutableStateOf(true) }
    val active = activeScreen()
    fun steer(d: Cell) {
        if (d.x != -state.direction.x || d.y != -state.direction.y) requested = d
        if (!state.ended) paused = false
    }
    LaunchedEffect(paused, active, state.ended) {
        if (paused || !active || state.ended) return@LaunchedEffect
        val base = when (screen.difficulty) { GameDifficulty.EASY -> 260L; GameDifficulty.NORMAL -> 180L; GameDifficulty.HARD -> 115L }
        while (!state.ended) {
            delay((base - state.score * 3).coerceAtLeast(75L))
            state = state.tick(requested)
        }
    }
    GameFrame(screen, onScreen, router, if (paused) "시작" else "멈춤", { k ->
        direction(k)?.let(::steer)
        if (k == FolderKey.OK || k == FolderKey.D5) paused = !paused
    }) {
        GameStatus(if (state.ended) "게임 종료 · 점수 ${state.score}" else "점수 ${state.score}${if (paused) " · 시작을 눌러요" else ""}")
        ArcadeBoard(SnakeState.WIDTH, SnakeState.HEIGHT, Modifier.weight(1f).fillMaxWidth(), ::steer, { paused = !paused }) { s ->
            repeat(SnakeState.WIDTH + 1) { i -> drawLine(arcadeGrid, Offset(i * s, 0f), Offset(i * s, size.height), .65f) }
            repeat(SnakeState.HEIGHT + 1) { i -> drawLine(arcadeGrid, Offset(0f, i * s), Offset(size.width, i * s), .65f) }
            state.body.forEachIndexed { i, p -> arcadeCell(p, s, if (i == 0) Color(0xFFBFE6AA) else Color(0xFF73B7A2)) }
            state.food?.let { drawCircle(Color(0xFFFFB36A), s * .29f, Offset((it.x + .5f) * s, (it.y + .5f) * s)) }
        }
        GameHint("방향키 또는 화면 스와이프 · 중앙키 / 터치로 일시정지")
    }
}

private val blockColors = listOf(Color.Transparent, Color(0xFF94D6AF), Color(0xFFF2C16F), Color(0xFF9CB9ED),
    Color(0xFFC0A7DA), Color(0xFFE89593), Color(0xFF75C6C5), Color(0xFFF1D6A2))

@Composable
private fun BlocksGame(screen: Screen.PlayGame, onScreen: (Screen) -> Unit, router: KeyRouter) {
    var state by remember { mutableStateOf(BlocksState.start()) }
    var paused by remember { mutableStateOf(true) }
    val active = activeScreen()
    fun command(d: Cell) {
        if (state.ended) return
        paused = false
        state = when { d.x != 0 -> state.move(d.x); d.y < 0 -> state.rotate(); else -> state.fall() }
    }
    LaunchedEffect(paused, active, state.ended) {
        if (paused || !active || state.ended) return@LaunchedEffect
        val base = when (screen.difficulty) { GameDifficulty.EASY -> 850L; GameDifficulty.NORMAL -> 570L; GameDifficulty.HARD -> 370L }
        while (!state.ended) {
            delay((base - state.lines * 12L).coerceAtLeast(140L))
            state = state.fall()
        }
    }
    GameFrame(screen, onScreen, router, if (paused) "시작" else "내리기", { key ->
        direction(key)?.let(::command)
        when (key) {
            FolderKey.OK, FolderKey.D5 -> if (paused) paused = false else state = state.drop()
            FolderKey.STAR -> paused = !paused
            else -> Unit
        }
    }) {
        GameStatus(if (state.ended) "게임 종료 · ${state.score}점" else "${state.score}점 · ${state.lines}줄${if (paused) " · 일시정지" else ""}")
        ArcadeBoard(BlocksState.WIDTH, BlocksState.HEIGHT, Modifier.weight(1f).fillMaxWidth(), ::command, { command(Cell(0, -1)) }) { s ->
            repeat(BlocksState.WIDTH + 1) { i -> drawLine(arcadeGrid, Offset(i * s, 0f), Offset(i * s, size.height), .7f) }
            repeat(BlocksState.HEIGHT + 1) { i -> drawLine(arcadeGrid, Offset(0f, i * s), Offset(size.width, i * s), .7f) }
            state.board.forEachIndexed { i, color -> if (color != 0) arcadeCell(Cell(i % BlocksState.WIDTH, i / BlocksState.WIDTH), s, blockColors[color]) }
            if (!state.ended) state.active.forEach { arcadeCell(it, s, blockColors[state.color]) }
        }
        GameHint("터치 / ↑ 회전 · ←→ 이동 · ↓ / 중앙키 내리기 · * 정지")
    }
}

@Composable
private fun BasketballGame(screen: Screen.PlayGame, onScreen: (Screen) -> Unit, router: KeyRouter) {
    var state by remember { mutableStateOf(BasketballState(screen.difficulty)) }
    val active = activeScreen()
    LaunchedEffect(active, state.flight, state.ended) {
        if (!active || state.ended || !state.flight && screen.difficulty != GameDifficulty.HARD) return@LaunchedEffect
        while (!state.ended && (state.flight || screen.difficulty == GameDifficulty.HARD)) { delay(32); state = state.tick(.032f) }
    }
    fun aim(angle: Float, power: Float) { state = state.aim(angle, power) }
    fun shoot() { state = state.shoot() }
    val onAim by rememberUpdatedState(::aim)
    val onShoot by rememberUpdatedState(::shoot)
    GameFrame(screen, onScreen, router, "슛", { key ->
        when (key) {
            FolderKey.UP, FolderKey.D2 -> aim(3f, 0f)
            FolderKey.DOWN, FolderKey.D8 -> aim(-3f, 0f)
            FolderKey.LEFT, FolderKey.D4 -> aim(0f, -.08f)
            FolderKey.RIGHT, FolderKey.D6 -> aim(0f, .08f)
            FolderKey.OK, FolderKey.D5 -> shoot()
            else -> Unit
        }
    }) {
        GameStatus(if (state.ended) "경기 종료 · ${state.score}/10 골" else "골 ${state.score} · 슛 ${state.shots}/10")
        Canvas(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(8.dp)).testTag("mini_game_board")
            .pointerInput(Unit) { detectTapGestures { onShoot() } }
            .pointerInput(Unit) { detectDragGestures(onDragEnd = { onShoot() }) { change, amount ->
                change.consume(); onAim(-amount.y / 18f, amount.x / 420f)
            } }) {
            val w = size.width; val h = size.height
            drawRect(Color(0xFF303C55))
            drawRect(Color(0xFFB9865D), Offset(0f, h * .88f), Size(w, h * .12f))
            val rimX = state.hoopX * w; val rimY = .35f * h; val rim = state.hoopWidth * w / 2
            drawLine(Color(0xFFCFD7E4), Offset(rimX + rim, rimY - h * .15f), Offset(rimX + rim, rimY + h * .03f), 6.dp.toPx())
            drawRect(Color(0xFFB8C5D5), Offset(rimX - rim * .7f, rimY - h * .13f), Size(rim * 1.9f, h * .09f), style = Stroke(2.dp.toPx()))
            repeat(5) { i ->
                val x = rimX - rim + i * rim / 2
                drawLine(Color(0xFFE3ECEA), Offset(x, rimY), Offset(rimX + (x - rimX) * .56f, rimY + h * .09f), 1.5.dp.toPx())
            }
            drawLine(Color(0xFFFF9E73), Offset(rimX - rim, rimY), Offset(rimX + rim, rimY), 4.dp.toPx())
            if (!state.flight && !state.ended) {
                val rad = Math.toRadians(state.angle.toDouble())
                val vx = kotlin.math.cos(rad).toFloat() * state.power
                val vy = -kotlin.math.sin(rad).toFloat() * state.power
                repeat(13) { i ->
                    val t = i * .065f
                    val p = Offset((.15f + vx * t) * w, (.87f + vy * t + 1.05f * t * t) * h)
                    if (p.x in 0f..w && p.y in 0f..h) drawCircle(focusGold.copy(alpha = .7f - i * .025f), 2.dp.toPx(), p)
                }
            }
            val ball = Offset(state.x * w, state.y * h)
            val radius = w * .032f
            drawCircle(Color(0xFFED9561), radius, ball)
            drawCircle(boardInk, radius, ball, style = Stroke(1.4.dp.toPx()))
            drawLine(boardInk, ball - Offset(radius, 0f), ball + Offset(radius, 0f), 1.dp.toPx())
            drawLine(boardInk, ball - Offset(0f, radius), ball + Offset(0f, radius), 1.dp.toPx())
        }
        GameHint("각도 ${state.angle.toInt()}° · 힘 ${(state.power / 2.7f * 100).toInt()}% · 드래그 조준 / 터치 슛")
    }
}
