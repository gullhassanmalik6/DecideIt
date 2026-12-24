package com.decideit.app.domain.random

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GameRulesTest {
    @Test
    fun bunnyMovesAndSnakesOnlyWhenLanding() {
        val pass = BunnyRaceRules.move(12, 3)
        assertEquals(15, pass.to)
        assertFalse(pass.snake)

        val snake = BunnyRaceRules.move(10, 4)
        assertEquals(14, snake.landed)
        assertEquals(4, snake.to)
        assertTrue(snake.snake)

        val finish = BunnyRaceRules.move(97, 6)
        assertEquals(100, finish.to)
        assertTrue(finish.won)
        assertEquals(4, BunnyRaceRules.snakes.size)
    }

    @Test
    fun sharerIsNeverTheStarter() {
        repeat(8) { starter ->
            val sharer = TeamRoles.sharerIndex(4, starter % 4, starter)
            assertNotEquals(starter % 4, sharer)
        }
    }

    @Test
    fun ticTacToeDetectsWinAndDraw() {
        val game = TicTacToeGame()
        assertTrue(game.play(0))
        assertTrue(game.play(3))
        assertTrue(game.play(1))
        assertTrue(game.play(4))
        assertTrue(game.play(2))
        assertEquals(1, game.winner)

        game.reset()
        val drawMoves = intArrayOf(0, 1, 2, 4, 3, 5, 7, 6, 8)
        drawMoves.forEach { assertTrue(game.play(it)) }
        assertTrue(game.draw)
        assertEquals(0, game.winner)
    }

    @Test
    fun coinCanLandOnBothSides() {
        var next = 0
        val random = ToolRandom(com.decideit.app.domain.spin.IntRandom { until -> next++ % until })
        val sides = List(20) { random.coin() }.toSet()
        assertTrue(sides.contains(CoinSide.HEADS))
        assertTrue(sides.contains(CoinSide.TAILS))
    }
}
