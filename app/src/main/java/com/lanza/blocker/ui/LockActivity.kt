package com.lanza.blocker.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import com.lanza.blocker.R
import com.lanza.blocker.databinding.ActivityLockBinding
import com.lanza.blocker.storage.SecurityPrefs

class LockActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLockBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Se il PIN non è ancora stato impostato, avvia la configurazione iniziale.
        if (!SecurityPrefs.isPinSet(this)) {
            startActivity(Intent(this, PinSetupActivity::class.java))
            finish()
            return
        }

        binding = ActivityLockBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnUnlock.setOnClickListener {
            val pin = binding.etPin.text?.toString().orEmpty()
            if (SecurityPrefs.checkPin(this, pin)) {
                unlockApp()
            } else {
                Toast.makeText(this, R.string.pin_wrong, Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnFingerprint.setOnClickListener { tryBiometric() }

        if (canUseBiometric()) {
            tryBiometric()
        }
    }

    private fun canUseBiometric(): Boolean {
        val manager = BiometricManager.from(this)
        return manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) ==
                BiometricManager.BIOMETRIC_SUCCESS
    }

    private fun tryBiometric() {
        if (!canUseBiometric()) return

        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    unlockApp()
                }
                // In caso di errore o annullamento, l'utente resta sulla schermata
                // e può usare il PIN come alternativa.
            }
        )

        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(getString(R.string.biometric_prompt_title))
            .setSubtitle(getString(R.string.biometric_prompt_subtitle))
            .setNegativeButtonText(getString(R.string.biometric_prompt_negative))
            .build()

        prompt.authenticate(info)
    }

    private fun unlockApp() {
        com.lanza.blocker.storage.AppLockState.isLocked = false
        startActivity(Intent(this, FolderListActivity::class.java))
        finish()
    }
}
