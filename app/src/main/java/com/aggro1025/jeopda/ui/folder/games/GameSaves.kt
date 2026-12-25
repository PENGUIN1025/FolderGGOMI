package com.aggro1025.jeopda.ui.folder.games

import android.content.Context
import com.aggro1025.jeopda.ui.folder.Screen
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** Switches between modes and difficulties leave the other games' saves alone. */
internal object GameSaves {
    private const val PREFS = "jeopda_game_saves"
    private const val VERSION = 1

    private fun key(screen: Screen.PlayGame) =
        GameRecords.key(screen.game, screen.difficulty, if (screen.timed) "timed" else "standard")

    fun read(context: Context, screen: Screen.PlayGame): JSONObject? {
        val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(key(screen), null)
        return saved?.let { readGameData { JSONObject(it).takeIf { data -> data.optInt("version") == VERSION } } }
    }

    fun write(context: Context, screen: Screen.PlayGame, state: JSONObject): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(key(screen), state.put("version", VERSION).put("savedAt", System.currentTimeMillis()).toString())
            .commit()

    fun clear(context: Context, screen: Screen.PlayGame) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(key(screen)).commit()
    }
}

internal inline fun <T> readGameData(read: () -> T): T? = try {
    read()
} catch (_: JSONException) {
    null
} catch (_: IllegalArgumentException) {
    null
}

internal fun gameData(vararg fields: Pair<String, Any?>) = JSONObject().apply {
    fields.forEach { (name, value) -> put(name, value) }
}

internal fun IntArray.toGameData() = JSONArray().apply { forEach { put(it) } }
internal fun Cell.toGameData() = JSONArray().put(x).put(y)
internal fun ChessRules.Move.toGameData() = JSONArray().put(from).put(to).put(promotion)
internal fun Iterable<Cell>.toCellsData() = JSONArray().apply { forEach { put(it.toGameData()) } }

internal fun JSONArray.intList() = List(length()) { getInt(it) }
internal fun JSONObject.gameBoard(key: String, size: Int, values: IntRange): IntArray =
    getJSONArray(key).let { array ->
        require(array.length() == size)
        IntArray(size) { index -> array.getInt(index).also { require(it in values) } }
    }

private fun JSONArray.cell() = Cell(getInt(0), getInt(1))
internal fun JSONObject.gameCell(key: String, width: Int, height: Int = width): Cell? =
    optJSONArray(key)?.cell()?.also { require(it.inside(width, height)) }

internal fun JSONObject.gameCells(key: String, width: Int, height: Int = width): List<Cell> =
    getJSONArray(key).let { array ->
        List(array.length()) { index ->
            array.getJSONArray(index).cell().also { require(it.inside(width, height)) }
        }
    }

internal fun JSONArray.chessMove() = ChessRules.Move(getInt(0), getInt(1), getInt(2)).also {
    require(it.from in 0..63 && it.to in 0..63 && it.promotion in 0..6)
}

internal fun SnakeState.toGameData() = gameData(
    "body" to body.toCellsData(), "directionX" to direction.x, "directionY" to direction.y,
    "food" to food?.toGameData(), "score" to score, "eaten" to eaten,
    "bonus" to bonus?.toGameData(), "bonusTicks" to bonusTicks, "obstacles" to obstacles.toCellsData(),
)

internal fun JSONObject.snakeState(): SnakeState {
    val width = SnakeState.WIDTH
    val height = SnakeState.HEIGHT
    val body = gameCells("body", width, height)
    val direction = Cell(getInt("directionX"), getInt("directionY"))
    require(body.isNotEmpty() && kotlin.math.abs(direction.x) + kotlin.math.abs(direction.y) == 1)
    return SnakeState(
        body, direction, gameCell("food", width, height),
        score = getInt("score"), eaten = getInt("eaten"), bonus = gameCell("bonus", width, height),
        bonusTicks = getInt("bonusTicks"), obstacles = gameCells("obstacles", width, height).toSet(),
    )
}

internal fun BlocksState.toGameData() = gameData(
    "board" to board.toGameData(), "shape" to shape.toCellsData(), "origin" to origin.toGameData(),
    "color" to color, "score" to score, "lines" to lines, "next" to next, "locks" to locks,
    "lastCleared" to lastCleared, "combo" to combo, "held" to held, "canHold" to canHold,
    "grounded" to grounded,
)

internal fun JSONObject.blocksState(): BlocksState {
    val indices = BlocksState.shapes.indices
    val shape = gameCells("shape", 5)
    val origin = requireNotNull(gameCell("origin", BlocksState.WIDTH, BlocksState.HEIGHT))
    val board = gameBoard("board", BlocksState.WIDTH * BlocksState.HEIGHT, 0..BlocksState.shapes.size)
    require(shape.size in 3..5 && shape.all {
        val cell = it + origin
        cell.inside(BlocksState.WIDTH, BlocksState.HEIGHT) && board[cell.index(BlocksState.WIDTH)] == 0
    })
    return BlocksState(
        board, shape, origin, getInt("color").also { require(it - 1 in indices) },
        score = getInt("score"), lines = getInt("lines"), next = getInt("next").also { require(it in indices) },
        locks = getInt("locks"), lastCleared = getInt("lastCleared"), combo = getInt("combo"),
        held = getInt("held").also { require(it == -1 || it in indices) },
        canHold = getBoolean("canHold"), grounded = getBoolean("grounded"),
    )
}

internal fun ChessRules.Position.toGameData() = gameData(
    "board" to board.toGameData(), "turn" to turn, "castle" to castle, "enPassant" to enPassant,
    "halfMoves" to halfMoves, "whiteLost" to JSONArray(whiteLost), "blackLost" to JSONArray(blackLost),
)

internal fun JSONObject.chessPosition(): ChessRules.Position {
    val board = gameBoard("board", 64, -6..6)
    require(board.count { it == ChessRules.KING } == 1 && board.count { it == -ChessRules.KING } == 1)
    return ChessRules.Position(
        board, getInt("turn").also { require(it == 1 || it == -1) },
        getInt("castle").also { require(it in 0..15) },
        getInt("enPassant").also { require(it in -1..63) }, getInt("halfMoves"),
        getJSONArray("whiteLost").intList().also { require(it.all { piece -> piece in 1..6 }) },
        getJSONArray("blackLost").intList().also { require(it.all { piece -> piece in 1..6 }) },
    )
}
