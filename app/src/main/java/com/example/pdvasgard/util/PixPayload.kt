package com.example.pdvasgard.util

import java.text.Normalizer
import java.util.Locale

/** Dados do recebedor Pix do campo. */
data class PixConfig(
    val key: String = "",
    val merchantName: String = "",
    val city: String = ""
) {
    val isComplete: Boolean
        get() = Pix.isValidKey(key) && merchantName.isNotBlank() && city.isNotBlank()
}

/**
 * Gera o código "copia e cola" do Pix estático (BR Code / EMV, padrão do Banco Central).
 * Função pura, sem dependência de Android.
 */
object Pix {

    private val emailRegex = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

    fun isValidKey(raw: String): Boolean {
        val value = raw.trim()
        return if (value.contains("@")) {
            emailRegex.matches(value)
        } else {
            value.filter { it.isDigit() }.length in 10..13
        }
    }

    /** E-mail fica igual; celular vira o formato +55DDDNUMERO exigido pelo Pix. */
    fun normalizeKey(raw: String): String {
        val value = raw.trim()
        if (value.contains("@")) return value.lowercase(Locale.ROOT)
        val digits = value.filter { it.isDigit() }
        return if (digits.length == 12 || digits.length == 13) {
            if (digits.startsWith("55")) "+$digits" else "+55$digits"
        } else {
            "+55$digits"
        }
    }

    /** Monta o payload completo. [amount] em reais; [txid] identifica a comanda. */
    fun payload(config: PixConfig, amount: Double, txid: String): String {
        val merchantAccount = tlv("00", "br.gov.bcb.pix") + tlv("01", normalizeKey(config.key))
        val body = tlv("00", "01") +
            tlv("26", merchantAccount) +
            tlv("52", "0000") +
            tlv("53", "986") +
            tlv("54", String.format(Locale.US, "%.2f", amount)) +
            tlv("58", "BR") +
            tlv("59", clean(config.merchantName, 25)) +
            tlv("60", clean(config.city, 15)) +
            tlv("62", tlv("05", clean(txid, 25).ifEmpty { "***" }))
        val withCrcHeader = body + "6304"
        return withCrcHeader + crc16(withCrcHeader)
    }

    /** CRC-16/CCITT-FALSE, exigido pelo padrão Pix. */
    fun crc16(input: String): String {
        var crc = 0xFFFF
        for (b in input.toByteArray(Charsets.US_ASCII)) {
            crc = crc xor ((b.toInt() and 0xFF) shl 8)
            repeat(8) {
                crc = if ((crc and 0x8000) != 0) ((crc shl 1) xor 0x1021) and 0xFFFF
                else (crc shl 1) and 0xFFFF
            }
        }
        return String.format(Locale.US, "%04X", crc)
    }

    private fun tlv(id: String, value: String): String =
        id + value.length.toString().padStart(2, '0') + value

    /** Remove acentos e caracteres fora de A-Z/0-9, como o padrão exige. */
    private fun clean(value: String, max: Int): String {
        val ascii = Normalizer.normalize(value, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}"), "")
            .uppercase(Locale.ROOT)
            .replace(Regex("[^A-Z0-9 ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        return ascii.take(max)
    }
}
