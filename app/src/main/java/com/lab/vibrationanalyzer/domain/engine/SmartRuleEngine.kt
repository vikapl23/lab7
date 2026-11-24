package com.lab.vibrationanalyzer.domain.engine

import kotlinx.coroutines.flow.map

import com.lab.vibrationanalyzer.domain.model.RuleAction
import com.lab.vibrationanalyzer.domain.model.RuleEvaluation
import com.lab.vibrationanalyzer.domain.model.RuleFiring
import com.lab.vibrationanalyzer.domain.model.RuleOutputs
import com.lab.vibrationanalyzer.domain.model.RuleSample
import com.lab.vibrationanalyzer.domain.model.SmartRule

/**
 * ЛР7. Двигун smart-правил. Викликається на кожен відлік сенсора (~50 разів/с).
 *
 * Для кожного правила веде маленький автомат станів:
 *
 *   НЕАКТИВНЕ ──(умова тримається ≥ holdMs і минув cooldown)──► АКТИВНЕ   (подія «спрацювало»)
 *   АКТИВНЕ   ──(умова НЕ виконується вже ≥ releaseMs)─────────► НЕАКТИВНЕ (подія «відпущено»)
 *
 * Три механізми проти хибних спрацювань і «брязкоту»:
 *  1. holdMs (debounce): короткий викид, що тримався 20 мс, не вмикає сирену;
 *  2. releaseMs (гістерезис у часі): якщо під час тряски значення на мить падає нижче порогу,
 *     правило не вимикається і не вмикається знову 10 разів на секунду;
 *  3. cooldownMs: після спрацювання повторне спрацювання — не раніше ніж через N мс,
 *     щоб не засипати журнал і хмару однаковими подіями.
 *
 * Чистий Kotlin — перевіряється SmartRuleEngineTest.
 */
class SmartRuleEngine(private val releaseMs: Long = 1_000L) {

    private class Track {
        var conditionSince: Long? = null   // з якого моменту умова виконується безперервно
        var lastTrueAt: Long? = null       // коли умова востаннє виконувалась
        var active = false
        var lastFiredAt: Long? = null
    }

    private val tracks = HashMap<Long, Track>()

    fun evaluate(rules: List<SmartRule>, sample: RuleSample): RuleEvaluation {
        val now = sample.timestampMs
        val active = ArrayList<SmartRule>()
        val fired = ArrayList<RuleFiring>()
        val released = ArrayList<SmartRule>()

        // Правило видалили або вимкнули, поки воно було активне → відпускаємо його
        val enabled = rules.filter { it.enabled }
        val enabledIds = enabled.mapTo(HashSet()) { it.id }
        val iterator = tracks.entries.iterator()
        while (iterator.hasNext()) {
            val (id, track) = iterator.next()
            if (id !in enabledIds) {
                if (track.active) rules.firstOrNull { it.id == id }?.let(released::add)
                iterator.remove()
            }
        }

        for (rule in enabled) {
            val value = rule.metric.valueOf(sample)
            val condition = value != null && rule.operator.test(value, rule.threshold)
            val t = tracks.getOrPut(rule.id) { Track() }

            if (condition) {
                if (t.conditionSince == null) t.conditionSince = now
                t.lastTrueAt = now
            } else {
                t.conditionSince = null
            }

            if (!t.active) {
                val since = t.conditionSince
                val held = condition && since != null && now - since >= rule.holdMs
                val last = t.lastFiredAt
                val cooled = last == null || now - last >= rule.cooldownMs
                if (held && cooled) {
                    t.active = true
                    t.lastFiredAt = now
                    fired += RuleFiring(rule, value!!, now)
                }
            } else {
                val lastTrue = t.lastTrueAt
                if (!condition && (lastTrue == null || now - lastTrue >= releaseMs)) {
                    t.active = false
                    released += rule
                }
            }
            if (t.active) active += rule
        }

        return RuleEvaluation(
            active = active,
            fired = fired,
            released = released,
            outputs = RuleOutputs(
                vibrate = active.any { it.action == RuleAction.VIBRATE },
                torch = active.any { it.action == RuleAction.FLASHLIGHT },
                hubAlarm = active.any { it.action == RuleAction.BLE_ALARM },
                activeRuleNames = active.map { it.name }
            )
        )
    }

    /** id правил, активних зараз. */
    val activeIds: Set<Long> get() = tracks.filterValues { it.active }.keys

    fun reset() = tracks.clear()
}
