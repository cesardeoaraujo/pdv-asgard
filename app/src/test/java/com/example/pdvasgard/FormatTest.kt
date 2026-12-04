package com.example.pdvasgard

import com.example.pdvasgard.util.formatPhone
import org.junit.Assert.assertEquals
import org.junit.Test

class FormatTest {

    @Test
    fun formatPhone_celularAndFixo() {
        assertEquals("(11) 99999-8888", formatPhone("11999998888"))
        assertEquals("(11) 9999-8888", formatPhone("1199998888"))
    }

    @Test
    fun formatPhone_otherLengthsStayAsTyped() {
        assertEquals("123", formatPhone("123"))
    }
}
