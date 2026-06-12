package dev.poliakov.arbitrage.extensions

import java.util.regex.Pattern

/**
 * ^ - начало строки
 * $ - конец строки
 * . - любой символ
 * \s - пробел
 * \d - любая цифра [0-9]
 * \D - любой не цифровой символ
 * [0-1], [123] - любой из группы симвлолов
 * [^0-1] - любой кроме перечисленных
 * \n - начало новой строки
 * \\ - убирает специальное значение спец символов (^, $ и т.д.)
 * Квантификаторы:
 * * - ноль или более
 * + - один или более
 * ? - ноль или один
 * {n} - n раз
 * {n,m} - от n до m раз
 * ".+" - жадный режим
 * ".++" - сверхжадный режим
 * ".+?" - ленивый режим
 */
@Throws(NothingMatchedSearchParameters::class)
fun String.search(
    start: String,
    end: String,
    include: Boolean,
    onlyFirst: Boolean,
): List<String> {
    return internalSearch(this, start, end, include, onlyFirst)
}

@Throws(NothingMatchedSearchParameters::class)
fun String.searchFirst(start: String, end: String, include: Boolean = false): String {
    return internalSearch(this, start, end, include, true)
        .firstOrNull()
        ?: kotlin.run {
            val target = if (this.length >= 100) {
                "${this.substring(0..100)}..."
            } else {
                this
            }
            throw NothingMatchedSearchParameters(
                "start: $start, end: $end.\n" +
                        "Target string: $target",
            )
        }
}

//@Throws(NothingMatchedSearchParameters::class)
//fun String.searchFirst(start: String, end: String): String {
//    return internalSearch(this, start, end, false, true)
//        .firstOrNull()
//        ?: run {
//            throw NothingMatchedSearchParameters(
//                "start: $start, end: $end.\n" +
//                        "Target string: $this",
//            )
//        }
//}

fun String.searchOrNull(start: String, end: String): String? {
    return try {
        this.searchFirst(start, end)
    } catch (e: NothingMatchedSearchParameters) {
        null
    }
}

private fun internalSearch(
    target: String,
    begin: String,
    end: String,
    include: Boolean,
    onlyFirst: Boolean,
): MutableList<String> {
    var target = target
    val list = ArrayList<String>()
    val pattern = Pattern.compile("$begin.*?$end")
    target = target
        .replace("\\t".toRegex(), "\\\\t")
        .replace("\\n".toRegex(), "\\\\n")
        .replace("\\r".toRegex(), "\\\\r")
    val matcher = pattern.matcher(target)
    var result: String
    while (matcher.find()) {
        if (include) {
            result = target.substring(matcher.start(), matcher.end())
        } else {
            result = matcher.group()
            result = result.replaceFirst(begin.toRegex(), "")
            result = result.replaceFirst(end.toRegex(), "")
        }
        list.add(result)
        if (onlyFirst) break
    }
    return list
}

@Throws(NothingMatchedStringPartParameters::class)
fun String.stringPartLeft(delimiter: String): String {
    return privateStringPart(this, delimiter)
        .firstOrNull() ?: kotlin.run {
        val target = if (this.length >= 100) {
            "${this.substring(0..100)}..."
        } else {
            this
        }
        throw NothingMatchedStringPartParameters(
            "Left part of string is empty for delimetr $delimiter." +
                    "Target: $target",
        )
    }
}

fun String.stringPartRight(delimiter: String): String {
    val words = privateStringPart(this, delimiter)
    if (words.size < 2) {
        val target = if (this.length >= 100) {
            "${this.substring(0..100)}..."
        } else {
            this
        }
        throw NothingMatchedStringPartParameters(
            "Right part of string is empty for delimetr $delimiter." +
                    "Target: $target",
        )
    }
    var word = words[1]
    var i = 2
    while (words.size > i) {
        word = word + delimiter + words[i]
        i++
    }
    return word
}

fun String.stringPart(delimiter: String): List<String> {
    return privateStringPart(this, delimiter)
}

private fun privateStringPart(target: String, delimiter: String): List<String> {
    return Pattern.compile(delimiter).split(target).toList()
}

class NothingMatchedSearchParameters(message: String) : Exception(message)

class NothingMatchedStringPartParameters(message: String) : Exception(message)


