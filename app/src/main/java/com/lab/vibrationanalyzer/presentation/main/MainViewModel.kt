package com.lab.vibrationanalyzer.presentation.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lab.vibrationanalyzer.domain.system.SystemMessageSource
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ЛР7. ViewModel головного екрана: вибрана вкладка (переживає поворот екрана)
 * і повідомлення оркестратора («⚡ правило спрацювало», «🚨 критичний стан»).
 */
@HiltViewModel
class MainViewModel @Inject constructor(
    systemMessages: SystemMessageSource
) : ViewModel() {

    private val _state = MutableStateFlow(MainState())
    val state: StateFlow<MainState> = _state.asStateFlow()

    private val _events = Channel<MainEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        viewModelScope.launch {
            systemMessages.messages.collect { text ->
                _events.send(if (isAlert(text)) MainEvent.ShowAlert(text) else MainEvent.ShowMessage(text))
            }
        }
    }

    fun onAction(action: MainAction) {
        when (action) {
            is MainAction.TabSelected -> _state.update { it.copy(selectedTab = action.tab) }
        }
    }

    companion object {
        /** Критичний стан показуємо червоним Snackbar. */
        fun isAlert(text: String): Boolean = text.startsWith("🚨")
    }
}
