package com.lab.vibrationanalyzer.testutil

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

/**
 * ЛР7. runTest для ViewModel з нескінченними циклами (таймери, телеметрія).
 * Такі цикли живуть у viewModelScope на Dispatchers.Main і не дають runTest завершитись,
 * тому наприкінці тесту скасовуємо viewModelScope кожної створеної VM (як onCleared()).
 */
fun runVmTest(body: suspend TestScope.(track: (ViewModel) -> Unit) -> Unit) = runTest {
    val vms = mutableListOf<ViewModel>()
    try {
        body { vms += it }
    } finally {
        vms.forEach { it.viewModelScope.cancel() }
    }
}
