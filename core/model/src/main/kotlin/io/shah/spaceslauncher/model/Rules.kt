package io.shah.spaceslauncher.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** What makes a rule hold. */
@Serializable
sealed interface Trigger {
    /** On [days] (ISO: 1 = Monday … 7 = Sunday) from [startMinute] to [endMinute] after midnight; an end before the start runs past midnight, an equal end means the whole day. */
    @Serializable @SerialName("schedule")
    data class Schedule(val days: Set<Int>, val startMinute: Int, val endMinute: Int) : Trigger

    /** While the Bluetooth device [address] is connected. */
    @Serializable @SerialName("bluetooth")
    data class Bluetooth(val address: String, val name: String) : Trigger

    /** While the phone is on the Wi-Fi network [ssid]. */
    @Serializable @SerialName("wifi")
    data class Wifi(val ssid: String) : Trigger
}

/** Switch to [spaceId] while [trigger] holds. Rules sit in priority order in [LauncherConfig.rules]. */
@Serializable
data class Rule(val id: String, val spaceId: String, val trigger: Trigger, val enabled: Boolean = false)

/** The rules that held at the last check, and the Space to go back to when the last one ends. */
@Serializable
data class RuleState(val activeIds: List<String> = emptyList(), val returnTo: String? = null)

/** A rule kept from starting until [untilMs] ("Skip today", "Later"). */
@Serializable
data class RuleSkip(val ruleId: String, val untilMs: Long)

/** The last automatic switch, for the banner and Undo. */
@Serializable
data class AutoSwitch(val toId: String, val fromId: String, val reason: String, val atMs: Long) {
    companion object { const val FOCUS_DONE = "Focus done" }
}
