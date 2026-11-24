package com.lab.vibrationanalyzer.domain.model


/** Що сталося з відліком, переданим у [CloudRepository.offer]. */
sealed interface OfferResult {
    data object Skipped : OfferResult                    // ще не час відправляти
    data class Sent(val remoteId: String) : OfferResult  // успішно, сервер повернув id
    data object Queued : OfferResult                     // немає інтернету → Pending
    data class Failed(val error: String) : OfferResult   // помилка мережі/сервера
}
