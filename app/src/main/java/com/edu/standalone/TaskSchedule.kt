package com.edu.standalone

import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

/** Reads existing server records as well as the editor's ISO date and time format. */
internal fun scheduledDate(value: String, today: LocalDate = LocalDate.now()): LocalDate? {
    val text = value.trim()
    if (Regex("^Сегодня(?:$|[\\s,])", RegexOption.IGNORE_CASE).containsMatchIn(text)) return today
    if (Regex("^Завтра(?:$|[\\s,])", RegexOption.IGNORE_CASE).containsMatchIn(text)) {
        return today.plusDays(1)
    }
    val token = Regex("^(\\d{4}-\\d{2}-\\d{2}|\\d{2}\\.\\d{2}\\.\\d{4})(?:\\b|T)")
        .find(text)
        ?.groupValues
        ?.get(1) ?: return null
    val format = if (token.contains('.')) {
        DateTimeFormatter.ofPattern("dd.MM.uuuu").withResolverStyle(ResolverStyle.STRICT)
    } else {
        DateTimeFormatter.ISO_LOCAL_DATE
    }
    return runCatching { LocalDate.parse(token, format) }.getOrNull()
}

internal fun scheduledTime(value: String): LocalTime? {
    val token = Regex("(?<!\\d)([01]?\\d|2[0-3]):([0-5]\\d)(?!\\d)").find(value) ?: return null
    return LocalTime.of(token.groupValues[1].toInt(), token.groupValues[2].toInt())
}

/** A missing date stays missing; selecting a clock time must not silently schedule today. */
internal fun scheduleValue(date: LocalDate?, time: LocalTime?): String = listOfNotNull(
    date?.toString(),
    time?.format(DateTimeFormatter.ofPattern("HH:mm"))
).joinToString(" ")
