package com.decideit.app.domain.random

data class BunnyMove(
    val from: Int,
    val landed: Int,
    val to: Int,
    val snake: Boolean,
    val won: Boolean,
)

object BunnyRaceRules {
    const val FINISH = 100
    const val MAX_PLAYERS = 10

    val snakes: Map<Int, Int> = mapOf(
        14 to 4,
        28 to 12,
        55 to 35,
        76 to 54,
    )

    fun move(from: Int, dice: Int): BunnyMove {
        val safeDice = dice.coerceIn(1, 6)
        val landed = (from + safeDice).coerceAtMost(FINISH)
        val tail = snakes[landed]
        val to = tail ?: landed
        return BunnyMove(
            from = from,
            landed = landed,
            to = to,
            snake = tail != null,
            won = to >= FINISH,
        )
    }
}

object TeamRoles {
    fun sharerIndex(teamCount: Int, starterIndex: Int, pick: Int): Int {
        if (teamCount <= 1) return 0
        val others = (0 until teamCount).filter { it != starterIndex }
        return others[pick.mod(others.size)]
    }
}

class TicTacToeGame {
    val cells = IntArray(9)
    var xTurn: Boolean = true
        private set
    var winner: Int = 0
        private set
    var draw: Boolean = false
        private set

    fun reset() {
        cells.fill(0)
        xTurn = true
        winner = 0
        draw = false
    }

    fun play(index: Int): Boolean {
        if (index !in 0..8 || cells[index] != 0 || winner != 0 || draw) return false
        cells[index] = if (xTurn) 1 else 2
        winner = findWinner()
        draw = winner == 0 && cells.all { it != 0 }
        if (winner == 0 && !draw) xTurn = !xTurn
        return true
    }

    private fun findWinner(): Int {
        val lines = arrayOf(
            intArrayOf(0, 1, 2), intArrayOf(3, 4, 5), intArrayOf(6, 7, 8),
            intArrayOf(0, 3, 6), intArrayOf(1, 4, 7), intArrayOf(2, 5, 8),
            intArrayOf(0, 4, 8), intArrayOf(2, 4, 6),
        )
        for (line in lines) {
            val a = cells[line[0]]
            if (a != 0 && a == cells[line[1]] && a == cells[line[2]]) return a
        }
        return 0
    }
}

object PartyPrompts {
    val truths = listOf(
        "What is the funniest thing that happened to you this week?",
        "Who in this room would you trust with a secret?",
        "What is a snack you could eat every day?",
        "What song is stuck in your head right now?",
        "What is your most useless talent?",
        "If you could swap lives with anyone here for a day, who would it be?",
        "What is the nicest compliment you ever got?",
        "What cartoon character are you most like?",
    )
    val dares = listOf(
        "Do your best bunny hop across the room.",
        "Speak in a cartoon voice for the next minute.",
        "Strike a superhero pose and hold it for 10 seconds.",
        "Make everyone laugh without saying a word.",
        "Sing the chorus of any song you know.",
        "Walk like a fashion model to the door and back.",
        "Give a dramatic weather report for this room.",
        "Do five silly dance moves in a row.",
    )
    val yesLines = listOf(
        "Yes! Go for it.",
        "Yes, the stars say yes.",
        "Absolutely yes.",
        "Yes, today is the day.",
    )
    val noLines = listOf(
        "No, not this time.",
        "No, wait a little.",
        "Nope, try another idea.",
        "No, save it for later.",
    )
}
