package com.decideit.app.core.ui

fun resultIcon(result: String, source: String): String = when (result.trim().lowercase()) {
    "pizza" -> "🍕"
    "sushi" -> "🍣"
    "burger", "burgers" -> "🍔"
    "salad" -> "🥗"
    "tacos" -> "🌮"
    "pasta" -> "🍝"
    "heads", "tails" -> "🪙"
    "yes" -> "✅"
    "no" -> "❌"
    else -> when {
        source.contains("dice", true) -> "🎲"
        source.contains("movie", true) -> "🎬"
        source.contains("name", true) -> "👤"
        source.contains("number", true) -> "🔢"
        else -> "🎉"
    }
}
