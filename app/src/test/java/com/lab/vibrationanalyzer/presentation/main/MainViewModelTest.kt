package com.lab.vibrationanalyzer.presentation.main

import com.lab.vibrationanalyzer.domain.system.SystemMessageSource
import com.lab.vibrationanalyzer.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val source = object : SystemMessageSource {
        override val messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    }

    @Test
    fun tabSelectionIsKeptInState() = runTest {
        val vm = MainViewModel(source)
        assertEquals(AppTab.DASHBOARD, vm.state.value.selectedTab)
        vm.onAction(MainAction.TabSelected(AppTab.SETTINGS))
        assertEquals(AppTab.SETTINGS, vm.state.value.selectedTab)
    }

    @Test
    fun systemMessagesBecomeEventsAndAlertsAreMarked() = runTest {
        val vm = MainViewModel(source)
        val events = mutableListOf<MainEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.events.toList(events) }

        source.messages.emit("⚡ Правило: вібрація")
        source.messages.emit("🚨 Критичний стан: RMS 2.1")

        assertEquals(
            listOf(MainEvent.ShowMessage("⚡ Правило: вібрація"), MainEvent.ShowAlert("🚨 Критичний стан: RMS 2.1")),
            events
        )
    }
}
