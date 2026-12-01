/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.model.ondevice

import dev.octoshrimpy.quik.model.MaintenantPolicy
import java.util.Calendar
import java.util.Locale
import java.util.regex.Pattern

/**
 * Règles heuristiques FR pour compléter TextClassifier (hors réseau).
 */
object OnDeviceFrenchRules {

    private val FR = Locale.FRANCE

    private val PRICE_EUR = Pattern.compile("(?i)\\b\\d{1,4}\\s*€")
    private val DELIVERY_TIME = Pattern.compile("(?i)(livré|livraison|délai|en\\s+)(?:en\\s+)?\\d{1,2}\\s*h\\b")
    private val ORDER_NEAR_HOUR = Pattern.compile("(?i)(commande|n°|ref|réf|#)\\s*\\d*\\s*\\d{1,2}\\s*h")

    private val DIGICODE = Pattern.compile(
        "(?i)(?:digicode|code d['']accès|code d accès|code porte|interphone)" +
            "\\s*[:\\-]?\\s*([A-Za-z0-9#]{3,12})",
    )
    private val DIGICODE_SHORT = Pattern.compile("(?i)\\bdigicode\\s+([A-Za-z0-9#]{3,12})\\b")

    private val HTTP_URL = Pattern.compile("(?i)\\b(https?://[^\\s<>\"']+)")
    private val BARE_DOMAIN_URL = Pattern.compile(
        "(?i)\\b((?:[a-z0-9][-a-z0-9]*\\.)+(?:fr|eu|com|net|org)(?:/[^\\s<>\"']*)?)",
    )

    private val TRACKING_AMAZON = Pattern.compile("\\b\\d{3}-\\d{7}-\\d{7}\\b")
    private val TRACKING_LAPOSTE = Pattern.compile("\\b[A-Z]{2}\\d{9}[A-Z]{2}\\b")
    private val TRACKING_NUM = Pattern.compile(
        "(?i)(?:suivi|colis|tracking|expédition)\\s*(?:n°|#|:)?\\s*([A-Z0-9\\-]{10,20})",
    )

    private val FR_PHONE = Pattern.compile(
        "(?<!\\d)(?:(?:\\+33|0033)\\s*|0)\\s*[1-9](?:[\\s.-]?\\d{2}){4}(?!\\d)",
    )

    private val STREET = Pattern.compile(
        "(?i)\\b(\\d{1,4}\\s*(?:bis|ter)?\\s*(?:rue|avenue|av\\.?|bd|boulevard|allée|impasse|place|chem\\.?|chemin)" +
            "\\s+[\\p{L}\\d'’\\- ]{3,45}(?:,\\s*\\d{5}\\s+[\\p{L}\\- ]{2,30})?)",
    )

    private val PLACE_PROP = Pattern.compile(
        "(?i)\\b((?:au|à la|chez|à l')\\s+[\\p{Lu}][\\p{L}'’\\- ]{2,40})",
    )

    private val HOUR_SPACED = Regex("(?i)\\b(?:à\\s+)?(\\d{1,2})\\s*h(?:\\s*(\\d{1,2}))?\\b")
    private val HOUR_COMPACT = Regex("(?i)\\b(\\d{1,2})h(\\d{2})\\b")
    private val HOUR_H_ONLY = Regex("(?i)\\b(\\d{1,2})h\\b")
    private val HOUR_COLON = Regex("(?i)\\b(\\d{1,2}):(\\d{2})\\b")

    private val DATE_SLASH = Pattern.compile("\\b\\d{1,2}/\\d{1,2}(?:/\\d{2,4})?\\b")
    private val DATE_LE_JOUR = Pattern.compile(
        "(?i)\\ble\\s+\\d{1,2}\\s+(?:janv|févr|fevr|mars|avr|mai|juin|juil|août|aout|sept|oct|nov|déc|decembre|décembre)",
    )
    private val WEEKDAY = Pattern.compile(
        "(?i)\\b(lundi|mardi|mercredi|jeudi|vendredi|samedi|dimanche)\\b",
    )
    private val RDV_HINT = Pattern.compile("(?i)\\b(rdv|rendez-vous|retrouv|consultation|doctolib)\\b")
    private val MIDI = Pattern.compile("(?i)\\b(à\\s+)?midi\\b")

    fun detect(text: String, referenceTimeMillis: Long = System.currentTimeMillis()): List<DetectionEntity> =
        runCatching { detectInternal(text, referenceTimeMillis) }.getOrElse { emptyList() }

    private fun detectInternal(text: String, referenceTimeMillis: Long): List<DetectionEntity> {
        if (text.isBlank()) return emptyList()
        val entities = mutableListOf<DetectionEntity>()

        runCatching { extractDigicode(text) }.getOrNull()?.let(entities::add)
        runCatching { extractOtp(text) }.getOrNull()?.let(entities::add)
        runCatching { extractTracking(text) }.getOrNull()?.let(entities::add)
        runCatching { extractAddress(text) }.getOrNull()?.let(entities::add)
        runCatching { extractAppointment(text, referenceTimeMillis) }.getOrNull()?.let(entities::add)
        runCatching { extractPhone(text) }.getOrNull()?.let(entities::add)
        runCatching { extractLink(text) }.getOrNull()?.let(entities::add)

        return entities
            .distinctBy { it.kind to it.copyPayload }
            .sortedByDescending { it.score }
    }

    private fun hasDateHint(text: String): Boolean {
        val lower = text.lowercase(FR)
        if (lower.contains("après-demain") || lower.contains("après demain")) return true
        if (lower.contains("demain")) return true
        if (lower.contains("aujourd'hui") || lower.contains("ce soir") || lower.contains("ce matin")) return true
        if (WEEKDAY.matcher(text).find()) return true
        if (DATE_SLASH.matcher(text).find()) return true
        if (DATE_LE_JOUR.matcher(text).find()) return true
        return false
    }

    private fun parseHour(text: String): Pair<Int, Int>? {
        val attempts = listOf(
            HOUR_SPACED to { m: MatchResult -> safeHourMinute(m.groupValues[1], m.groupValues.getOrNull(2)) },
            HOUR_COMPACT to { m: MatchResult -> safeHourMinute(m.groupValues[1], m.groupValues.getOrNull(2)) },
            HOUR_H_ONLY to { m: MatchResult -> safeHourMinute(m.groupValues[1], null) },
            HOUR_COLON to { m: MatchResult -> safeHourMinute(m.groupValues[1], m.groupValues.getOrNull(2)) },
        )
        for ((regex, map) in attempts) {
            val match = regex.find(text) ?: continue
            if (hourBlocked(text, match.range.first, match.range.last + 1)) continue
            val parsed = map(match) ?: continue
            return parsed
        }
        return null
    }

    private fun safeHourMinute(hourRaw: String, minuteRaw: String?): Pair<Int, Int>? {
        val hour = hourRaw.toIntOrNull() ?: return null
        val minute = minuteRaw?.toIntOrNull() ?: 0
        if (hour !in 0..23 || minute !in 0..59) return null
        return hour to minute
    }

    private fun hourBlocked(text: String, start: Int, end: Int): Boolean {
        val ctx = text.substring((start - 28).coerceAtLeast(0), (end + 8).coerceAtMost(text.length))
        if (ctx.contains('€')) return true
        if (DELIVERY_TIME.matcher(ctx).find()) return true
        if (ORDER_NEAR_HOUR.matcher(ctx).find()) return true
        if (PRICE_EUR.matcher(ctx).find()) return true
        return false
    }

    private fun extractDigicode(text: String): DetectionEntity? {
        for (pattern in listOf(DIGICODE, DIGICODE_SHORT)) {
            val m = pattern.matcher(text)
            if (m.find()) {
                val code = m.group(1)?.trim().orEmpty()
                if (code.isNotEmpty()) {
                    return entity(
                        kind = Kind.DIGICODE,
                        key = "digicode",
                        display = code,
                        copy = code,
                        showInThread = true,
                        score = 90,
                    )
                }
            }
        }
        return null
    }

