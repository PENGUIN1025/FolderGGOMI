package com.aggro1025.jeopda.ui.folder.games

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class GameRulesTest {
    @Test fun gomokuComputerTakesWinningMoveAndBlocksOpponent() {
        val board = IntArray(225)
        (3..6).forEach { board[7 * 15 + it] = 2 }
        val win = GomokuRules.computerMove(board, GameDifficulty.EASY, Random(1))!!
        assertTrue(GomokuRules.winner(board, win, 2))
        board.fill(0)
        (3..6).forEach { board[7 * 15 + it] = 1 }
        val block = GomokuRules.computerMove(board, GameDifficulty.HARD, Random(2))!!
        assertTrue(GomokuRules.winner(board, block, 1))
    }

    @Test fun sudokuPuzzlesHaveValidSolutionsAndPreserveClues() {
        for (difficulty in GameDifficulty.entries) {
            val puzzle = SudokuRules.create(difficulty, Random(12))
            assertTrue(puzzle.clues.count { it == 0 } >= 30)
            assertTrue(puzzle.solution.all { it in 1..9 })
            assertTrue(puzzle.solution.indices.none { SudokuRules.conflicts(puzzle.solution, it) })
            assertTrue(puzzle.clues.indices.all { puzzle.clues[it] == 0 || puzzle.clues[it] == puzzle.solution[it] })
        }
    }

    @Test fun chessInitialMoveTreeAndCheckmateAreLegal() {
        val initial = ChessRules.initial()
        val first = ChessRules.legalMoves(initial)
        assertEquals(20, first.size)
        assertEquals(400, first.sumOf { ChessRules.legalMoves(ChessRules.apply(initial, it)).size })
        val mate = listOf(ChessRules.Move(53, 45), ChessRules.Move(12, 28), ChessRules.Move(54, 38), ChessRules.Move(3, 39))
        var position = initial
        mate.forEach { move ->
            assertTrue(ChessRules.legalMoves(position).contains(move))
            position = ChessRules.apply(position, move)
        }
        assertTrue(ChessRules.checked(position))
        assertTrue(ChessRules.legalMoves(position).isEmpty())
    }

    @Test fun chessCastlingEnPassantAndPromotion() {
        val castleBoard = IntArray(64).apply { this[4] = -ChessRules.KING; this[60] = ChessRules.KING; this[63] = ChessRules.ROOK }
        val castle = ChessRules.Position(castleBoard)
        val move = ChessRules.Move(60, 62)
        assertTrue(ChessRules.legalMoves(castle).contains(move))
        val castled = ChessRules.apply(castle, move)
        assertEquals(ChessRules.ROOK, castled.board[61])
        assertEquals(ChessRules.KING, castled.board[62])
        val epBoard = IntArray(64).apply { this[4] = -6; this[60] = 6; this[28] = 1; this[27] = -1 }
        val ep = ChessRules.Position(epBoard, enPassant = 19)
        val epMove = ChessRules.Move(28, 19)
        assertTrue(ChessRules.legalMoves(ep).contains(epMove))
        assertEquals(0, ChessRules.apply(ep, epMove).board[27])
        val promote = ChessRules.Position(IntArray(64).apply { this[4] = -6; this[60] = 6; this[8] = 1 })
        val choices = ChessRules.legalMoves(promote).filter { it.from == 8 && it.to == 0 }
        assertEquals(setOf(2, 3, 4, 5), choices.map { it.promotion }.toSet())
    }

    @Test fun snakeGrowsAndCannotReverseIntoItself() {
        val original = SnakeState.start(Random(1)).copy(food = Cell(8, 7))
        val next = original.tick(Cell(-1, 0), Random(1))
        assertEquals(Cell(8, 7), next.body.first())
        assertEquals(4, next.body.size)
        assertEquals(1, next.score)
        val wall = next.copy(body = listOf(Cell(14, 7)))
        assertTrue(wall.tick(Cell(1, 0)).ended)
    }

    @Test fun blocksClearFilledRowsAndSpawnWithinTheBoard() {
        val board = IntArray(BlocksState.WIDTH * BlocksState.HEIGHT)
        val row = (BlocksState.HEIGHT - 1) * BlocksState.WIDTH
        (3 until BlocksState.WIDTH).forEach { board[row + it] = 1 }
        val game = BlocksState(board, listOf(Cell(0, 0), Cell(1, 0), Cell(2, 0)), Cell(0, BlocksState.HEIGHT - 1), 2)
        val next = game.fall(Random(1)).fall(Random(1))
        assertEquals(1, next.lines)
        assertTrue(next.board.all { it == 0 })
        assertTrue(next.active.all { it.inside(BlocksState.WIDTH, BlocksState.HEIGHT) })
    }

    @Test fun gomokuShowsWinningLineAndPlaysEitherColor() {
        val board = IntArray(225)
        (3..7).forEach { board[7 * 15 + it] = 1 }
        assertEquals((3..7).map { Cell(it, 7) }, GomokuRules.winningLine(board, Cell(5, 7), 1))
        board.fill(0)
        (3..6).forEach { board[2 * 15 + it] = 1 }
        // 컴퓨터가 흑일 때도 자기 다섯을 완성한다
        val win = GomokuRules.computerMove(board, GameDifficulty.NORMAL, Random(3), me = 1)!!
        assertTrue(GomokuRules.winner(board, win, 1))
        // 빈 판에서 흑(컴퓨터)은 가운데에 둔다
        assertEquals(Cell(7, 7), GomokuRules.computerMove(IntArray(225), GameDifficulty.HARD, me = 1))
    }

    @Test fun gomokuHardBlocksAnOpenThree() {
        val board = IntArray(225)
        listOf(5, 6, 7).forEach { board[7 * 15 + it] = 1 }
        board[0] = 2
        val move = GomokuRules.computerMove(board, GameDifficulty.HARD, Random(4))!!
        assertTrue("열린 셋의 끝을 막아야 해요: $move", move == Cell(4, 7) || move == Cell(8, 7))
    }

    @Test fun sudokuCandidatesAndHints() {
        val puzzle = SudokuRules.create(GameDifficulty.NORMAL, Random(7))
        val board = puzzle.clues.copyOf()
        val empty = board.indexOf(0)
        assertTrue(puzzle.solution[empty] in SudokuRules.candidates(board, empty))
        assertEquals(20, SudokuRules.peers(empty).size)
        val hint = SudokuRules.hintCell(board, puzzle)!!
        assertEquals(0, board[hint])
        // 틀린 숫자가 들어간 칸도 힌트 대상이다
        val wrong = (1..9).first { it != puzzle.solution[empty] }
        board[empty] = wrong
        assertEquals(empty, SudokuRules.hintCell(board, puzzle, prefer = empty))
        assertNull(SudokuRules.hintCell(puzzle.solution.copyOf(), puzzle))
    }

    @Test fun snakeBonusFoodAndObstacles() {
        var state = SnakeState.start(Random(5)).copy(eaten = 4, food = Cell(8, 7))
        state = state.tick(Cell(1, 0), Random(5))
        assertEquals(5, state.eaten)
        assertNotNull("먹이 5개째에 보너스가 나와요", state.bonus)
        assertEquals(SnakeState.BONUS_TICKS, state.bonusTicks)
        val bonus = state.copy(bonus = Cell(9, 7), bonusTicks = 10)
        val ate = bonus.tick(Cell(1, 0), Random(5))
        assertTrue(ate.ateBonus)
        assertEquals(bonus.score + SnakeState.BONUS_POINTS, ate.score)
        val expired = state.copy(bonus = Cell(0, 0), bonusTicks = 1).tick(Cell(0, 1), Random(5))
        assertNull("시간이 지나면 보너스가 사라져요", expired.bonus)
        for (seed in 0..20) {
            val hard = SnakeState.start(Random(seed), GameDifficulty.HARD)
            assertTrue(hard.obstacles.isNotEmpty())
            assertTrue("시작 줄은 비어 있어요", (0 until 15).none { Cell(it, 7) in hard.obstacles })
            assertFalse(hard.food in hard.obstacles)
        }
        val blocked = SnakeState.start(Random(1)).copy(obstacles = setOf(Cell(8, 7)))
        assertTrue(blocked.tick(Cell(1, 0)).ended)
    }

    @Test fun blocksNextGhostLevelAndCombo() {
        val start = BlocksState.start(Random(9))
        val upcoming = start.next
        val after = start.drop(Random(9))
        assertEquals(upcoming + 1, after.color)
        assertEquals(1, after.locks)
        assertTrue(start.ghost.all { it.inside(BlocksState.WIDTH, BlocksState.HEIGHT) })
        assertEquals(BlocksState.HEIGHT - 1, start.ghost.maxOf { it.y })
        val board = IntArray(BlocksState.WIDTH * BlocksState.HEIGHT)
        val row = (BlocksState.HEIGHT - 1) * BlocksState.WIDTH
        (3 until BlocksState.WIDTH).forEach { board[row + it] = 1 }
        val piece = listOf(Cell(0, 0), Cell(1, 0), Cell(2, 0))
        val single = BlocksState(board, piece, Cell(0, BlocksState.HEIGHT - 1), 1, lines = 9).fall(Random(1)).fall(Random(1))
        assertEquals(10, single.lines)
        assertEquals(3, single.level)
        assertEquals(1, single.lastCleared)
        assertEquals(1, single.combo)
        assertEquals(5 + 100 * 2, single.score) // 지우기 전 레벨 2 기준
        val second = BlocksState(board, piece, Cell(0, BlocksState.HEIGHT - 1), 1, combo = 1).fall(Random(1)).fall(Random(1))
        assertEquals(2, second.combo)
        assertEquals(5 + 100 + 50, second.score)
    }

    @Test fun chessCapturedPiecesAndHardSearchIsQuickAndSensible() {
        val board = ChessRules.initial().board.copyOf().apply { this[59] = 0; this[8] = 0; this[9] = 0 }
        val (white, black) = ChessRules.capturedPieces(ChessRules.Position(board))
        assertEquals(listOf(ChessRules.QUEEN), white)
        assertEquals(listOf(ChessRules.PAWN, ChessRules.PAWN), black)
        // 한 수 메이트가 있으면 찾는다 (백: 퀸 f3, 비숍 c4 → f7 메이트)
        val mateBoard = IntArray(64).apply {
            this[4] = -ChessRules.KING; this[3] = -ChessRules.QUEEN; this[5] = -ChessRules.BISHOP
            this[11] = -ChessRules.PAWN; this[12] = -ChessRules.PAWN; this[8] = -ChessRules.PAWN
            this[34] = ChessRules.BISHOP; this[45] = ChessRules.QUEEN; this[60] = ChessRules.KING
        }
        val matePosition = ChessRules.Position(mateBoard)
        assertFalse(ChessRules.checked(matePosition, -1))
        for (difficulty in listOf(GameDifficulty.NORMAL, GameDifficulty.HARD)) {
            val mate = ChessRules.apply(matePosition, ChessRules.computerMove(matePosition, difficulty, Random(1))!!)
            assertTrue("$difficulty 는 메이트를 둬야 해요", ChessRules.checked(mate) && ChessRules.legalMoves(mate).isEmpty())
        }
        // 공짜로 퀸을 내주지 않는다: 흑 퀸이 지키는 칸으로 백 퀸을 옮기지 않는다
        var opening = ChessRules.initial()
        listOf(ChessRules.Move(52, 36), ChessRules.Move(12, 28)).forEach { opening = ChessRules.apply(opening, it) }
        repeat(3) { seed ->
            val move = ChessRules.computerMove(opening, GameDifficulty.HARD, Random(seed))!!
            val reply = ChessRules.legalMoves(ChessRules.apply(opening, move))
            val hangs = opening.board[move.from] == ChessRules.QUEEN && reply.any { it.to == move.to }
            assertFalse("퀸을 바로 잡히는 칸에 두면 안 돼요: $move", hangs)
        }
        // 보통 중반 형태에서 어려움 AI가 몇 초 안에 둔다
        var position = ChessRules.initial()
        listOf(ChessRules.Move(52, 36), ChessRules.Move(12, 28), ChessRules.Move(62, 45), ChessRules.Move(1, 18),
            ChessRules.Move(61, 34), ChessRules.Move(6, 21)).forEach { position = ChessRules.apply(position, it) }
        val started = System.nanoTime()
        ChessRules.computerMove(position, GameDifficulty.HARD, Random(1))
        val seconds = (System.nanoTime() - started) / 1e9
        assertTrue("어려움 AI가 너무 오래 걸려요: $seconds 초", seconds < 6.0)
        println("chess hard move: %.2f s".format(seconds))
    }

    @Test fun blocksLandingDelayAndHold() {
        val board = IntArray(BlocksState.WIDTH * BlocksState.HEIGHT)
        val piece = listOf(Cell(0, 0), Cell(1, 0), Cell(2, 0))
        val landed = BlocksState(board, piece, Cell(0, BlocksState.HEIGHT - 1), 1).fall(Random(1))
        assertTrue("바닥에 닿으면 한 박자 기다려요", landed.grounded)
        assertEquals(0, landed.locks)
        val slid = landed.move(1)
        assertEquals(Cell(1, BlocksState.HEIGHT - 1), slid.origin)
        assertEquals(1, slid.fall(Random(1)).locks)
        val start = BlocksState.start(Random(2))
        val held = start.hold(Random(2))
        assertEquals(start.color - 1, held.held)
        assertEquals(start.next + 1, held.color)
        assertFalse(held.canHold)
        assertSame(held, held.hold(Random(2)))
        val swapped = held.drop(Random(2)).hold(Random(2))
        assertEquals(start.color, swapped.color)
    }

    @Test fun gomokuRenjuDoubleThreeIsForbiddenForBlack() {
        val board = IntArray(225)
        // 가로 ●●_ 와 세로 ●●_ 가 (7,7)에서 만나면 3-3
        board[7 * 15 + 5] = 1; board[7 * 15 + 6] = 1
        board[5 * 15 + 7] = 1; board[6 * 15 + 7] = 1
        assertTrue(GomokuRules.forbidden(board, Cell(7, 7)))
        assertFalse(GomokuRules.forbidden(board, Cell(9, 9)))
        val move = GomokuRules.computerMove(board, GameDifficulty.HARD, Random(1), me = 1, renju = true)!!
        assertNotEquals(Cell(7, 7), move)
    }

    @Test fun gomokuOnlyForbidsThreesThatCanBecomeAnOpenFour() {
        val board = IntArray(225)
        val center = Cell(7, 7)
        // Two gaps span five intersections. A single move cannot make four consecutive stones.
        listOf(Cell(4, 7), Cell(8, 7), Cell(7, 4), Cell(7, 8)).forEach { board[it.index(15)] = 1 }
        assertFalse(GomokuRules.forbidden(board, center))
        // A one-gap three, in both directions, can become two genuine open fours.
        board.fill(0)
        listOf(Cell(5, 7), Cell(8, 7), Cell(7, 5), Cell(7, 8)).forEach { board[it.index(15)] = 1 }
        assertTrue(GomokuRules.forbidden(board, center))
        board[7 * 15 + 4] = 2 // Block the horizontal opening.
        assertFalse(GomokuRules.forbidden(board, center))
    }

    @Test fun chessPromotionIsNotACaptureAndChangesMaterialLead() {
        val board = ChessRules.initial().board.copyOf().apply {
            this[48] = 0
            this[16] = this[8]
            this[8] = ChessRules.PAWN
            this[24] = this[0]
            this[0] = 0
        }
        val position = ChessRules.Position(board, castle = 0)
        val promotion = ChessRules.Move(8, 0, ChessRules.QUEEN)
        assertTrue(promotion in ChessRules.legalMoves(position))
        assertEquals(emptyList<Int>() to emptyList<Int>(), ChessRules.capturedPieces(position))
        val promoted = ChessRules.apply(position, promotion)
        assertEquals(ChessRules.capturedPieces(position), ChessRules.capturedPieces(promoted))
        assertEquals(8, ChessRules.materialLead(promoted))
        // Capturing a promoted piece records its actual type, rather than reconstructing the count.
        val capture = ChessRules.Position(IntArray(64).apply {
            this[4] = -ChessRules.KING; this[60] = ChessRules.KING
            this[0] = ChessRules.QUEEN; this[1] = -ChessRules.ROOK
        }, turn = -1, castle = 0, whiteLost = emptyList(), blackLost = emptyList())
        val reply = ChessRules.Move(1, 0)
        assertTrue(reply in ChessRules.legalMoves(capture))
        assertEquals(listOf(ChessRules.QUEEN) to emptyList<Int>(), ChessRules.capturedPieces(ChessRules.apply(capture, reply)))
    }

    @Test fun chessNotation() {
        var p = ChessRules.initial()
        fun play(from: Int, to: Int, expected: String) {
            val move = ChessRules.Move(from, to)
            assertEquals(expected, ChessRules.notation(p, move))
            p = ChessRules.apply(p, move)
        }
        play(52, 36, "e4"); play(12, 28, "e5"); play(62, 45, "Nf3"); play(1, 18, "Nc6")
        play(61, 34, "Bc4"); play(6, 21, "Nf6"); play(45, 28, "Nxe5"); play(18, 28, "Nxe5")
        val castle = ChessRules.Position(IntArray(64).apply { this[4] = -6; this[60] = 6; this[63] = 4 })
        assertEquals("O-O", ChessRules.notation(castle, ChessRules.Move(60, 62)))
        val promote = ChessRules.Position(IntArray(64).apply { this[7] = -6; this[60] = 6; this[8] = 1 })
        assertEquals("a8=Q+", ChessRules.notation(promote, ChessRules.Move(8, 0, ChessRules.QUEEN)))
    }
}
