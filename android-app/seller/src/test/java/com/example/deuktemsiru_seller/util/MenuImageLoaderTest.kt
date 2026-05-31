package com.example.deuktemsiru_seller.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MenuImageLoaderTest {
    @Test
    fun onlyLocalMenuImagesAreLoaded() {
        val path = "/uploads/menu-images/12345678-1234-4321-8123-123456789abc.jpg"
        assertTrue(menuPath.matches(path))
        assertFalse(menuPath.matches("https://example.com$path"))
        assertFalse(menuPath.matches("//example.com$path"))
        assertFalse(menuPath.matches("$path/other"))
    }
}
