package com.example.smrithi001.domain.parser

import com.example.smrithi001.domain.extensibility.NaturalLanguageReminderParser
import com.example.smrithi001.domain.extensibility.ParsedTaskIntent
import com.example.smrithi001.domain.model.Recurrence
import com.example.smrithi001.domain.model.TaskPriority
import java.time.DateTimeException
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.Month
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters

interface ReminderParser : NaturalLanguageReminderParser {
    suspend fun parse(
        input: String,
        source: String = "text",
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): ReminderParseResult
}

class IntelligentReminderParser : ReminderParser {

    companion object {
        private val MONTH_MAP = mapOf(
            "january" to Month.JANUARY, "jan" to Month.JANUARY,
            "february" to Month.FEBRUARY, "feb" to Month.FEBRUARY,
            "march" to Month.MARCH, "mar" to Month.MARCH,
            "april" to Month.APRIL, "apr" to Month.APRIL,
            "may" to Month.MAY,
            "june" to Month.JUNE, "jun" to Month.JUNE,
            "july" to Month.JULY, "jul" to Month.JULY,
            "august" to Month.AUGUST, "aug" to Month.AUGUST,
            "september" to Month.SEPTEMBER, "sep" to Month.SEPTEMBER, "sept" to Month.SEPTEMBER,
            "october" to Month.OCTOBER, "oct" to Month.OCTOBER,
            "november" to Month.NOVEMBER, "nov" to Month.NOVEMBER,
            "december" to Month.DECEMBER, "dec" to Month.DECEMBER
        )

        private val DAY_MAP = mapOf(
            "monday" to DayOfWeek.MONDAY, "mon" to DayOfWeek.MONDAY,
            "tuesday" to DayOfWeek.TUESDAY, "tue" to DayOfWeek.TUESDAY, "tues" to DayOfWeek.TUESDAY,
            "wednesday" to DayOfWeek.WEDNESDAY, "wed" to DayOfWeek.WEDNESDAY,
            "thursday" to DayOfWeek.THURSDAY, "thu" to DayOfWeek.THURSDAY, "thur" to DayOfWeek.THURSDAY, "thurs" to DayOfWeek.THURSDAY,
            "friday" to DayOfWeek.FRIDAY, "fri" to DayOfWeek.FRIDAY,
            "saturday" to DayOfWeek.SATURDAY, "sat" to DayOfWeek.SATURDAY,
            "sunday" to DayOfWeek.SUNDAY, "sun" to DayOfWeek.SUNDAY
        )

        private val NUMBER_WORDS = mapOf(
            "a" to 1L, "an" to 1L, "one" to 1L, "two" to 2L, "three" to 3L,
            "four" to 4L, "five" to 5L, "six" to 6L, "seven" to 7L, "eight" to 8L,
            "nine" to 9L, "ten" to 10L, "eleven" to 11L, "twelve" to 12L,
            "thirteen" to 13L, "fourteen" to 14L, "fifteen" to 15L, "twenty" to 20L,
            "thirty" to 30L, "forty" to 40L, "forty-five" to 45L, "fifty" to 50L, "sixty" to 60L
        )

        private const val NUM_OR_WORD_PATTERN =
            """\d+|a|an|one|two|three|four|five|six|seven|eight|nine|ten|eleven|twelve|thirteen|fourteen|fifteen|twenty|thirty|forty-five|forty|fifty|sixty"""

        private const val DURATION_UNIT_PATTERN =
            """minute|minutes|min|mins|hour|hours|hr|hrs|day|days|week|weeks"""

        private val IN_DURATION_NUM_REGEX = Regex(
            """\b(?:in\s+the\s+next|the\s+next|next|within|in|after)\s+($NUM_OR_WORD_PATTERN)\s*($DURATION_UNIT_PATTERN)\b""",
            RegexOption.IGNORE_CASE
        )
        private val DURATION_FROM_NOW_REGEX = Regex(
            """\b($NUM_OR_WORD_PATTERN)\s*($DURATION_UNIT_PATTERN)\s+(?:from\s+now|later)\b""",
            RegexOption.IGNORE_CASE
        )
        private val IN_DURATION_WORD_REGEX = Regex(
            """\b(?:in\s+the\s+next|the\s+next|next|within|in|after)\s+(half\s+an?\s+hour|half\s+hour)\b""",
            RegexOption.IGNORE_CASE
        )

        private val EVERY_WEEKDAY_REGEX = Regex("""\b(?:on\s+)?(?:every\s+)?weekdays?\b""", RegexOption.IGNORE_CASE)
        private val EVERY_DAY_REGEX = Regex("""\bevery\s+day\b|\bdaily\b""", RegexOption.IGNORE_CASE)
        private val EVERY_WEEK_REGEX = Regex("""\bevery\s+week\b|\bweekly\b""", RegexOption.IGNORE_CASE)
        private val EVERY_N_DAYS_REGEX = Regex("""\bevery\s+(\d+)\s+days?\b""", RegexOption.IGNORE_CASE)
        private val ON_DAY_OF_MONTH_REGEX = Regex(
            """\bon\s+(?:the\s+)?(\d{1,2})(?:st|nd|rd|th)?\s+of\s+every\s+month\b""",
            RegexOption.IGNORE_CASE
        )
        private val EVERY_MONTH_REGEX = Regex("""\bevery\s+month\b|\bmonthly\b""", RegexOption.IGNORE_CASE)
        private val EVERY_WEEKDAYS_LIST_REGEX = Regex(
            """\bevery\s+((?:monday|mon|tuesday|tue|tues|wednesday|wed|thursday|thu|thur|thurs|friday|fri|saturday|sat|sunday|sun)(?:\s*(?:,|and)\s*(?:monday|mon|tuesday|tue|tues|wednesday|wed|thursday|thu|thur|thurs|friday|fri|saturday|sat|sunday|sun))*)\b""",
            RegexOption.IGNORE_CASE
        )

        private val MONTH_DAY_REGEX = Regex(
            """\b(january|jan|february|feb|march|mar|april|apr|may|june|jun|july|jul|august|aug|september|sept|sep|october|oct|november|nov|december|dec)\s+(\d{1,2})(?:st|nd|rd|th)?(?:\s*,?\s*(\d{4}))?\b""",
            RegexOption.IGNORE_CASE
        )
        private val DAY_MONTH_REGEX = Regex(
            """\b(\d{1,2})(?:st|nd|rd|th)?\s+(?:of\s+)?(january|jan|february|feb|march|mar|april|apr|may|june|jun|july|jul|august|aug|september|sept|sep|october|oct|november|nov|december|dec)(?:\s*,?\s*(\d{4}))?\b""",
            RegexOption.IGNORE_CASE
        )
        private val SLASH_DATE_REGEX = Regex("""\b(\d{1,2})/(\d{1,2})/(\d{4})\b""")
        private val ISO_DATE_REGEX = Regex("""\b(\d{4})-(\d{1,2})-(\d{1,2})\b""")

        private val DAY_AFTER_TOMORROW_REGEX = Regex("""\bday\s+after\s+tomorrow\b""", RegexOption.IGNORE_CASE)
        private val TOMORROW_REGEX = Regex("""\btomorrow\b""", RegexOption.IGNORE_CASE)
        private val TODAY_REGEX = Regex("""\btoday\b""", RegexOption.IGNORE_CASE)
        private val TONIGHT_REGEX = Regex("""\btonight\b""", RegexOption.IGNORE_CASE)
        private val NAMED_WEEKDAY_REGEX = Regex(
            """\b(next\s+|this\s+)?(monday|tuesday|wednesday|thursday|friday|saturday|sunday)\b""",
            RegexOption.IGNORE_CASE
        )

        private val TIME_AM_PM_REGEX = Regex(
            """\b(?:at\s+)?(\d{1,2})(?::(\d{2}))?\s*(a\.?m\.?|p\.?m\.?)\b""",
            RegexOption.IGNORE_CASE
        )
        private val TIME_PART_OF_DAY_REGEX = Regex(
            """\b(?:at\s+)?(\d{1,2})(?::(\d{2}))?\s+(?:in\s+the\s+(morning|afternoon|evening|night)|tonight)\b""",
            RegexOption.IGNORE_CASE
        )
        private val TIME_24H_REGEX = Regex("""\b(?:at\s+)?(\d{1,2}):(\d{2})\b""", RegexOption.IGNORE_CASE)
        private val TIME_BARE_HOUR_REGEX = Regex("""\bat\s+(\d{1,2})\b(?!\s*(?:am|pm|a\.m\.|p\.m\.|:))""", RegexOption.IGNORE_CASE)
        private val NOON_REGEX = Regex("""\b(?:at\s+)?noon\b""", RegexOption.IGNORE_CASE)
        private val MIDNIGHT_REGEX = Regex("""\b(?:at\s+)?midnight\b""", RegexOption.IGNORE_CASE)
        private val PART_OF_DAY_REGEX = Regex(
            """\b(?:in\s+the\s+|this\s+|tomorrow\s+)?(morning|afternoon|evening)\b""",
            RegexOption.IGNORE_CASE
        )

        private val URGENT_REGEX = Regex("""\b(urgent|critical|asap|immediately|emergency)\b""", RegexOption.IGNORE_CASE)
        private val HIGH_PRIORITY_REGEX = Regex("""\b(high\s+priority|very\s+important|important)\b""", RegexOption.IGNORE_CASE)
        private val MEDIUM_PRIORITY_REGEX = Regex("""\b(medium\s+priority|normal\s+priority)\b""", RegexOption.IGNORE_CASE)
        private val LOW_PRIORITY_REGEX = Regex("""\b(low\s+priority|not\s+important)\b""", RegexOption.IGNORE_CASE)

        private val FILLER_PREFIX_REGEX = Regex(
            """^(?:please\s+)?(?:can\s+you\s+)?(?:i\s+would\s+like\s+to\s+remind(?:\s+(?:me|myself))?(?:\s+that)?(?:\s+|$)|set\s+a\s+reminder\s+(?:to|for|about|that)(?:\s+|$)|remind\s+me\s+(?:to|about|for|that)(?:\s+|$)|remind\s+me(?:\s+|$)|remember\s+to(?:\s+|$)|don'?t\s+forget\s+to(?:\s+|$)|that\s+i\s+(?:need|have|want)\s+to(?:\s+|$)|i\s+(?:need|have|want)\s+to(?:\s+|$)|need\s+to(?:\s+|$))""",
            RegexOption.IGNORE_CASE
        )
        private val LEADING_CONNECTOR_REGEX = Regex("""^(?:to|about|for|at|on|in)\s+""", RegexOption.IGNORE_CASE)
        private val TRAILING_CONNECTOR_REGEX = Regex("""\s+(?:at|on|in|to|for|by)$""", RegexOption.IGNORE_CASE)
    }

