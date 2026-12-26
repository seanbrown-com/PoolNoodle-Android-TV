package nl.giejay.mediaslider.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackRoutesTest {
    @Test fun triesEachSourceOnce() {
        val routes = PlaybackRoutes(true)
        assertEquals(Route.ORIGINAL, routes.current)
        assertTrue(routes.advance())
        assertEquals(Route.ADAPTIVE, routes.current)
        assertTrue(routes.advance())
        assertEquals(Route.PLAYBACK, routes.current)
        assertNull(routes.timeoutMs)
        assertFalse(routes.advance())
    }

    @Test fun deniedOriginalUsesNormalViewPermission() {
        val routes = PlaybackRoutes(true)
        assertTrue(routes.advance(accessDenied = true))
        assertEquals(Route.PLAYBACK, routes.current)
    }

    @Test fun noAlternativesPreservesRequestedSource() {
        val routes = PlaybackRoutes(false)
        assertFalse(routes.advance())
        assertNull(routes.timeoutMs)
    }
}
