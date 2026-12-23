package com.aggro1025.jeopda.ui.folder.games

import kotlin.random.Random

/**
 * 스네이크. 먹이 5개마다 잠깐 나타나는 보너스 먹이(점수 5)가 있고, 어려움에는 장애물이 있다.
 * 레벨은 먹은 먹이 5개마다 1씩 오르고, 화면은 레벨에 맞춰 빨라진다.
 */
internal data class SnakeState(
    val body: List<Cell>, val direction: Cell, val food: Cell?, val score: Int = 0, val ended: Boolean = false,
    val eaten: Int = 0, val bonus: Cell? = null, val bonusTicks: Int = 0, val obstacles: Set<Cell> = emptySet(),
    val ateBonus: Boolean = false,
) {
    val level: Int get() = eaten / BONUS_EVERY + 1

    companion object {
        const val WIDTH = 15
        const val HEIGHT = 15
        const val BONUS_EVERY = 5
        const val BONUS_TICKS = 36
        const val BONUS_POINTS = 5

        fun start(random: Random = Random.Default, difficulty: GameDifficulty = GameDifficulty.NORMAL): SnakeState {
            val body = listOf(Cell(7, 7), Cell(6, 7), Cell(5, 7))
            val obstacles = if (difficulty == GameDifficulty.HARD) obstacleLayout(random) else emptySet()
            return SnakeState(body, Cell(1, 0), freeCell(body, obstacles, emptySet(), random), obstacles = obstacles)
        }

        /** 시작 줄(7번째 줄)은 비워 두는 장애물 배치 몇 가지 중 하나 */
        internal fun obstacleLayout(random: Random): Set<Cell> {
            val corners = buildSet {
                for (k in 0..2) {
                    add(Cell(2 + k, 2)); add(Cell(2, 2 + k))
                    add(Cell(12 - k, 2)); add(Cell(12, 2 + k))
                    add(Cell(2 + k, 12)); add(Cell(2, 12 - k))
                    add(Cell(12 - k, 12)); add(Cell(12, 12 - k))
                }
            }
            val bars = buildSet {
                for (y in 1..4) { add(Cell(4, y)); add(Cell(10, 14 - y)) }
                for (x in 9..12) add(Cell(x, 3))
                for (x in 2..5) add(Cell(x, 11))
            }
            val pillars = buildSet {
                for (p in listOf(Cell(3, 3), Cell(11, 3), Cell(3, 11), Cell(11, 11), Cell(7, 2), Cell(7, 12))) {
                    add(p); add(p + Cell(1, 0)); add(p + Cell(0, 1)); add(p + Cell(1, 1))
                }
            }
            return listOf(corners, bars, pillars).random(random)
        }

        private fun freeCell(body: List<Cell>, obstacles: Set<Cell>, avoid: Set<Cell>, random: Random): Cell? =
            (0 until WIDTH * HEIGHT).map { Cell(it % WIDTH, it / WIDTH) }
                .filterNot { it in body || it in obstacles || it in avoid }.randomOrNull(random)
    }

    fun tick(request: Cell, random: Random = Random.Default): SnakeState {
        if (ended) return this
        val nextDirection = if (request.x == -direction.x && request.y == -direction.y) direction else request
        val head = body.first() + nextDirection
        val eatFood = head == food
        val eatBonus = bonus != null && head == bonus
        val grow = eatFood || eatBonus
        if (!head.inside(WIDTH, HEIGHT) || head in obstacles || head in (if (grow) body else body.dropLast(1))) {
            return copy(ended = true, ateBonus = false)
        }
        val nextBody = listOf(head) + if (grow) body else body.dropLast(1)
        val nextEaten = eaten + if (eatFood) 1 else 0
        var nextBonus = if (eatBonus) null else bonus
        var nextBonusTicks = if (nextBonus != null) bonusTicks - 1 else 0
        if (nextBonusTicks <= 0) nextBonus = null
        val nextFood = if (eatFood) freeCell(nextBody, obstacles, setOfNotNull(nextBonus), random) else food
        if (eatFood && nextEaten % BONUS_EVERY == 0 && nextBonus == null) {
            nextBonus = freeCell(nextBody, obstacles, setOfNotNull(nextFood), random)
            nextBonusTicks = BONUS_TICKS
        }
        val gained = (if (eatFood) 1 else 0) + (if (eatBonus) BONUS_POINTS else 0)
        return copy(
            body = nextBody, direction = nextDirection, food = nextFood, score = score + gained, eaten = nextEaten,
            bonus = nextBonus, bonusTicks = if (nextBonus == null) 0 else nextBonusTicks,
            ended = nextFood == null, ateBonus = eatBonus,
        )
    }
}

/**
 * 블록 쌓기: 좁은 판에 3·4·5칸짜리 자체 블록이 섞여 떨어지는 퍼즐.
 * 다음 블록, 떨어질 자리(그림자), 보관(한 블록을 빼 두었다 꺼내 쓰기), 바닥에 닿은 뒤 한 박자 미끄러질 시간,
 * 레벨(5줄마다), 연속으로 줄을 지울 때 콤보 점수가 있다.
 */