    override suspend fun parseUtterance(utterance: String, nowMillis: Long): ParsedTaskIntent {
        val result = parse(utterance, source = "voice", nowMillis = nowMillis, zoneId = ZoneId.systemDefault())
        val s = result.schema
        return ParsedTaskIntent(
            title = s.title,
            scheduledDateTimeMillis = s.scheduledAtMillis ?: (nowMillis + 3_600_000L),
            recurrence = s.recurrence.type,
            customIntervalDays = s.recurrence.intervalDays,
            priority = s.priority,
            reminderMode = s.reminderMode
        )
    }

    override suspend fun parse(
        input: String,
        source: String,
        nowMillis: Long,
        zoneId: ZoneId
    ): ReminderParseResult {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) {
            val emptySchema = ParsedReminderSchema(
                title = "",
                description = "",
                date = null,
                time = null,
                timezone = zoneId.id,
                priority = TaskPriority.MEDIUM,
                recurrence = RecurrenceRule(),
                source = source,
                transcript = input,
                confidence = ParserConfidence(0f, 0f, 0f, 0.5f, 0f),
                scheduledAtMillis = null
            )
            return ReminderParseResult(emptySchema, AmbiguityPrompt.MissingSchedule, isHighConfidence = false)
        }

        val now = Instant.ofEpochMilli(nowMillis).atZone(zoneId)
        val matchedSpans = mutableListOf<IntRange>()

