package com.example.pdvasgard.data

import android.content.Context
import com.example.pdvasgard.util.PixConfig

/** Preferências simples: vendedor do turno e dados do Pix do campo. */
class AppPrefs(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("asgard_prefs", Context.MODE_PRIVATE)

    var currentOperatorId: Long
        get() = prefs.getLong(KEY_OPERATOR, NO_OPERATOR)
        set(value) = prefs.edit().putLong(KEY_OPERATOR, value).apply()

    var pix: PixConfig
        get() = PixConfig(
            key = prefs.getString(KEY_PIX_KEY, "").orEmpty(),
            merchantName = prefs.getString(KEY_PIX_NAME, "").orEmpty(),
            city = prefs.getString(KEY_PIX_CITY, "").orEmpty()
        )
        set(value) {
            prefs.edit()
                .putString(KEY_PIX_KEY, value.key)
                .putString(KEY_PIX_NAME, value.merchantName)
                .putString(KEY_PIX_CITY, value.city)
                .apply()
        }

    companion object {
        const val NO_OPERATOR = -1L
        private const val KEY_OPERATOR = "current_operator"
        private const val KEY_PIX_KEY = "pix_key"
        private const val KEY_PIX_NAME = "pix_name"
        private const val KEY_PIX_CITY = "pix_city"
    }
}
