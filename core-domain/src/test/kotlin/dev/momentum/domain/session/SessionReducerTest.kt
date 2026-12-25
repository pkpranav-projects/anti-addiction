package dev.momentum.domain.session

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SessionReducerTest {

    private val reducer = SessionReducer()
    private val ig = "com.example.insta"
    private val yt = "com.example.video"
    private val thirdApp = "com.example.clips"
    private val maps = "com.example.maps"
    private val dialer = "com.example.dialer"

    private val config = SessionConfig(
        groups = listOf(
            AppGroup(
                id = "social",
                name = "Social & Video",
                packageNames = setOf(ig, yt, thirdApp),
                breakDurationSeconds = 300,
                departureGraceSeconds = 90,
                launchPromptStyle = LaunchPromptStyle.OFF,
                extensionDurationSeconds = 120,
                maxExtensionsPerBreak = 1,
            ),
        ),
        alwaysAllowedPackages = setOf(maps, dialer),
    )

    private val baseWall = 1_766_692_800_000L // 20:00:00
    private val baseMono = 100_000L
    private val dateIso = "2026-12-25"

    @Test
    fun `trace 1 instagram 180s plus youtube 120s ends one 5 minute break`() {
        var state = SessionState()
        val t1 = reducer.reduce(
            state,
            SessionEvent.EnterSelected("e1", baseWall, baseMono, "boot1", dateIso, ig),
            config,
        )
        state = t1.state
        assertEquals(SessionStateKind.ACTIVE, state.kind)
        assertEquals(300, state.allowedSeconds)

        // 20:03:00 switch directly to YouTube
        val t2 = reducer.reduce(
            state,
            SessionEvent.EnterSelected("e2", baseWall + 180_000, baseMono + 180_000, "boot1", dateIso, yt),
            config,
        )
        state = t2.state
        assertEquals(180, state.observedSelectedSeconds)
        assertEquals(180, state.perPackageObservedSeconds[ig])
        assertEquals(120, state.remainingSeconds)
        assertEquals(SessionStateKind.ACTIVE, state.kind)

        // 20:05:00 deadline fires while still inside YouTube
        val t3 = reducer.reduce(
            state,
            SessionEvent.DeadlineReached(
                eventId = "e3",
                wallMs = baseWall + 300_000,
                monoMs = baseMono + 300_000,
                bootId = "boot1",
                dateIso = dateIso,
                expectedSessionId = state.sessionId!!,
                expectedRevision = state.revision,
            ),
            config,
        )
        assertEquals(SessionStateKind.AT_LIMIT, t3.state.kind)
        assertEquals(300, t3.state.observedSelectedSeconds)
        assertEquals(180, t3.state.perPackageObservedSeconds[ig])
        assertEquals(120, t3.state.perPackageObservedSeconds[yt])
        assertEquals(1, t3.effects.count { it is SessionEffect.RequestLimitUi })
    }

    @Test
    fun `trace 2 maps switch contributes zero selected time`() {
        var state = reducer.reduce(
            SessionState(),
            SessionEvent.EnterSelected("e1", baseWall, baseMono, "boot1", dateIso, ig),
            config,
        ).state

        // 20:02 enter Maps (excluded)
        state = reducer.reduce(
            state,
            SessionEvent.EnterExcluded("e2", baseWall + 120_000, baseMono + 120_000, "boot1", dateIso, "maps"),
            config,
        ).state
        assertEquals(120, state.observedSelectedSeconds)
        assertEquals(SessionStateKind.SUSPENDED, state.kind)

        // 20:03 return to Instagram (60s gap <= 90s grace -> resumes same break!)
        state = reducer.reduce(
            state,
            SessionEvent.EnterSelected("e3", baseWall + 180_000, baseMono + 180_000, "boot1", dateIso, ig),
            config,
        ).state
        assertEquals(SessionStateKind.ACTIVE, state.kind)
        assertEquals(180, state.remainingSeconds)

        // 20:06 deadline reaches 300s total
        val end = reducer.reduce(
            state,
            SessionEvent.DeadlineReached("e4", baseWall + 360_000, baseMono + 360_000, "boot1", dateIso, state.sessionId!!, state.revision),
            config,
        )
        assertEquals(300, end.state.observedSelectedSeconds)
        assertEquals(SessionStateKind.AT_LIMIT, end.state.kind)
        assertFalse(end.state.perPackageObservedSeconds.containsKey(maps))
    }

    @Test
    fun `trace 3 screen lock for 45s preserves remaining 180s and removes overlay`() {
        var state = reducer.reduce(
            SessionState(),
            SessionEvent.EnterSelected("e1", baseWall, baseMono, "boot1", dateIso, ig),
            config,
        ).state

        val lock = reducer.reduce(
            state,
            SessionEvent.ScreenOff("e2", baseWall + 120_000, baseMono + 120_000, "boot1", dateIso),
            config,
        )
        assertTrue(lock.effects.any { it is SessionEffect.RemoveIntervention })
        assertEquals(120, lock.state.observedSelectedSeconds)

        val back = reducer.reduce(
            lock.state,
            SessionEvent.EnterSelected("e3", baseWall + 165_000, baseMono + 165_000, "boot1", dateIso, ig),
            config,
        )
        assertEquals(180, back.state.remainingSeconds)
    }

    @Test
    fun `trace 4 call screen at 299s never covered by stale deadline`() {
        var state = reducer.reduce(
            SessionState(),
            SessionEvent.EnterSelected("e1", baseWall, baseMono, "boot1", dateIso, ig),
            config,
        ).state
        val oldRevision = state.revision
        val sid = state.sessionId!!

        val call = reducer.reduce(
            state,
            SessionEvent.EnterExcluded("e2", baseWall + 299_000, baseMono + 299_000, "boot1", dateIso, "call"),
            config,
        )
        assertEquals(299, call.state.observedSelectedSeconds)
        assertTrue(call.effects.any { it is SessionEffect.RemoveIntervention })

        val stale = reducer.reduce(
            call.state,
            SessionEvent.DeadlineReached("e3", baseWall + 300_000, baseMono + 300_000, "boot1", dateIso, sid, oldRevision),
            config,
        )
        assertEquals("stale_deadline", stale.rejectedReason)
        assertTrue(stale.effects.isEmpty())
        assertEquals(299, stale.state.observedSelectedSeconds)
    }

    @Test
    fun `trace 5 duplicate 2 minute extension grants exactly 120 extra seconds`() {
        var state = reducer.reduce(
            SessionState(),
            SessionEvent.EnterSelected("e1", baseWall, baseMono, "boot1", dateIso, ig),
            config,
        ).state
        val sid = state.sessionId!!
        val oldRev = state.revision

        state = reducer.reduce(
            state,
            SessionEvent.DeadlineReached("e2", baseWall + 300_000, baseMono + 300_000, "boot1", dateIso, sid, oldRev),
            config,
        ).state
        assertEquals(SessionStateKind.AT_LIMIT, state.kind)

        val ext1 = reducer.reduce(
            state,
            SessionEvent.Extend("ext1", baseWall + 305_000, baseMono + 305_000, "boot1", dateIso, sid, 120),
            config,
        )
        assertEquals(SessionStateKind.ACTIVE, ext1.state.kind)
        assertEquals(420, ext1.state.allowedSeconds)
        assertEquals(1, ext1.state.extensionsUsed)

        // Duplicate delivery with different event ID
        val ext2 = reducer.reduce(
            ext1.state,
            SessionEvent.Extend("ext2", baseWall + 305_100, baseMono + 305_100, "boot1", dateIso, sid, 120),
            config,
        )
        assertEquals("not_at_limit", ext2.rejectedReason)
        assertEquals(420, ext2.state.allowedSeconds)

        // Stale deadline from before extension cannot fire
        val stale = reducer.reduce(
            ext1.state,
            SessionEvent.DeadlineReached("old", baseWall + 310_000, baseMono + 310_000, "boot1", dateIso, sid, oldRev),
            config,
        )
        assertEquals("stale_deadline", stale.rejectedReason)
    }

    @Test
    fun `trace 6 permission loss removes intervention and degrades to manual`() {
        val state = reducer.reduce(
            SessionState(),
            SessionEvent.EnterSelected("e1", baseWall, baseMono, "boot1", dateIso, ig),
            config,
        ).state

        val revoked = reducer.reduce(
            state,
            SessionEvent.PermissionLost("p1", baseWall + 60_000, baseMono + 60_000, "boot1", dateIso),
            config,
        )
        assertEquals(SessionStateKind.MANUAL_ONLY, revoked.state.kind)
        assertTrue(revoked.state.coverageGapDetected)
        assertTrue(revoked.effects.any { it is SessionEffect.RemoveIntervention })
        assertTrue(revoked.effects.any { it is SessionEffect.CancelDeadline })
    }

    @Test
    fun `ambiguous multi window and reboot never charge unknown intervals`() {
        var state = reducer.reduce(
            SessionState(),
            SessionEvent.EnterSelected("e1", baseWall, baseMono, "boot1", dateIso, ig),
            config,
        ).state

        val split = reducer.reduce(
            state,
            SessionEvent.EnterSelected("e2", baseWall + 30_000, baseMono + 30_000, "boot1", dateIso, yt, isAmbiguousMultiWindow = true),
            config,
        )
        assertTrue(split.state.coverageGapDetected)
        assertTrue(split.effects.any { it is SessionEffect.RemoveIntervention })

        val reboot = reducer.reduce(
            split.state,
            SessionEvent.Reboot("r1", baseWall + 3600_000 * 8, 5_000L, "boot2", "2026-12-26"),
            config,
        )
        assertEquals(SessionStateKind.IDLE, reboot.state.kind)
        assertEquals("boot2", reboot.state.lastKnownBootId)
        assertTrue(reboot.state.observedSelectedSeconds < 60)
    }

    @Test
    fun `property fuzz 500 random event sequences preserve core invariants`() {
        val rng = Random(42L)
        var state = SessionState()
        var wall = baseWall
        var mono = baseMono
        var boot = "boot1"

        repeat(500) { idx ->
            wall += rng.nextLong(1_000L, 45_000L)
            mono += rng.nextLong(1_000L, 45_000L)
            val id = "fuzz-$idx"
            val ev: SessionEvent = when (rng.nextInt(10)) {
                0 -> SessionEvent.EnterSelected(id, wall, mono, boot, dateIso, ig)
                1 -> SessionEvent.EnterSelected(id, wall, mono, boot, dateIso, yt)
                2 -> SessionEvent.EnterSelected(id, wall, mono, boot, dateIso, maps, isAmbiguousMultiWindow = rng.nextBoolean())
                3 -> SessionEvent.ScreenOff(id, wall, mono, boot, dateIso)
                4 -> SessionEvent.EnterExcluded(id, wall, mono, boot, dateIso, "call")
                5 -> SessionEvent.DeadlineReached(id, wall, mono, boot, dateIso, state.sessionId ?: "none", state.revision)
                6 -> SessionEvent.Extend(id, wall, mono, boot, dateIso, state.sessionId ?: "none", 120)
                7 -> SessionEvent.PermissionLost(id, wall, mono, boot, dateIso)
                8 -> SessionEvent.Stop(id, wall, mono, boot, dateIso)
                else -> {
                    boot = "boot-$idx"
                    mono = 5_000L
                    SessionEvent.Reboot(id, wall, mono, boot, dateIso)
                }
            }
            val result = reducer.reduce(state, ev, config)
            state = result.state

            // Invariants
            assertTrue("observed must be non-negative", state.observedSelectedSeconds >= 0)
            assertTrue("remaining must be non-negative", state.remainingSeconds >= 0)
            assertTrue("overrun must be non-negative", state.overrunSeconds >= 0)
            if (ev is SessionEvent.PermissionLost || ev is SessionEvent.ScreenOff || ev is SessionEvent.EnterExcluded) {
                assertTrue(
                    "must remove intervention on safety event",
                    result.effects.any { it is SessionEffect.RemoveIntervention },
                )
            }
            // Replay of exact same event ID produces zero effects
            val replay = reducer.reduce(state, ev, config)
            assertEquals("duplicate_event", replay.rejectedReason)
            assertTrue(replay.effects.isEmpty())
        }
    }
}