    private fun extractOtp(text: String): DetectionEntity? {
        val keywordAlnum = Regex("(?i)(?:code|otp|vérification|verification|connexion|promo)\\s*[:\\-]?\\s*([A-Z0-9]{6,12})\\b")
            .find(text)
        if (keywordAlnum != null) {
            val code = keywordAlnum.groupValues[1]
            return entity(
                kind = Kind.OTP,
                key = "code",
                display = code,
                copy = code,
                showInThread = true,
                score = 86,
            )
        }
        if (!MaintenantPolicy.containsOtpCode(text)) return null
        val digits = Regex("\\d{4,8}").findAll(text).map { it.value }.firstOrNull() ?: return null
        return entity(
            kind = Kind.OTP,
            key = "code",
            display = digits,
            copy = digits,
            showInThread = true,
            score = 85,
        )
    }

    private fun extractTracking(text: String): DetectionEntity? {
        TRACKING_AMAZON.matcher(text).let { m ->
            if (m.find()) {
                val id = m.group()
                return entity(Kind.TRACKING, "suivi", id, id, showInThread = false, score = 70)
            }
        }
        TRACKING_LAPOSTE.matcher(text).let { m ->
            if (m.find()) {
                val id = m.group()
                return entity(Kind.TRACKING, "suivi", id, id, showInThread = false, score = 70)
            }
        }
        TRACKING_NUM.matcher(text).let { m ->
            if (m.find()) {
                val id = m.group(1)?.trim().orEmpty()
                if (id.length >= 10) {
                    return entity(Kind.TRACKING, "suivi", id, id, showInThread = false, score = 65)
                }
            }
        }
        return null
    }

    private fun extractAddress(text: String): DetectionEntity? {
        STREET.matcher(text).let { m ->
            if (m.find()) {
                val addr = m.group(1)?.trim().orEmpty()
                if (addr.length >= 8) {
                    return entity(
                        kind = Kind.ADDRESS,
                        key = "adresse",
                        display = addr,
                        copy = addr,
                        geo = addr,
                        showInThread = true,
                        score = 75,
                    )
                }
            }
        }
        return null
    }

    private fun extractAppointment(text: String, refMillis: Long): DetectionEntity? {
        if (OnDeviceDeliveryGuards.suppressesFutureAppointment(text)) return null
        val hasRdv = RDV_HINT.matcher(text).find()
        val hasRelativeDay = hasRelativeDayHint(text)
        val hasCalendarToken = DATE_SLASH.matcher(text).find() || DATE_LE_JOUR.matcher(text).find()
        val hasWeekday = WEEKDAY.matcher(text).find()
        val midi = MIDI.matcher(text).find()
        val parsedHour = parseHour(text)

        val hasTime = parsedHour != null || midi
        if (!hasTime) {
            return if (hasRdv && hasCalendarToken) extractDateOnly(text, refMillis) else null
        }

        val hour: Int
        val minute: Int
        if (parsedHour != null) {
            hour = parsedHour.first
            minute = parsedHour.second
        } else {
            hour = 12
            minute = 0
        }

        val hasDateAnchor = hasRdv || hasRelativeDay || hasCalendarToken || (hasWeekday && hasTime)
        if (!hasDateAnchor) return null

        val place = extractPlaceForRdv(text)
            .takeUnless { it.isBlank() || OnDevicePlaceGuards.isColloquialPlace(it) }
            .orEmpty()
        val dateLabel = dateLabel(text, refMillis)
        val timeLabel = formatTimeLabel(hour, minute)
        val value = when {
            place.isNotBlank() -> "$timeLabel · $place"
            else -> "$dateLabel · $timeLabel"
        }
        val startMs = resolveStartMillis(text, hour, minute, refMillis)
        val title = place.ifBlank { "Rendez-vous" }

        val subtitle = buildString {
            append(dateLabel)
            if (place.isNotBlank()) {
                append(" · ")
                append(place)
            }
        }
        return entity(
            kind = Kind.APPOINTMENT,
            key = "rendez-vous",
            display = value,
            copy = value,
            calendarStart = startMs,
            calendarTitle = title,
            geo = navigableGeoFor(text, place),
            showInThread = true,
            score = 100,
            threadTimeLabel = timeLabel,
            threadSubtitle = subtitle,
        )
    }