        // 1. Priority extraction
        var priority = TaskPriority.MEDIUM
        var priorityConf = 0.70f
        when {
            URGENT_REGEX.containsMatchIn(trimmed) -> {
                priority = TaskPriority.URGENT
                priorityConf = 0.98f
                URGENT_REGEX.findAll(trimmed).forEach { matchedSpans += it.range }
            }
            HIGH_PRIORITY_REGEX.containsMatchIn(trimmed) -> {
                priority = TaskPriority.HIGH
                priorityConf = 0.97f
                HIGH_PRIORITY_REGEX.findAll(trimmed).forEach { matchedSpans += it.range }
            }
            LOW_PRIORITY_REGEX.containsMatchIn(trimmed) -> {
                priority = TaskPriority.LOW
                priorityConf = 0.97f
                LOW_PRIORITY_REGEX.findAll(trimmed).forEach { matchedSpans += it.range }
            }
            MEDIUM_PRIORITY_REGEX.containsMatchIn(trimmed) -> {
                priority = TaskPriority.MEDIUM
                priorityConf = 0.97f
                MEDIUM_PRIORITY_REGEX.findAll(trimmed).forEach { matchedSpans += it.range }
            }
        }

        // 2. Relative duration ("in 30 minutes", "after an hour", "in 3 days")
        var resolvedDate: LocalDate? = null
        var resolvedTime: LocalTime? = null
        var hasExplicitDate = false
        var hasExplicitTime = false
        var isRelativeDuration = false

