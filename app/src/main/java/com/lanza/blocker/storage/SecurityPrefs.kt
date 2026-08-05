package com.lanza.blocker.storage

import android.content.Context
import java.security.MessageDigest

/**
 * Salva e verifica il PIN dell'utente. Il PIN non viene mai salvato in chiaro:
 * viene memorizzato solo il suo hash SHA-256.
 */
object SecurityPrefs {

    private const val PREFS = "lanza_blocker_security"
    private const val KEY_PIN_HASH = "pin_hash"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isPinSet(context: Context): Boolean =
        prefs(context).contains(KEY_PIN_HASH)

    fun setPin(context: Context, pin: String) {
        prefs(context).edit().putString(KEY_PIN_HASH, hash(pin)).apply()
    }

    fun checkPin(context: Context, pin: String): Boolean {
        val saved = prefs(context).getString(KEY_PIN_HASH, null) ?: return false
        return saved == hash(pin)
    }

    private fun hash(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
