package com.autrix

import com.autrix.core.model.Reading
import com.autrix.motion.compassPoint
import com.autrix.motion.motionFrom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionTest {
    @Test fun convertsGpsSpeedAndHeading() {
        val m = motionFrom(speedMps = 20f, bearing = 42f, timeMillis = 1)
        assertEquals(72.0, (m.speedKmh as Reading.Live).value, 0.01)
        assertEquals(42.0, (m.headingDeg as Reading.Live).value, 0.01)
    }

    @Test fun noHeadingWhenStoppedAndNoSpeedWhenNotReported() {
        assertTrue(motionFrom(0.5f, 120f, 1).headingDeg is Reading.Unavailable)
        assertTrue(motionFrom(null, 120f, 1).speedKmh is Reading.Unavailable)
    }

    @Test fun compassPoints() {
        assertEquals("N", compassPoint(0.0))
        assertEquals("NE", compassPoint(42.0))
        assertEquals("N", compassPoint(350.0))
        assertEquals("SW", compassPoint(225.0))
    }

    @Test fun spokenSpeedNamesItsSource() {
        val live = com.autrix.feature.home.speedDescription(com.autrix.feature.home.SpeedSource(61.6, "km/h · GPS speed", false), 42.0)
        assertEquals("Speed 62 kilometres per hour, gps speed. Heading 42 degrees NE.", live)
        val demo = com.autrix.feature.home.speedDescription(com.autrix.feature.home.SpeedSource(100.0, "km/h · DEMO DATA", true), null)
        assertEquals("Speed 100 kilometres per hour, demo data. Heading unknown.", demo)
    }
}