        val durNumMatch = IN_DURATION_NUM_REGEX.find(trimmed)
            ?: DURATION_FROM_NOW_REGEX.find(trimmed)
        val durWordMatch = if (durNumMatch == null) IN_DURATION_WORD_REGEX.find(trimmed) else null

        if (durNumMatch != null) {
            matchedSpans += durNumMatch.range
            val rawAmount = durNumMatch.groupValues[1].lowercase()
            val amount = rawAmount.toLongOrNull() ?: NUMBER_WORDS[rawAmount] ?: 1L
            val unit = durNumMatch.groupValues[2].lowercase()
            val targetZdt = when {
                unit.startsWith("w") -> now.plusWeeks(amount)
                unit.startsWith("d") -> now.plusDays(amount)
                unit.startsWith("h") -> now.plusHours(amount)
                else -> now.plusMinutes(amount)
            }.withNano(0)
            resolvedDate = targetZdt.toLocalDate()
            resolvedTime = targetZdt.toLocalTime()
            hasExplicitDate = true
            hasExplicitTime = true
            isRelativeDuration = true
        } else if (durWordMatch != null) {
            matchedSpans += durWordMatch.range
            val targetZdt = now.plusMinutes(30).withNano(0)
            resolvedDate = targetZdt.toLocalDate()
            resolvedTime = targetZdt.toLocalTime()
            hasExplicitDate = true
            hasExplicitTime = true
            isRelativeDuration = true
        }

        // 3. Recurrence extraction
        var recurrence = RecurrenceRule()
        val onDayOfMonthMatch = ON_DAY_OF_MONTH_REGEX.find(trimmed)
        val everyWeekdaysListMatch = EVERY_WEEKDAYS_LIST_REGEX.find(trimmed)
        val everyNDaysMatch = EVERY_N_DAYS_REGEX.find(trimmed)

