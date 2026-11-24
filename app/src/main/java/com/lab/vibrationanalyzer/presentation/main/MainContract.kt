package com.lab.vibrationanalyzer.presentation.main

// State головного екрана: яка вкладка відкрита.
data class MainState(
    val selectedTab: AppTab = AppTab.DASHBOARD
)

sealed interface MainAction {
    data class TabSelected(val tab: AppTab) : MainAction
}

/** Повідомлення системи (правила, тривога) — показуються на будь-якій вкладці. */
sealed interface MainEvent {
    data class ShowMessage(val text: String) : MainEvent
    data class ShowAlert(val text: String) : MainEvent
}
