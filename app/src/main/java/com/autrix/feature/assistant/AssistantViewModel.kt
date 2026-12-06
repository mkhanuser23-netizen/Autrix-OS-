package com.autrix.feature.assistant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.autrix.ai.AssistantRequestContext
import com.autrix.ai.AssistantService
import com.autrix.ai.AssistantUnavailable
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class Exchange(val question: String, val answer: String?, val failed: Boolean = false)

data class AssistantUi(val exchanges: List<Exchange> = emptyList(), val busy: Boolean = false)

@HiltViewModel
class AssistantViewModel @Inject constructor(private val service: AssistantService) : ViewModel() {
    private val _ui = MutableStateFlow(AssistantUi())
    val ui: StateFlow<AssistantUi> = _ui.asStateFlow()
    val aiConfigured: Boolean get() = service.configured

    /** A command AUTRIX handled itself. */
    fun recordLocal(question: String, answer: String) = append(Exchange(question, answer))

    /** Asks the AI service; [onReply] gets the text to speak. */
    fun ask(question: String, context: AssistantRequestContext, onReply: (String) -> Unit) {
        if (_ui.value.busy) return
        if (!service.configured) {
            val msg = "I can handle navigation, music, weather, fuel and theme commands. Open questions need the AUTRIX assistant backend."
            append(Exchange(question, msg, failed = true))
            onReply(msg)
            return
        }
        append(Exchange(question, null))
        _ui.update { it.copy(busy = true) }
        viewModelScope.launch {
            val (answer, failed) = try {
                service.ask(question, context) to false
            } catch (e: AssistantUnavailable) {
                (e.message ?: "The assistant is unavailable.") to true
            }
            _ui.update { u -> u.copy(busy = false, exchanges = u.exchanges.dropLast(1) + Exchange(question, answer, failed)) }
            onReply(answer)
        }
    }

    private fun append(e: Exchange) = _ui.update { it.copy(exchanges = (it.exchanges + e).takeLast(6)) }
}