        when {
            EVERY_WEEKDAY_REGEX.containsMatchIn(trimmed) -> {
                EVERY_WEEKDAY_REGEX.findAll(trimmed).forEach { matchedSpans += it.range }
                recurrence = RecurrenceRule(type = Recurrence.WEEKDAYS)
                if (!hasExplicitDate) {
                    var d = now.toLocalDate()
                    while (d.dayOfWeek == DayOfWeek.SATURDAY || d.dayOfWeek == DayOfWeek.SUNDAY) {
                        d = d.plusDays(1)
                    }
                    resolvedDate = d
                    hasExplicitDate = true
                }
            }
            everyWeekdaysListMatch != null -> {
                matchedSpans += everyWeekdaysListMatch.range
                val rawList = everyWeekdaysListMatch.groupValues[1].lowercase()
                val days = DAY_MAP.entries
                    .filter { (k, _) -> Regex("""\b$k\b""").containsMatchIn(rawList) }
                    .map { it.value }
                    .distinct()
                    .sortedBy { it.value }
                recurrence = RecurrenceRule(type = Recurrence.WEEKLY, daysOfWeek = days)
                if (!hasExplicitDate && days.isNotEmpty()) {
                    resolvedDate = days.map { now.toLocalDate().with(TemporalAdjusters.nextOrSame(it)) }.minOrNull()
                    hasExplicitDate = true
                }
            }
            everyNDaysMatch != null -> {
                matchedSpans += everyNDaysMatch.range
                val interval = (everyNDaysMatch.groupValues[1].toIntOrNull() ?: 1).coerceAtLeast(1)
                recurrence = RecurrenceRule(type = Recurrence.CUSTOM, intervalDays = interval)
                if (!hasExplicitDate) {
                    resolvedDate = now.toLocalDate()
                    hasExplicitDate = true
                }
            }
            onDayOfMonthMatch != null -> {
                matchedSpans += onDayOfMonthMatch.range
                val dom = (onDayOfMonthMatch.groupValues[1].toIntOrNull() ?: 1).coerceIn(1, 31)
                recurrence = RecurrenceRule(type = Recurrence.MONTHLY, dayOfMonth = dom)
                if (!hasExplicitDate) {
                    val today = now.toLocalDate()
                    val candidate = runCatching { today.withDayOfMonth(dom) }.getOrNull()
                    resolvedDate = if (candidate != null && !candidate.isBefore(today)) {
                        candidate
                    } else {
                        val nextMonth = today.plusMonths(1)
                        runCatching { nextMonth.withDayOfMonth(dom) }.getOrElse { nextMonth.withDayOfMonth(nextMonth.lengthOfMonth()) }
                    }
                    hasExplicitDate = true
                }
            }
            EVERY_DAY_REGEX.containsMatchIn(trimmed) -> {
                EVERY_DAY_REGEX.findAll(trimmed).forEach { matchedSpans += it.range }
                recurrence = RecurrenceRule(type = Recurrence.DAILY)
                if (!hasExplicitDate) {
                    resolvedDate = now.toLocalDate()
                    hasExplicitDate = true
                }
            }
            EVERY_WEEK_REGEX.containsMatchIn(trimmed) -> {
                EVERY_WEEK_REGEX.findAll(trimmed).forEach { matchedSpans += it.range }
                recurrence = RecurrenceRule(type = Recurrence.WEEKLY)
                if (!hasExplicitDate) {
                    resolvedDate = now.toLocalDate()
                    hasExplicitDate = true
                }
            }
            EVERY_MONTH_REGEX.containsMatchIn(trimmed) -> {
                EVERY_MONTH_REGEX.findAll(trimmed).forEach { matchedSpans += it.range }
                recurrence = RecurrenceRule(type = Recurrence.MONTHLY)
                if (!hasExplicitDate) {
                    resolvedDate = now.toLocalDate()
                    hasExplicitDate = true
                }
            }
        }

        // 4. Absolute / relative date extraction (if not already set by relative duration)
        var invalidDateText: String? = null
        if (!hasExplicitDate) {
            val monthDayMatch = MONTH_DAY_REGEX.find(trimmed)
            val dayMonthMatch = if (monthDayMatch == null) DAY_MONTH_REGEX.find(trimmed) else null
            val slashMatch = if (monthDayMatch == null && dayMonthMatch == null) SLASH_DATE_REGEX.find(trimmed) else null
            val isoMatch = if (monthDayMatch == null && dayMonthMatch == null && slashMatch == null) ISO_DATE_REGEX.find(trimmed) else null

            when {
                monthDayMatch != null -> {
                    matchedSpans += monthDayMatch.range
                    val month = MONTH_MAP[monthDayMatch.groupValues[1].lowercase()]!!
                    val day = monthDayMatch.groupValues[2].toInt()
                    val explicitYear = monthDayMatch.groupValues[3].toIntOrNull()
                    val parsed = resolveMonthDay(month, day, explicitYear, now.toLocalDate())
                    if (parsed == null) invalidDateText = monthDayMatch.value else {
                        resolvedDate = parsed
                        hasExplicitDate = true
                    }
                }
                dayMonthMatch != null -> {
                    matchedSpans += dayMonthMatch.range
                    val day = dayMonthMatch.groupValues[1].toInt()
                    val month = MONTH_MAP[dayMonthMatch.groupValues[2].lowercase()]!!
                    val explicitYear = dayMonthMatch.groupValues[3].toIntOrNull()
                    val parsed = resolveMonthDay(month, day, explicitYear, now.toLocalDate())
                    if (parsed == null) invalidDateText = dayMonthMatch.value else {
                        resolvedDate = parsed
                        hasExplicitDate = true
                    }
                }
                slashMatch != null -> {
                    matchedSpans += slashMatch.range
                    val d = slashMatch.groupValues[1].toInt()
                    val m = slashMatch.groupValues[2].toInt()
                    val y = slashMatch.groupValues[3].toInt()
                    val parsed = runCatching { LocalDate.of(y, m, d) }.getOrNull()
                    if (parsed == null) invalidDateText = slashMatch.value else {
                        resolvedDate = parsed
                        hasExplicitDate = true
                    }
                }
                isoMatch != null -> {
                    matchedSpans += isoMatch.range
                    val y = isoMatch.groupValues[1].toInt()
                    val m = isoMatch.groupValues[2].toInt()
                    val d = isoMatch.groupValues[3].toInt()
                    val parsed = runCatching { LocalDate.of(y, m, d) }.getOrNull()
                    if (parsed == null) invalidDateText = isoMatch.value else {
                        resolvedDate = parsed
                        hasExplicitDate = true
                    }
                }
                DAY_AFTER_TOMORROW_REGEX.containsMatchIn(trimmed) -> {
                    DAY_AFTER_TOMORROW_REGEX.findAll(trimmed).forEach { matchedSpans += it.range }
                    resolvedDate = now.toLocalDate().plusDays(2)
                    hasExplicitDate = true
                }
                TOMORROW_REGEX.containsMatchIn(trimmed) -> {
                    TOMORROW_REGEX.findAll(trimmed).forEach { matchedSpans += it.range }
                    resolvedDate = now.toLocalDate().plusDays(1)
                    hasExplicitDate = true
                }
                TODAY_REGEX.containsMatchIn(trimmed) -> {
                    TODAY_REGEX.findAll(trimmed).forEach { matchedSpans += it.range }
                    resolvedDate = now.toLocalDate()
                    hasExplicitDate = true
                }
                NAMED_WEEKDAY_REGEX.containsMatchIn(trimmed) -> {
                    val m = NAMED_WEEKDAY_REGEX.find(trimmed)!!
                    matchedSpans += m.range
                    val modifier = m.groupValues[1].trim().lowercase()
                    val dow = DAY_MAP[m.groupValues[2].lowercase()]!!
                    val today = now.toLocalDate()
                    resolvedDate = if (modifier == "next") {
                        today.with(TemporalAdjusters.next(dow))
                    } else {
                        today.with(TemporalAdjusters.nextOrSame(dow))
                    }
                    hasExplicitDate = true
                }
                TONIGHT_REGEX.containsMatchIn(trimmed) -> {
                    TONIGHT_REGEX.findAll(trimmed).forEach { matchedSpans += it.range }
                    resolvedDate = now.toLocalDate()
                    hasExplicitDate = true
                }
            }
        }

