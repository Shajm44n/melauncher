package io.shah.spaceslauncher.auto

import io.shah.spaceslauncher.control.SpaceController
import io.shah.spaceslauncher.data.ConfigRepository
import io.shah.spaceslauncher.model.AutoSwitch
import io.shah.spaceslauncher.model.LauncherConfig
import io.shah.spaceslauncher.switching.RuleContext
import io.shah.spaceslauncher.switching.RuleEngine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.ZoneId

/** What the phone senses: connected Bluetooth devices and the Wi-Fi network's name. */
data class Sensors(val bluetooth: Set<String> = emptySet(), val wifi: String? = null, val wifiKnown: Boolean = true)

/**
 * Runs the rule engine against the phone and switches Space through [controller]. Called on every trigger event
 * (alarm, Bluetooth, Wi-Fi, boot, coming back to home); [onArm] schedules the next alarm afterwards.
 */
class AutoSwitcher(
    private val store: ConfigRepository,
    private val controller: SpaceController,
    private val clock: () -> Long = System::currentTimeMillis,
    private val zone: () -> ZoneId = ZoneId::systemDefault,
    private val sensors: () -> Sensors,
    private val onArm: (LauncherConfig) -> Unit = {},
) {
    private val mutex = Mutex()

    suspend fun config(): LauncherConfig? = store.config.first()

    suspend fun check() = mutex.withLock {
        val c = store.config.first()?.takeIf { it.firstRunDone } ?: return@withLock
        val now = clock()
        // A Focus session that has run out goes back to where it came from.
        val focusEnd = io.shah.spaceslauncher.switching.SpaceSwitcher.focusEnd(c)
        if (focusEnd != null && now >= focusEnd) {
            val back = io.shah.spaceslauncher.switching.SpaceSwitcher.focusBack(c)
            controller.select(back)
            store.update { latest -> if (latest.currentId == back) latest.copy(lastAuto = AutoSwitch(back, c.currentId, AutoSwitch.FOCUS_DONE, now)) else latest }
        }
        val s = sensors()
        val cur = store.config.first() ?: return@withLock
        val d = RuleEngine.evaluate(cur, RuleContext(now, zone(), s.bluetooth, s.wifi, s.wifiKnown))
        d.switchTo?.let { controller.select(it) }
        store.update { latest ->
            val switched = d.switchTo != null && latest.currentId == d.switchTo
            latest.copy(
                ruleState = d.state,
                skips = latest.skips.filter { it.untilMs > now },
                lastAuto = if (switched) AutoSwitch(d.switchTo!!, cur.currentId, d.reason.orEmpty(), now) else latest.lastAuto,
            )
        }
        store.config.first()?.let(onArm)
    }

    /** Go back to where the last automatic switch came from. Counts as a manual switch: it holds until the next event. */
    suspend fun undo() = mutex.withLock {
        val a = store.config.first()?.lastAuto ?: return@withLock
        controller.select(a.fromId)
        store.update { it.copy(lastAuto = null) }
    }

    suspend fun skipToday(ruleId: String) {
        store.update { RuleEngine.skipToday(it, ruleId, clock(), zone()) }
        check()
    }

    suspend fun later(ruleId: String) {
        store.update { RuleEngine.later(it, ruleId, clock(), zone()) }
        check()
    }
}
