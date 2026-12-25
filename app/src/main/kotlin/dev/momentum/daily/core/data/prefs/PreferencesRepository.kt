package dev.momentum.daily.core.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.momentum.domain.planner.EnergyBand
import dev.momentum.domain.rewards.EarnedEntertainmentPolicy
import dev.momentum.domain.streak.HomeZonePolicy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.ZoneId

private val Context.momentumDataStore: DataStore<Preferences> by preferencesDataStore(name = "momentum_prefs")

enum class AppearanceMode {
    SYSTEM,
    LIGHT,
    DARK,
}

data class UserPreferences(
    val onboardingCompleted: Boolean = false,
    val onboardingStep: Int = 0,
    val interests: Set<String> = emptySet(),
    val dreamText: String = "",
    val triggers: Set<String> = emptySet(),
    val homeZonePolicy: HomeZonePolicy = HomeZonePolicy(ZoneId.systemDefault().id),
    val appearanceMode: AppearanceMode = AppearanceMode.SYSTEM,
    val reduceMotion: Boolean = false,
    val showMascot: Boolean = true,
    val showStreak: Boolean = true,
    val showXpAndSkills: Boolean = true,
    val graceEnabled: Boolean = true,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
    val quietStartHour: Int = 22,
    val quietEndHour: Int = 7,
    val lastRemindedDateIso: String? = null,
    val lastDismissedReminderDateIso: String? = null,
    val earnedEntertainmentEnabled: Boolean = false,
    val earnedDailyCapMinutes: Int = 30,
    val earnedCarryoverEnabled: Boolean = false,
    val earnedEligibleGroupIds: Set<String> = emptySet(),
    val selectedEnergy: EnergyBand = EnergyBand.LOW,
    val pausedUntilWallMs: Long? = null,
    val experimentalBanditEnabled: Boolean = false,
    val retainRawSlicesOver24h: Boolean = false,
    val pilotOptIn: Boolean = false,
    val pilotStartDateIso: String? = null,
    val graceInfoShownForSeq: Long = -1L,
    val milestoneAckDay: Int = 0,
    val lastCelebratedEventId: String? = null,
) {
    fun toEarnedPolicy(): EarnedEntertainmentPolicy = EarnedEntertainmentPolicy(
        enabled = earnedEntertainmentEnabled,
        eligibleGroupIds = earnedEligibleGroupIds,
        dailyIssuanceCapSeconds = earnedDailyCapMinutes.coerceIn(5, 180) * 60,
        carryoverEnabled = earnedCarryoverEnabled,
    )
}

class PreferencesRepository(private val dataStore: DataStore<Preferences>) {

