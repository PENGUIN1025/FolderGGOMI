package com.aggro1025.jeopda.ui.folder.games

import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

internal data class SnakeState(
    val body: List<Cell>, val direction: Cell, val food: Cell?, val score: Int = 0, val ended: Boolean = false,
) {
    companion object {
        const val WIDTH = 15
        const val HEIGHT = 15
        fun start(random: Random = Random.Default): SnakeState {
            val body = listOf(Cell(7, 7), Cell(6, 7), Cell(5, 7))
            return SnakeState(body, Cell(1, 0), foodFor(body, random))
        }
        private fun foodFor(body: List<Cell>, random: Random) = (0 until WIDTH * HEIGHT)
            .map { Cell(it % WIDTH, it / WIDTH) }.filterNot { it in body }.randomOrNull(random)
    }
    fun tick(request: Cell, random: Random = Random.Default): SnakeState {
        if (ended) return this
        val nextDirection = if (request.x == -direction.x && request.y == -direction.y) direction else request
        val head = body.first() + nextDirection
        val grow = head == food
        if (!head.inside(WIDTH, HEIGHT) || head in (if (grow) body else body.dropLast(1))) return copy(ended = true)
        val nextBody = listOf(head) + if (grow) body else body.dropLast(1)
        val nextFood = if (grow) foodFor(nextBody, random) else food
        return copy(body = nextBody, direction = nextDirection, food = nextFood, score = score + if (grow) 1 else 0,
            ended = nextFood == null)
    }
}

/** An original falling-block puzzle with a narrow board and mixed three-, four- and five-cell pieces. */
internal data class BlocksState(
    val board: IntArray, val shape: List<Cell>, val origin: Cell, val color: Int,
    val score: Int = 0, val lines: Int = 0, val ended: Boolean = false,
) {
    companion object {
        const val WIDTH = 8
        const val HEIGHT = 14
        private val shapes = listOf(
            listOf(Cell(0, 0), Cell(1, 0), Cell(2, 0)),
            listOf(Cell(0, 0), Cell(0, 1), Cell(1, 1)),
            listOf(Cell(0, 0), Cell(1, 0), Cell(0, 1), Cell(1, 1)),
            listOf(Cell(0, 0), Cell(1, 0), Cell(2, 0), Cell(1, 1)),
            listOf(Cell(0, 0), Cell(1, 0), Cell(1, 1), Cell(2, 1)),
            listOf(Cell(0, 0), Cell(0, 1), Cell(0, 2), Cell(1, 2), Cell(2, 2)),
            listOf(Cell(0, 0), Cell(1, 0), Cell(2, 0), Cell(2, 1), Cell(2, 2)),
        )
        fun start(random: Random = Random.Default) = spawn(IntArray(WIDTH * HEIGHT), 0, 0, random)
        private fun spawn(board: IntArray, score: Int, lines: Int, random: Random): BlocksState {
            val index = shapes.indices.random(random)
            val state = BlocksState(board, shapes[index], Cell(2, 0), index + 1, score, lines)
            return state.copy(ended = !state.fits(state.shape, state.origin))
        }
    }
    val active: List<Cell> get() = shape.map { it + origin }
    private fun fits(piece: List<Cell>, at: Cell) = piece.all { (it + at).let { p -> p.inside(WIDTH, HEIGHT) && board[p.index(WIDTH)] == 0 } }
    fun move(dx: Int): BlocksState = if (!ended && fits(shape, origin + Cell(dx, 0))) copy(origin = origin + Cell(dx, 0)) else this
    fun rotate(): BlocksState {
        if (ended) return this
        val rotated = shape.map { Cell(-it.y, it.x) }
        val minX = rotated.minOf { it.x }; val minY = rotated.minOf { it.y }
        val normalized = rotated.map { Cell(it.x - minX, it.y - minY) }
        val offset = listOf(0, -1, 1, -2, 2).firstOrNull { fits(normalized, origin + Cell(it, 0)) } ?: return this
        return copy(shape = normalized, origin = origin + Cell(offset, 0))
    }
    fun fall(random: Random = Random.Default): BlocksState {
        if (ended) return this
        val below = origin + Cell(0, 1)
        if (fits(shape, below)) return copy(origin = below)
        val locked = board.copyOf()
        active.forEach { locked[it.index(WIDTH)] = color }
        val rows = (0 until HEIGHT).map { y -> locked.copyOfRange(y * WIDTH, (y + 1) * WIDTH) }
        val remaining = rows.filter { row -> row.any { it == 0 } }
        val cleared = HEIGHT - remaining.size
        val nextBoard = (List(cleared) { IntArray(WIDTH) } + remaining).flatMap { it.toList() }.toIntArray()
        return spawn(nextBoard, score + 5 + cleared * cleared * 100, lines + cleared, random)
    }
    fun drop(random: Random = Random.Default): BlocksState {
        if (ended) return this
        var at = origin
        while (fits(shape, at + Cell(0, 1))) at += Cell(0, 1)
        return copy(origin = at, score = score + (at.y - origin.y) * 2).fall(random)
    }
}

internal data class BasketballState(
    val difficulty: GameDifficulty, val angle: Float = 58f, val power: Float = 1.75f,
    val x: Float = .15f, val y: Float = .87f, val vx: Float = 0f, val vy: Float = 0f,
    val flight: Boolean = false, val shots: Int = 0, val score: Int = 0,
    val time: Float = 0f, val scored: Boolean = false,
) {
    val ended get() = shots >= 10 && !flight
    val hoopX: Float get() = when (difficulty) { GameDifficulty.EASY -> .78f; GameDifficulty.NORMAL -> .76f; GameDifficulty.HARD -> .76f + sin(time * 1.6f) * .10f }
    val hoopWidth get() = when (difficulty) { GameDifficulty.EASY -> .17f; GameDifficulty.NORMAL -> .13f; GameDifficulty.HARD -> .105f }
    fun aim(deltaAngle: Float, deltaPower: Float) = if (!flight && !ended) copy(angle = (angle + deltaAngle).coerceIn(25f, 78f), power = (power + deltaPower).coerceIn(1.0f, 2.7f)) else this
    fun shoot(): BasketballState {
        if (flight || ended) return this
        val radians = Math.toRadians(angle.toDouble())
        return copy(x = .15f, y = .87f, vx = (cos(radians) * power).toFloat(), vy = (-sin(radians) * power).toFloat(), flight = true, scored = false, shots = shots + 1)
    }
    fun tick(dt: Float): BasketballState {
        val nextTime = time + dt
        if (!flight) return copy(time = nextTime)
        val nextV = vy + 2.1f * dt
        val nextX = x + vx * dt
        val nextY = y + (vy + nextV) / 2f * dt
        val hit = !scored && vy > 0f && y <= .35f && nextY > .35f && kotlin.math.abs(nextX - hoopX) < hoopWidth / 2f
        val points = score + if (hit) 1 else 0
        if (nextX > 1.12f || nextY > 1.08f || nextX < -.12f) return copy(x = .15f, y = .87f, flight = false, score = points, time = nextTime, scored = scored || hit)
        return copy(x = nextX, y = nextY, vy = nextV, time = nextTime, score = points, scored = scored || hit)
    }
}
