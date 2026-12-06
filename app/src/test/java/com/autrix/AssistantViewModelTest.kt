package com.autrix

import com.autrix.ai.AssistantRequestContext
import com.autrix.ai.AssistantService
import com.autrix.ai.AssistantUnavailable
import com.autrix.feature.assistant.AssistantViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AssistantViewModelTest {
    private class FakeService(override val configured: Boolean, val answer: () -> String) : AssistantService {
        var lastContext: AssistantRequestContext? = null
        override suspend fun ask(message: String, context: AssistantRequestContext): String { lastContext = context; return answer() }
    }

    private val ctx = AssistantRequestContext(driving = true, localTime = "08:00:00")

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    @Test fun answersFromService() {
        val service = FakeService(true) { "Sunny all day." }
        val vm = AssistantViewModel(service)
        var spoken = ""
        vm.ask("Will it rain?", ctx) { spoken = it }
        assertEquals("Sunny all day.", spoken)
        assertFalse(vm.ui.value.busy)
        assertEquals("Sunny all day.", vm.ui.value.exchanges.single().answer)
        assertTrue(service.lastContext!!.driving)
    }

    @Test fun failuresAreShownNotInvented() {
        val vm = AssistantViewModel(FakeService(true) { throw AssistantUnavailable("No connection to the assistant.") })
        vm.ask("Hi", ctx) {}
        val e = vm.ui.value.exchanges.single()
        assertTrue(e.failed)
        assertEquals("No connection to the assistant.", e.answer)
    }

    @Test fun withoutBackendExplainsLocalCommands() {
        var spoken = ""
        AssistantViewModel(FakeService(false) { error("must not be called") }).ask("Tell me a joke", ctx) { spoken = it }
        assertTrue(spoken.contains("backend"))
    }
}