    private fun extractMidiOnly(text: String, refMillis: Long): DetectionEntity? {
        if (!MIDI.matcher(text).find() || !hasDateHint(text)) return null
        val dateLabel = dateLabel(text, refMillis)
        val startMs = resolveStartMillis(text, 12, 0, refMillis)
        val place = extractPlaceForRdv(text)
        val value = "$dateLabel · midi" + if (place.isNotBlank()) " · $place" else ""
        val head = value.substringBefore(" · midi")
        val subtitle = if (place.isNotBlank()) "$head · $place" else head
        return entity(
            kind = Kind.APPOINTMENT,
            key = "rendez-vous",
            display = value,
            copy = value,
            calendarStart = startMs,
            calendarTitle = place.ifBlank { "Rendez-vous" },
            geo = navigableGeoFor(text, place),
            showInThread = true,
            score = 95,
            threadTimeLabel = "12:00",
            threadSubtitle = subtitle,
        )
    }

    private fun navigableGeoFor(fullText: String, place: String): String? {
        STREET.matcher(fullText).let { m ->
            if (m.find()) {
                val addr = m.group(1)?.trim().orEmpty()
                if (OnDevicePlaceGuards.hasNavigablePostalAddress(addr)) return addr
            }
        }
        if (place.isNotBlank() && OnDevicePlaceGuards.hasNavigablePostalAddress(place)) return place
        return null
    }

    private fun extractPhone(text: String): DetectionEntity? {
        FR_PHONE.matcher(text).let { m ->
            if (m.find()) {
                val raw = m.group().replace("\\s".toRegex(), "")
                val uri = when {
                    raw.startsWith("+") -> raw
                    raw.startsWith("0") -> "+33${raw.drop(1)}"
                    else -> raw
                }
                return entity(
                    kind = Kind.PHONE,
                    key = "téléphone",
                    display = m.group().trim(),
                    copy = m.group().trim(),
                    phone = "tel:$uri",
                    showInThread = false,
                    score = 50,
                )
            }
        }
        return null
    }

    private fun extractLink(text: String): DetectionEntity? {
        HTTP_URL.matcher(text).let { m ->
            if (m.find()) {
                return linkEntity(m.group(1)?.trimEnd('.', ',', ';', ')').orEmpty())
            }
        }
        BARE_DOMAIN_URL.matcher(text).let { m ->
            if (m.find()) {
                val raw = m.group(1)?.trimEnd('.', ',', ';', ')').orEmpty()
                if (raw.contains('@')) return null
                return linkEntity(raw, copyPrefixed = true)
            }
        }
        return null
    }

    private fun linkEntity(rawUrl: String, copyPrefixed: Boolean = false): DetectionEntity? {
        if (rawUrl.isEmpty()) return null
        val url = if (copyPrefixed && !rawUrl.startsWith("http", ignoreCase = true)) {
            "https://$rawUrl"
        } else {
            rawUrl
        }
        val host = runCatching {
            java.net.URI(url).host?.removePrefix("www.").orEmpty()
        }.getOrDefault(rawUrl.substringBefore('/'))
        return entity(
            kind = Kind.LINK,
            key = "lien",
            display = host.ifBlank { url },
            copy = url,
            link = url,
            showInThread = false,
            score = 40,
        )
    }

    private fun extractDateOnly(text: String, refMillis: Long): DetectionEntity? {
        if (!RDV_HINT.matcher(text).find()) return null
        val m = DATE_SLASH.matcher(text)
        if (!m.find()) return null
        val dateToken = m.group().orEmpty()
        if (dateToken.isEmpty()) return null
        val parsedHour = parseHour(text)
        if (parsedHour == null) return null
        val (hour, minute) = parsedHour
        val value = "$dateToken · ${formatTimeLabel(hour, minute)}"
        return entity(
            kind = Kind.APPOINTMENT,
            key = "rendez-vous",
            display = value,
            copy = value,
            calendarStart = resolveStartMillis(text, hour, minute, refMillis),
            calendarTitle = "Rendez-vous",
            showInThread = false,
            score = 70,
            threadTimeLabel = formatTimeLabel(hour, minute),
            threadSubtitle = value,
        )
    }

