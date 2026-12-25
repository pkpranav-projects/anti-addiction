package dev.momentum.domain.time

import java.time.Clock
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

enum class TimeBand {
    MORNING,
    AFTERNOON,
    EVENING,
    QUIET,
}

interface WallClock {
    fun now(): Instant
    fun systemZone(): ZoneId
}

interface MonotonicClock {
    fun elapsedRealtimeMs(): Long
}

interface BootIdentityProvider {
    fun bootId(): String
}

class SystemWallClock(
    private val clock: Clock = Clock.systemUTC(),
) : WallClock {
    override fun now(): Instant = clock.instant()
    override fun systemZone(): ZoneId = ZoneId.systemDefault()
}

class FakeWallClock(
    var currentInstant: Instant = Instant.parse("2026-12-25T10:00:00Z"),
    var currentZone: ZoneId = ZoneId.of("UTC"),
) : WallClock {
    override fun now(): Instant = currentInstant
    override fun systemZone(): ZoneId = currentZone

    fun advanceSeconds(seconds: Long) {
        currentInstant = currentInstant.plusSeconds(seconds)
    }

    fun advanceMinutes(minutes: Long) = advanceSeconds(minutes * 60)

    fun advanceHours(hours: Long) = advanceSeconds(hours * 3600)

    fun setLocalDateTime(zonedDateTime: ZonedDateTime) {
        currentInstant = zonedDateTime.toInstant()
        currentZone = zonedDateTime.zone
    }
}

class FakeMonotonicClock(
    var elapsedMs: Long = 10_000L,
) : MonotonicClock {
    override fun elapsedRealtimeMs(): Long = elapsedMs

    fun advanceSeconds(seconds: Long) {
        elapsedMs += seconds * 1000L
    }

    fun advanceMs(ms: Long) {
        elapsedMs += ms
    }
}

class FakeBootIdentityProvider(
    var currentBootId: String = "boot-1",
) : BootIdentityProvider {
    override fun bootId(): String = currentBootId
}

object TimeBands {
    fun bandFor(
        localTime: LocalTime,
        quietStart: LocalTime = LocalTime.of(22, 0),
        quietEnd: LocalTime = LocalTime.of(7, 0),
    ): TimeBand {
        if (isWithinQuietHours(localTime, quietStart, quietEnd)) {
            return TimeBand.QUIET
        }
        val hour = localTime.hour
        return when {
            hour in 5..11 -> TimeBand.MORNING
            hour in 12..17 -> TimeBand.AFTERNOON
            else -> TimeBand.EVENING
        }
    }

    fun isWithinQuietHours(
        time: LocalTime,
        start: LocalTime,
        end: LocalTime,
    ): Boolean {
        if (start == end) return false
        return if (start < end) {
            !time.isBefore(start) && time.isBefore(end)
        } else {
            // Overnight range, e.g., 22:00 to 07:00
            !time.isBefore(start) || time.isBefore(end)
        }
    }
}
