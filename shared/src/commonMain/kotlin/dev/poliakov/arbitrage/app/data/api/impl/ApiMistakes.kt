package dev.poliakov.arbitrage.app.data.api.impl

//First = mistake from API
//Second = correct along exchanges

internal fun String.correctLbankTokenNameIfMistake(mistakes: List<Pair<String, String>>): String {
    val mistakePair = mistakes.find { it.first == this }
    return mistakePair?.second ?: this
}

internal fun String.reverseCorrectLbankTokenNameIfMistake(mistakes: List<Pair<String, String>>): String {
    val mistakePair = mistakes.find { it.second == this }
    return mistakePair?.first ?: this
}

internal fun String.correctMexcTokenNameIfMistake(mistakes: List<Pair<String, String>>): String {
    val mistakePair = mistakes.find { it.first == this }
    return mistakePair?.second ?: this
}

internal fun String.reverseCorrectMexcTokenNameIfMistake(mistakes: List<Pair<String, String>>): String {
    val mistakePair = mistakes.find { it.second == this }
    return mistakePair?.first ?: this
}
