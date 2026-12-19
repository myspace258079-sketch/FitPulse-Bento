package com.fitpulse.bento.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class GreetingResolverTest {
    @Test
    fun resolvesEveryLocalTimeBucketBoundary() {
        assertEquals(GreetingTimeOfDay.NIGHT, GreetingResolver.resolve(4, 59))
        assertEquals(GreetingTimeOfDay.MORNING, GreetingResolver.resolve(5, 0))
        assertEquals(GreetingTimeOfDay.MORNING, GreetingResolver.resolve(11, 59))
        assertEquals(GreetingTimeOfDay.AFTERNOON, GreetingResolver.resolve(12, 0))
        assertEquals(GreetingTimeOfDay.AFTERNOON, GreetingResolver.resolve(16, 59))
        assertEquals(GreetingTimeOfDay.EVENING, GreetingResolver.resolve(17, 0))
        assertEquals(GreetingTimeOfDay.EVENING, GreetingResolver.resolve(20, 59))
        assertEquals(GreetingTimeOfDay.NIGHT, GreetingResolver.resolve(21, 0))
        assertEquals(GreetingTimeOfDay.NIGHT, GreetingResolver.resolve(0, 0))
    }

    @Test
    fun providesBilingualGreetingLabels() {
        assertEquals("Good Morning", GreetingResolver.resolve(8).english)
        assertEquals("शुभ सकाळ", GreetingResolver.resolve(8).marathi)
    }
}