internal data class BlocksState(
    val board: IntArray, val shape: List<Cell>, val origin: Cell, val color: Int,
    val score: Int = 0, val lines: Int = 0, val ended: Boolean = false,
    val next: Int = 0, val locks: Int = 0, val lastCleared: Int = 0, val combo: Int = 0,
    val held: Int = -1, val canHold: Boolean = true, val grounded: Boolean = false,
) {
    companion object {
        const val WIDTH = 8
        const val HEIGHT = 14
        const val LINES_PER_LEVEL = 5
        val shapes = listOf(
            listOf(Cell(0, 0), Cell(1, 0), Cell(2, 0)),
            listOf(Cell(0, 0), Cell(0, 1), Cell(1, 1)),
            listOf(Cell(0, 0), Cell(1, 0), Cell(0, 1), Cell(1, 1)),
            listOf(Cell(0, 0), Cell(1, 0), Cell(2, 0), Cell(1, 1)),
            listOf(Cell(0, 0), Cell(1, 0), Cell(1, 1), Cell(2, 1)),
            listOf(Cell(0, 0), Cell(0, 1), Cell(0, 2), Cell(1, 2), Cell(2, 2)),
            listOf(Cell(0, 0), Cell(1, 0), Cell(2, 0), Cell(2, 1), Cell(2, 2)),
        )
        fun start(random: Random = Random.Default) =
            spawn(IntArray(WIDTH * HEIGHT), shapes.indices.random(random), shapes.indices.random(random))

        private fun spawn(board: IntArray, index: Int, next: Int, score: Int = 0, lines: Int = 0,
                          locks: Int = 0, cleared: Int = 0, combo: Int = 0, held: Int = -1, canHold: Boolean = true): BlocksState {
            val state = BlocksState(board, shapes[index], Cell(2, 0), index + 1, score, lines,
                next = next, locks = locks, lastCleared = cleared, combo = combo, held = held, canHold = canHold)
            return state.copy(ended = !state.fits(state.shape, state.origin))
        }
    }

    val level: Int get() = lines / LINES_PER_LEVEL + 1
    val nextShape: List<Cell> get() = shapes[next]
    val heldShape: List<Cell>? get() = shapes.getOrNull(held)
    val active: List<Cell> get() = shape.map { it + origin }

    /** 지금 블록을 바로 떨어뜨렸을 때 놓일 자리 */
    val ghost: List<Cell> get() {
        var at = origin
        while (fits(shape, at + Cell(0, 1))) at += Cell(0, 1)
        return shape.map { it + at }
    }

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

    /** 한 칸 내리기. 바닥에 처음 닿으면 한 박자 기다리고(그동안 옆으로 밀 수 있음), 다음에도 막혀 있으면 굳는다 */
    fun fall(random: Random = Random.Default): BlocksState {
        if (ended) return this
        val below = origin + Cell(0, 1)
        if (fits(shape, below)) return copy(origin = below, grounded = false)
        return if (!grounded) copy(grounded = true) else lock(random)
    }

    private fun lock(random: Random): BlocksState {
        val locked = board.copyOf()
        active.forEach { locked[it.index(WIDTH)] = color }
        val rows = (0 until HEIGHT).map { y -> locked.copyOfRange(y * WIDTH, (y + 1) * WIDTH) }
        val remaining = rows.filter { row -> row.any { it == 0 } }
        val cleared = HEIGHT - remaining.size
        val nextBoard = (List(cleared) { IntArray(WIDTH) } + remaining).flatMap { it.toList() }.toIntArray()
        val nextCombo = if (cleared > 0) combo + 1 else 0
        val points = 5 + (cleared * cleared * 100 + if (nextCombo > 1) (nextCombo - 1) * 50 else 0) * level
        return spawn(nextBoard, next, shapes.indices.random(random), score + points, lines + cleared, locks + 1,
            cleared, nextCombo, held, canHold = true)
    }

    /** 바로 내리기: 바닥까지 떨어뜨리고 곧바로 굳힌다 */
    fun drop(random: Random = Random.Default): BlocksState {
        if (ended) return this
        var at = origin
        while (fits(shape, at + Cell(0, 1))) at += Cell(0, 1)
        return copy(origin = at, score = score + (at.y - origin.y) * 2).lock(random)
    }

    /** 보관: 지금 블록을 빼 두고, 보관한 블록(없으면 다음 블록)을 꺼낸다. 블록 하나에 한 번만 */
    fun hold(random: Random = Random.Default): BlocksState {
        if (ended || !canHold) return this
        val current = color - 1
        return if (held < 0) spawn(board, next, shapes.indices.random(random), score, lines, locks, 0, combo, current, canHold = false)
        else spawn(board, held, next, score, lines, locks, 0, combo, current, canHold = false)
    }
}
