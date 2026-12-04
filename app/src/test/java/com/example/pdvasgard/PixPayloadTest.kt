package com.example.pdvasgard

import com.example.pdvasgard.util.Pix
import com.example.pdvasgard.util.PixConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PixPayloadTest {

    @Test
    fun crc16_matchesCcittFalseCheckValue() {
        // Valor de referência do CRC-16/CCITT-FALSE para "123456789"
        assertEquals("29B1", Pix.crc16("123456789"))
    }

    @Test
    fun normalizeKey_addsCountryCodeToPhone() {
        assertEquals("+5511999998888", Pix.normalizeKey("(11) 99999-8888"))
        assertEquals("+5511999998888", Pix.normalizeKey("5511999998888"))
    }

    @Test
    fun normalizeKey_lowercasesEmail() {
        assertEquals("campo@exemplo.com", Pix.normalizeKey("Campo@Exemplo.com"))
    }

    @Test
    fun isValidKey_acceptsEmailAndPhone_rejectsGarbage() {
        assertTrue(Pix.isValidKey("campo@exemplo.com"))
        assertTrue(Pix.isValidKey("11999998888"))
        assertFalse(Pix.isValidKey("abc"))
        assertFalse(Pix.isValidKey("campo@"))
    }

    @Test
    fun payload_hasCorrectFieldsAndValidCrc() {
        val config = PixConfig(key = "campo@exemplo.com", merchantName = "Asgard Campo", city = "São Paulo")
        val payload = Pix.payload(config, 20.0, "ASGARD7")

        assertTrue(payload.startsWith("000201"))
        assertTrue(payload.contains("0014br.gov.bcb.pix"))
        assertTrue(payload.contains("0117campo@exemplo.com"))
        assertTrue(payload.contains("5405" + "20.00"))
        assertTrue(payload.contains("5802BR"))
        assertTrue(payload.contains("5912ASGARD CAMPO"))
        assertTrue(payload.contains("6009SAO PAULO"))

        // O CRC final deve ser o CRC de tudo que vem antes dele, incluindo "6304"
        val withoutCrc = payload.dropLast(4)
        assertTrue(withoutCrc.endsWith("6304"))
        assertEquals(payload.takeLast(4), Pix.crc16(withoutCrc))
    }

    @Test
    fun payload_amountUsesDotDecimal() {
        val config = PixConfig(key = "11999998888", merchantName = "Campo", city = "Santos")
        val payload = Pix.payload(config, 32.5, "ASGARD1")
        assertTrue(payload.contains("540532.50"))
    }
}