    constructor(context: Context) : this(context.momentumDataStore)

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val ONBOARDING_STEP = intPreferencesKey("onboarding_step")
        val INTERESTS = stringSetPreferencesKey("interests")
        val DREAM_TEXT = stringPreferencesKey("dream_text")
        val TRIGGERS = stringSetPreferencesKey("triggers")
        val ACTIVE_ZONE = stringPreferencesKey("active_zone")
        val PENDING_ZONE = stringPreferencesKey("pending_zone")
        val PENDING_ZONE_AFTER_SEQ = longPreferencesKey("pending_zone_after_seq")
        val APPEARANCE_MODE = stringPreferencesKey("appearance_mode")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val SHOW_MASCOT = booleanPreferencesKey("show_mascot")
        val SHOW_STREAK = booleanPreferencesKey("show_streak")
        val SHOW_XP = booleanPreferencesKey("show_xp")
        val GRACE_ENABLED = booleanPreferencesKey("grace_enabled")
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val QUIET_START_HOUR = intPreferencesKey("quiet_start_hour")
        val QUIET_END_HOUR = intPreferencesKey("quiet_end_hour")
        val LAST_REMINDED_DATE = stringPreferencesKey("last_reminded_date")
        val LAST_DISMISSED_REMINDER_DATE = stringPreferencesKey("last_dismissed_reminder_date")
        val EARNED_ENABLED = booleanPreferencesKey("earned_enabled")
        val EARNED_CAP_MIN = intPreferencesKey("earned_cap_min")
        val EARNED_CARRYOVER = booleanPreferencesKey("earned_carryover")
        val EARNED_GROUPS = stringSetPreferencesKey("earned_groups")
        val SELECTED_ENERGY = stringPreferencesKey("selected_energy")
        val PAUSED_UNTIL_MS = longPreferencesKey("paused_until_ms")
        val BANDIT_ENABLED = booleanPreferencesKey("bandit_enabled")
        val RETAIN_RAW_SLICES = booleanPreferencesKey("retain_raw_slices")
        val PILOT_OPT_IN = booleanPreferencesKey("pilot_opt_in")
        val PILOT_START_DATE = stringPreferencesKey("pilot_start_date")
        val GRACE_INFO_SHOWN_SEQ = longPreferencesKey("grace_info_shown_seq")
        val MILESTONE_ACK_DAY = intPreferencesKey("milestone_ack_day")
        val LAST_CELEBRATED_EVENT = stringPreferencesKey("last_celebrated_event")
    }

    val preferences: Flow<UserPreferences> = dataStore.data.map { p ->
        UserPreferences(
            onboardingCompleted = p[Keys.ONBOARDING_COMPLETED] ?: false,
            onboardingStep = p[Keys.ONBOARDING_STEP] ?: 0,
            interests = p[Keys.INTERESTS] ?: emptySet(),
            dreamText = p[Keys.DREAM_TEXT] ?: "",
            triggers = p[Keys.TRIGGERS] ?: emptySet(),
            homeZonePolicy = HomeZonePolicy(
                activeZoneId = p[Keys.ACTIVE_ZONE] ?: ZoneId.systemDefault().id,
                pendingZoneId = p[Keys.PENDING_ZONE],
                pendingEffectiveAfterSequenceId = p[Keys.PENDING_ZONE_AFTER_SEQ],
            ),
            appearanceMode = p[Keys.APPEARANCE_MODE]?.let {
                runCatching { AppearanceMode.valueOf(it) }.getOrNull()
            } ?: AppearanceMode.SYSTEM,
            reduceMotion = p[Keys.REDUCE_MOTION] ?: false,
            showMascot = p[Keys.SHOW_MASCOT] ?: true,
            showStreak = p[Keys.SHOW_STREAK] ?: true,
            showXpAndSkills = p[Keys.SHOW_XP] ?: true,
            graceEnabled = p[Keys.GRACE_ENABLED] ?: true,
            reminderEnabled = p[Keys.REMINDER_ENABLED] ?: false,
            reminderHour = p[Keys.REMINDER_HOUR] ?: 20,
            reminderMinute = p[Keys.REMINDER_MINUTE] ?: 0,
            quietStartHour = p[Keys.QUIET_START_HOUR] ?: 22,
            quietEndHour = p[Keys.QUIET_END_HOUR] ?: 7,
            lastRemindedDateIso = p[Keys.LAST_REMINDED_DATE],
            lastDismissedReminderDateIso = p[Keys.LAST_DISMISSED_REMINDER_DATE],
            earnedEntertainmentEnabled = p[Keys.EARNED_ENABLED] ?: false,
            earnedDailyCapMinutes = p[Keys.EARNED_CAP_MIN] ?: 30,
            earnedCarryoverEnabled = p[Keys.EARNED_CARRYOVER] ?: false,
            earnedEligibleGroupIds = p[Keys.EARNED_GROUPS] ?: emptySet(),
            selectedEnergy = p[Keys.SELECTED_ENERGY]?.let {
                runCatching { EnergyBand.valueOf(it) }.getOrNull()
            } ?: EnergyBand.LOW,
            pausedUntilWallMs = p[Keys.PAUSED_UNTIL_MS]?.takeIf { it > 0L },
            experimentalBanditEnabled = p[Keys.BANDIT_ENABLED] ?: false,
            retainRawSlicesOver24h = p[Keys.RETAIN_RAW_SLICES] ?: false,
            pilotOptIn = p[Keys.PILOT_OPT_IN] ?: false,
            pilotStartDateIso = p[Keys.PILOT_START_DATE],
            graceInfoShownForSeq = p[Keys.GRACE_INFO_SHOWN_SEQ] ?: -1L,
            milestoneAckDay = p[Keys.MILESTONE_ACK_DAY] ?: 0,
            lastCelebratedEventId = p[Keys.LAST_CELEBRATED_EVENT],
        )
    }

    suspend fun current(): UserPreferences = preferences.first()

    suspend fun updateOnboardingStep(step: Int) = edit { it[Keys.ONBOARDING_STEP] = step }
    suspend fun completeOnboarding() = edit {
        it[Keys.ONBOARDING_COMPLETED] = true
        it[Keys.ONBOARDING_STEP] = 99
    }
    suspend fun setInterests(interests: Set<String>) = edit { it[Keys.INTERESTS] = interests }
    suspend fun setDreamText(dream: String) = edit { it[Keys.DREAM_TEXT] = dream.take(200) }
    suspend fun setTriggers(triggers: Set<String>) = edit { it[Keys.TRIGGERS] = triggers }
    suspend fun setHomeZonePolicy(policy: HomeZonePolicy) = edit {
        it[Keys.ACTIVE_ZONE] = policy.activeZoneId
        val pendingZone = policy.pendingZoneId
        val pendingSeq = policy.pendingEffectiveAfterSequenceId
        if (pendingZone != null && pendingSeq != null) {
            it[Keys.PENDING_ZONE] = pendingZone
            it[Keys.PENDING_ZONE_AFTER_SEQ] = pendingSeq
        } else {
            it.remove(Keys.PENDING_ZONE)
            it.remove(Keys.PENDING_ZONE_AFTER_SEQ)
        }
    }
    suspend fun setAppearanceMode(mode: AppearanceMode) = edit { it[Keys.APPEARANCE_MODE] = mode.name }
    suspend fun setReduceMotion(enabled: Boolean) = edit { it[Keys.REDUCE_MOTION] = enabled }
    suspend fun setShowMascot(show: Boolean) = edit { it[Keys.SHOW_MASCOT] = show }
    suspend fun setShowStreak(show: Boolean) = edit { it[Keys.SHOW_STREAK] = show }
    suspend fun setShowXpAndSkills(show: Boolean) = edit { it[Keys.SHOW_XP] = show }
    suspend fun setGraceEnabled(enabled: Boolean) = edit { it[Keys.GRACE_ENABLED] = enabled }
    suspend fun setReminder(enabled: Boolean, hour: Int, minute: Int) = edit {
        it[Keys.REMINDER_ENABLED] = enabled
        it[Keys.REMINDER_HOUR] = hour.coerceIn(0, 23)
        it[Keys.REMINDER_MINUTE] = minute.coerceIn(0, 59)
    }
    suspend fun setQuietHours(startHour: Int, endHour: Int) = edit {
        it[Keys.QUIET_START_HOUR] = startHour.coerceIn(0, 23)
        it[Keys.QUIET_END_HOUR] = endHour.coerceIn(0, 23)
    }
    suspend fun markReminded(dateIso: String) = edit { it[Keys.LAST_REMINDED_DATE] = dateIso }
    suspend fun markReminderDismissed(dateIso: String) = edit { it[Keys.LAST_DISMISSED_REMINDER_DATE] = dateIso }
    suspend fun setEarnedEntertainment(enabled: Boolean, capMinutes: Int = 30, eligibleGroups: Set<String> = emptySet()) = edit {
        it[Keys.EARNED_ENABLED] = enabled
        it[Keys.EARNED_CAP_MIN] = capMinutes.coerceIn(5, 180)
        it[Keys.EARNED_GROUPS] = eligibleGroups
    }
    suspend fun setSelectedEnergy(energy: EnergyBand) = edit { it[Keys.SELECTED_ENERGY] = energy.name }
    suspend fun setPausedUntil(wallMs: Long?) = edit {
        if (wallMs == null || wallMs <= 0L) it.remove(Keys.PAUSED_UNTIL_MS) else it[Keys.PAUSED_UNTIL_MS] = wallMs
    }
    suspend fun setBanditEnabled(enabled: Boolean) = edit { it[Keys.BANDIT_ENABLED] = enabled }
    suspend fun setRetainRawSlices(retain: Boolean) = edit { it[Keys.RETAIN_RAW_SLICES] = retain }
    suspend fun setPilot(optIn: Boolean, startDateIso: String?) = edit {
        it[Keys.PILOT_OPT_IN] = optIn
        if (startDateIso != null) it[Keys.PILOT_START_DATE] = startDateIso else it.remove(Keys.PILOT_START_DATE)
    }
    suspend fun ackGraceInfo(seq: Long) = edit { it[Keys.GRACE_INFO_SHOWN_SEQ] = seq }
    suspend fun ackMilestone(day: Int) = edit { it[Keys.MILESTONE_ACK_DAY] = day }
    suspend fun setLastCelebratedEvent(eventId: String) = edit { it[Keys.LAST_CELEBRATED_EVENT] = eventId }

    suspend fun clearAll() {
        dataStore.edit { it.clear() }
    }

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        dataStore.edit(block)
    }
}
