package com.deuktemsiru.core

import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CommerceCoreDeviceTest {
    @Test
    fun executesSharedCommerceCoreInEachApp() {
        val noon = LocalTime.NOON
        assertEquals(listOf(noon), CommerceCore.pickupSlots(noon, noon))
        assertEquals(600, CommerceCore.discountPrice(1001, 40))
        assertTrue(CommerceCore.canTransition("CONFIRMED", "PICKED_UP"))
        assertEquals(32, CommerceCore.settlementFee(1050))
    }
}
