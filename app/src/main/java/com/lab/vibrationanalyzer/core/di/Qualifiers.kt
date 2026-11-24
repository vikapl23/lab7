package com.lab.vibrationanalyzer.core.di

import javax.inject.Qualifier

/** CoroutineScope рівня додатка: живе весь час процесу (оркестратор, синхронізація, BLE). */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope

/** Диспетчер для роботи з диском і мережею (Dispatchers.IO; у тестах — тестовий). */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher
