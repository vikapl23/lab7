package com.lab.vibrationanalyzer.domain.system

import kotlinx.coroutines.flow.SharedFlow

/**
 * ЛР7. Короткі повідомлення системи для користувача («Правило … спрацювало», «Критичний стан»).
 * Окремий інтерфейс, щоб MainViewModel не залежав від усього оркестратора і тестувався з фейком.
 */
interface SystemMessageSource {
    val messages: SharedFlow<String>
}