        // 5. Time extraction & ambiguity detection
        var ambiguity: AmbiguityPrompt? = null
        val isTonightContext = TONIGHT_REGEX.containsMatchIn(trimmed)
        if (!hasExplicitTime) {
            val amPmMatch = TIME_AM_PM_REGEX.find(trimmed)
            val partDayHourMatch = if (amPmMatch == null) TIME_PART_OF_DAY_REGEX.find(trimmed) else null
            val milMatch = if (amPmMatch == null && partDayHourMatch == null) TIME_24H_REGEX.find(trimmed) else null
            val bareHourMatch = if (amPmMatch == null && partDayHourMatch == null && milMatch == null) {
                TIME_BARE_HOUR_REGEX.find(trimmed)
            } else null

            when {
                amPmMatch != null -> {
                    matchedSpans += amPmMatch.range
                    val rawHour = amPmMatch.groupValues[1].toIntOrNull() ?: 9
                    val minute = (amPmMatch.groupValues[2].toIntOrNull() ?: 0).coerceIn(0, 59)
                    val isPm = amPmMatch.groupValues[3].lowercase().startsWith("p")
                    val hour24 = when {
                        !isPm && rawHour == 12 -> 0
                        isPm && rawHour in 1..11 -> rawHour + 12
                        else -> rawHour.coerceIn(0, 23)
                    }
                    resolvedTime = LocalTime.of(hour24, minute)
                    hasExplicitTime = true
                }
                partDayHourMatch != null -> {
                    matchedSpans += partDayHourMatch.range
                    val rawHour = partDayHourMatch.groupValues[1].toIntOrNull() ?: 9
                    val minute = (partDayHourMatch.groupValues[2].toIntOrNull() ?: 0).coerceIn(0, 59)
                    val part = partDayHourMatch.groupValues[3].lowercase()
                    val isPm = part == "afternoon" || part == "evening" || part == "night" || partDayHourMatch.value.lowercase().contains("tonight")
                    val hour24 = when {
                        !isPm && rawHour == 12 -> 0
                        isPm && rawHour in 1..11 -> rawHour + 12
                        else -> rawHour.coerceIn(0, 23)
                    }
                    resolvedTime = LocalTime.of(hour24, minute)
                    hasExplicitTime = true
                }
                milMatch != null -> {
                    matchedSpans += milMatch.range
                    val hour24 = (milMatch.groupValues[1].toIntOrNull() ?: 9).coerceIn(0, 23)
                    val minute = (milMatch.groupValues[2].toIntOrNull() ?: 0).coerceIn(0, 59)
                    resolvedTime = LocalTime.of(hour24, minute)
                    hasExplicitTime = true
                }
                NOON_REGEX.containsMatchIn(trimmed) -> {
                    NOON_REGEX.findAll(trimmed).forEach { matchedSpans += it.range }
                    resolvedTime = LocalTime.of(12, 0)
                    hasExplicitTime = true
                }
                MIDNIGHT_REGEX.containsMatchIn(trimmed) -> {
                    MIDNIGHT_REGEX.findAll(trimmed).forEach { matchedSpans += it.range }
                    resolvedTime = LocalTime.of(0, 0)
                    hasExplicitTime = true
                }
                bareHourMatch != null -> {
                    matchedSpans += bareHourMatch.range
                    val rawHour = (bareHourMatch.groupValues[1].toIntOrNull() ?: 9).coerceIn(1, 23)
                    if (rawHour in 13..23) {
                        resolvedTime = LocalTime.of(rawHour, 0)
                        hasExplicitTime = true
                    } else if (isTonightContext) {
                        val hour24 = if (rawHour in 1..11) rawHour + 12 else rawHour
                        resolvedTime = LocalTime.of(hour24, 0)
                        hasExplicitTime = true
                    } else {
                        // Ambiguous 1..12 without AM/PM
                        val provisionalHour = if (rawHour in 1..7) rawHour + 12 else rawHour
                        resolvedTime = LocalTime.of(provisionalHour, 0)
                        hasExplicitTime = true
                        ambiguity = AmbiguityPrompt.AmbiguousAmPm(hour12 = rawHour, minute = 0)
                    }
                }
                PART_OF_DAY_REGEX.containsMatchIn(trimmed) -> {
                    val m = PART_OF_DAY_REGEX.find(trimmed)!!
                    matchedSpans += m.range
                    resolvedTime = when (m.groupValues[1].lowercase()) {
                        "morning" -> LocalTime.of(9, 0)
                        "afternoon" -> LocalTime.of(14, 0)
                        else -> LocalTime.of(18, 0)
                    }
                    hasExplicitTime = true
                }
                isTonightContext -> {
                    resolvedTime = LocalTime.of(20, 0)
                    hasExplicitTime = true
                }
            }
        }

