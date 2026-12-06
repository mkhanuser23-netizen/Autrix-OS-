package com.autrix.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IntelligenceTest {
    @Test fun parsesLocalCommands() {
        assertEquals(AssistantIntent.Navigate("Yas Mall"), LocalIntentParser.parse("Take me to Yas Mall"))
        assertEquals(AssistantIntent.Navigate("the airport"), LocalIntentParser.parse("navigate to the airport."))
        assertEquals(AssistantIntent.Media(MediaAction.NEXT), LocalIntentParser.parse("Next song"))
        assertEquals(AssistantIntent.Weather, LocalIntentParser.parse("What's the weather like?"))
        assertEquals(AssistantIntent.Fuel, LocalIntentParser.parse("How much fuel do I have"))
        assertEquals(AssistantIntent.Theme(true), LocalIntentParser.parse("switch to night mode"))
        assertEquals(AssistantIntent.Open(AutrixModule.GARAGE), LocalIntentParser.parse("open garage"))
        assertNull(LocalIntentParser.parse("tell me a joke"))
    }

    @Test fun lowFuelOnlyFromLiveData() {
        val live = SuggestionEngine.suggest(AssistantContext(hour = 12, driving = true, fuelPercent = Reading.Live(9.0, 0)))
        assertEquals("fuel", live.first().id)
        assertTrue(live.first().urgent)
        val demo = SuggestionEngine.suggest(AssistantContext(hour = 12, driving = true, fuelPercent = Reading.Demo(9.0)))
        assertTrue(demo.none { it.id == "fuel" })
    }

    @Test fun morningSuggestsRecentDestination() {
        val s = SuggestionEngine.suggest(AssistantContext(hour = 8, driving = false, recentDestination = "Office"))
        assertTrue(s.any { it.intent == AssistantIntent.Navigate("Office") })
    }

    @Test fun spokenRepliesStayShort() {
        assertEquals("It is sunny. Highs of 30.", shortenForSpeech("**It is sunny.** Highs of 30. Lows of 20 tonight."))
        val long = shortenForSpeech((1..80).joinToString(" ") { "word" }, maxWords = 10)
        assertEquals(10, long.removeSuffix("…").split(' ').size)
    }
}