    private fun extractPlaceForRdv(text: String): String {
        STREET.matcher(text).let { m ->
            if (m.find()) return m.group(1)?.trim().orEmpty()
        }
        PLACE_PROP.matcher(text).let { m ->
            if (m.find()) {
                val place = m.group(1)?.trim().orEmpty()
                if (place.isNotBlank() && !OnDevicePlaceGuards.isColloquialPlace(place)) return place
            }
        }
        return ""
    }

    private fun hasRelativeDayHint(text: String): Boolean {
        val lower = text.lowercase(FR)
        return lower.contains("après-demain") || lower.contains("après demain") ||
            lower.contains("demain") ||
            lower.contains("aujourd'hui") || lower.contains("ce soir") || lower.contains("ce matin")
    }

    private fun dateLabel(text: String, refMillis: Long): String {
        val lower = text.lowercase(FR)
        return when {
            lower.contains("après-demain") || lower.contains("après demain") -> "Après-demain"
            lower.contains("demain") -> "Demain"
            lower.contains("aujourd'hui") || lower.contains("ce soir") || lower.contains("ce matin") -> "Aujourd'hui"
            Regex("(?i)\\b(lundi|mardi|mercredi|jeudi|vendredi|samedi|dimanche)\\b").find(text) != null ->
                Regex("(?i)\\b(lundi|mardi|mercredi|jeudi|vendredi|samedi|dimanche)\\b")
                    .find(text)!!.value.replaceFirstChar { it.titlecase(FR) }
            else -> "Prochain"
        }
    }

    private fun formatTimeLabel(hour: Int, minute: Int): String {
        return String.format(Locale.US, "%d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))
    }

    private fun resolveStartMillis(text: String, hour: Int, minute: Int, ref: Long): Long {
        val cal = Calendar.getInstance(FR).apply { timeInMillis = ref }
        val lower = text.lowercase(FR)
        when {
            lower.contains("après-demain") || lower.contains("après demain") -> cal.add(Calendar.DAY_OF_YEAR, 2)
            lower.contains("demain") -> cal.add(Calendar.DAY_OF_YEAR, 1)
            Regex("(?i)\\b(lundi|mardi|mercredi|jeudi|vendredi|samedi|dimanche)\\b").find(text) != null -> {
                val target = weekdayFrom(text)
                if (target >= 0) {
                    var diff = target - cal.get(Calendar.DAY_OF_WEEK)
                    if (diff <= 0) diff += 7
                    cal.add(Calendar.DAY_OF_YEAR, diff)
                }
            }
        }
        cal.set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
        cal.set(Calendar.MINUTE, minute.coerceIn(0, 59))
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    private fun weekdayFrom(text: String): Int {
        return when {
            text.contains("dimanche", ignoreCase = true) -> Calendar.SUNDAY
            text.contains("lundi", ignoreCase = true) -> Calendar.MONDAY
            text.contains("mardi", ignoreCase = true) -> Calendar.TUESDAY
            text.contains("mercredi", ignoreCase = true) -> Calendar.WEDNESDAY
            text.contains("jeudi", ignoreCase = true) -> Calendar.THURSDAY
            text.contains("vendredi", ignoreCase = true) -> Calendar.FRIDAY
            text.contains("samedi", ignoreCase = true) -> Calendar.SATURDAY
            else -> -1
        }
    }

    private fun entity(
        kind: Kind,
        key: String,
        display: String,
        copy: String,
        calendarStart: Long? = null,
        calendarTitle: String? = null,
        geo: String? = null,
        phone: String? = null,
        link: String? = null,
        showInThread: Boolean,
        score: Int,
        threadTimeLabel: String? = null,
        threadSubtitle: String? = null,
    ): DetectionEntity = DetectionEntity(
        kind = kind,
        labelKey = key,
        displayValue = display,
        copyPayload = copy,
        calendarStartMillis = calendarStart,
        calendarTitle = calendarTitle,
        geoQuery = geo,
        phoneUri = phone,
        linkUrl = link,
        showInThread = showInThread,
        score = score,
        threadTimeLabel = threadTimeLabel,
        threadSubtitle = threadSubtitle,
    )
}