        // Also strip "tonight" if it wasn't stripped yet
        if (isTonightContext) {
            TONIGHT_REGEX.findAll(trimmed).forEach { matchedSpans += it.range }
        }

        // If time is specified without a date, default to today (or tomorrow if time already passed)
        if (!hasExplicitDate && hasExplicitTime && invalidDateText == null) {
            val today = now.toLocalDate()
            val candidate = ZonedDateTime.of(today, resolvedTime!!, zoneId)
            resolvedDate = if (candidate.isAfter(now)) today else today.plusDays(1)
        } else if (hasExplicitDate && hasExplicitTime && !isRelativeDuration && resolvedDate != null && resolvedTime != null) {
            // If explicit recurring/weekday or today's date has already passed, roll forward appropriately
            val candidate = ZonedDateTime.of(resolvedDate, resolvedTime, zoneId)
            if (!candidate.isAfter(now)) {
                resolvedDate = when (recurrence.type) {
                    Recurrence.WEEKLY -> resolvedDate.plusWeeks(1)
                    Recurrence.MONTHLY -> resolvedDate.plusMonths(1)
                    Recurrence.DAILY -> resolvedDate.plusDays(1)
                    Recurrence.WEEKDAYS -> {
                        var d = resolvedDate.plusDays(1)
                        while (d.dayOfWeek == DayOfWeek.SATURDAY || d.dayOfWeek == DayOfWeek.SUNDAY) {
                            d = d.plusDays(1)
                        }
                        d
                    }
                    else -> resolvedDate
                }
            }
        }

