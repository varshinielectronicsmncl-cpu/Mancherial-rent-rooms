package com.example

import com.example.data.AuthManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun indianPhoneNormalization_validAndInvalidCases() {
        assertEquals("+919876543210", AuthManager.normalizeIndianPhone("9876543210"))
        assertEquals("+916123456789", AuthManager.normalizeIndianPhone("+91 61234-56789"))
        assertEquals("+917981234560", AuthManager.normalizeIndianPhone("07981234560"))
        assertNull(AuthManager.normalizeIndianPhone("5123456789")) // Indian mobile numbers start with 6-9
        assertNull(AuthManager.normalizeIndianPhone("98765"))
    }
}
