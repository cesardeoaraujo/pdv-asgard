package com.example.pdvasgard.util

import java.util.Locale

/** Mostra o celular como (11) 99999-8888 (ou (11) 9999-8888). Outros formatos ficam como estão. */
fun formatPhone(raw: String): String {
    val digits = raw.filter { it.isDigit() }
    return when (digits.length) {
        11 -> "(${digits.take(2)}) ${digits.substring(2, 7)}-${digits.substring(7)}"
        10 -> "(${digits.take(2)}) ${digits.substring(2, 6)}-${digits.substring(6)}"
        else -> raw
    }
}

/** Valor em reais no formato brasileiro: R$ 12,50. */
fun formatBrl(value: Double): String =
    String.format(Locale.forLanguageTag("pt-BR"), "R$ %.2f", value)