        // Determine ambiguities if not already set
        if (invalidDateText != null) {
            ambiguity = AmbiguityPrompt.InvalidDate(invalidDateText)
        } else if (ambiguity == null) {
            if (!hasExplicitDate && !hasExplicitTime) {
                ambiguity = AmbiguityPrompt.MissingSchedule
            } else if (resolvedDate != null && !hasExplicitTime) {
                ambiguity = AmbiguityPrompt.MissingTime(resolvedDate)
            }
        }

        // 6. Clean title generation
        val cleanedTitle = extractCleanTitle(trimmed, matchedSpans)

        // 7. Compute scheduledAtMillis & confidence
        val scheduledAtMillis = if (resolvedDate != null && resolvedTime != null) {
            runCatching { ZonedDateTime.of(resolvedDate, resolvedTime, zoneId).toInstant().toEpochMilli() }.getOrNull()
        } else {
            null
        }

        val dateConf = when {
            invalidDateText != null -> 0.10f
            hasExplicitDate -> 0.98f
            resolvedDate != null -> 0.85f
            else -> 0.25f
        }
        val timeConf = when {
            ambiguity is AmbiguityPrompt.AmbiguousAmPm -> 0.55f
            hasExplicitTime -> 0.97f
            else -> 0.25f
        }
        val titleConf = if (cleanedTitle.length >= 3) 0.95f else 0.30f
        val overallConf = ((dateConf + timeConf + priorityConf + titleConf) / 4f).coerceIn(0f, 1f)

        val schema = ParsedReminderSchema(
            title = cleanedTitle,
            description = cleanedTitle,
            date = resolvedDate,
            time = resolvedTime,
            timezone = zoneId.id,
            priority = priority,
            recurrence = recurrence,
            source = source,
            transcript = trimmed,
            confidence = ParserConfidence(
                overall = overallConf,
                date = dateConf,
                time = timeConf,
                priority = priorityConf,
                title = titleConf
            ),
            scheduledAtMillis = scheduledAtMillis,
            hasExplicitDate = hasExplicitDate,
            hasExplicitTime = hasExplicitTime,
            invalidDateText = invalidDateText
        )

        val isHighConfidence = ambiguity == null &&
            invalidDateText == null &&
            cleanedTitle.isNotBlank() &&
            scheduledAtMillis != null &&
            overallConf >= 0.85f

        return ReminderParseResult(
            schema = schema,
            ambiguity = ambiguity,
            isHighConfidence = isHighConfidence
        )
    }

    private fun resolveMonthDay(
        month: Month,
        day: Int,
        explicitYear: Int?,
        today: LocalDate
    ): LocalDate? {
        val year = explicitYear ?: today.year
        val candidate = try {
            LocalDate.of(year, month, day)
        } catch (_: DateTimeException) {
            return null
        }
        return if (explicitYear == null && candidate.isBefore(today)) {
            runCatching { LocalDate.of(year + 1, month, day) }.getOrNull()
        } else {
            candidate
        }
    }

    private fun extractCleanTitle(original: String, matchedSpans: List<IntRange>): String {
        val merged = mergeRanges(matchedSpans)
        val sb = StringBuilder()
        var cursor = 0
        for (range in merged) {
            if (range.first > cursor) {
                sb.append(original, cursor, range.first)
                sb.append(' ')
            }
            cursor = (range.last + 1).coerceAtLeast(cursor)
        }
        if (cursor < original.length) {
            sb.append(original, cursor, original.length)
        }

        var cleaned = sb.toString()
            .replace(Regex("""[,.;:!?]+"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()

        // Iteratively strip filler prefixes and dangling connectors
        var prev: String
        do {
            prev = cleaned
            cleaned = cleaned
                .replace(FILLER_PREFIX_REGEX, "")
                .replace(LEADING_CONNECTOR_REGEX, "")
                .replace(TRAILING_CONNECTOR_REGEX, "")
                .trim()
        } while (cleaned != prev && cleaned.isNotEmpty())

        if (cleaned.isEmpty()) return ""
        return cleaned.replaceFirstChar { it.uppercase() }
    }

    private fun mergeRanges(ranges: List<IntRange>): List<IntRange> {
        if (ranges.isEmpty()) return emptyList()
        val sorted = ranges.sortedBy { it.first }
        val result = mutableListOf(sorted.first())
        for (i in 1 until sorted.size) {
            val prev = result.last()
            val curr = sorted[i]
            if (curr.first <= prev.last + 1) {
                result[result.lastIndex] = prev.first..maxOf(prev.last, curr.last)
            } else {
                result += curr
            }
        }
        return result
    }
}
