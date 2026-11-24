package com.lab.vibrationanalyzer.domain.engine

/**
 * ЛР7. Фільтр шуму (шумопоглинання) для захисту від «хибних спрацювань».
 *
 * Проблема: акселерометр іноді видає ОДИН різкий відлік-викид (удар по столу, глюк сенсора,
 * електрична завада). RMS рахується у вікні з 50 відліків, тому один викид 25 м/с²
 * піднімає RMS до 25/√50 ≈ 3.5 м/с² — це вище порогу «Критична» (1.5) і система
 * помилково вмикає сирену на цілу секунду.
 *
 * Рішення: медіанний фільтр з вікном [window] відліків (окремо для кожної осі).
 * Медіана — це середній елемент відсортованого вікна. Один (і навіть два при вікні 5)
 * викиди опиняються на краях відсортованого масиву і на вихід не потрапляють,
 * а плавна зміна сигналу (нахил, робоча вібрація) проходить майже без змін.
 *
 * Чому не середнє арифметичне: середнє «розмазує» викид по вікну (25/5 = 5 м/с²),
 * а медіана його повністю відкидає.
 *
 * Чистий Kotlin без Android — перевіряється юніт-тестами (NoiseFilterTest).
 */
interface NoiseFilter {
    /** Повертає відфільтровані [x, y, z]. */
    fun filter(x: Float, y: Float, z: Float): FloatArray

    /** Забути історію (після паузи сенсора або перемикання фільтра). */
    fun reset()

    /** Короткий опис для екрана. */
    val description: String
}

class MedianNoiseFilter(private val window: Int = 5) : NoiseFilter {

    init {
        require(window >= 3 && window % 2 == 1) { "вікно медіанного фільтра має бути непарним і ≥ 3" }
    }

    // Кільцеві буфери для кожної осі
    private val axes = Array(3) { FloatArray(window) }
    private val sorted = FloatArray(window)   // робочий масив, щоб не створювати новий на кожен відлік
    private var count = 0
    private var head = 0

    override val description: String = "медіанний, вікно $window відліків (~${window * 20} мс)"

    override fun filter(x: Float, y: Float, z: Float): FloatArray {
        axes[0][head] = x
        axes[1][head] = y
        axes[2][head] = z
        head = (head + 1) % window
        if (count < window) count++
        // Поки вікно не заповнене (перші 4 відліки), віддаємо значення як є
        if (count < window) return floatArrayOf(x, y, z)
        return FloatArray(3) { axis -> median(axes[axis]) }
    }

    private fun median(values: FloatArray): Float {
        values.copyInto(sorted)
        sorted.sort()
        return sorted[window / 2]
    }

    override fun reset() {
        count = 0
        head = 0
    }
}

/** «Порожній» фільтр — коли користувач вимкнув шумопоглинання (для порівняння на захисті). */
object NoNoiseFilter : NoiseFilter {
    override fun filter(x: Float, y: Float, z: Float) = floatArrayOf(x, y, z)
    override fun reset() = Unit
    override val description: String = "вимкнено"
}
