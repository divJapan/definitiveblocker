package com.lanza.blocker.ui

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import com.lanza.blocker.storage.AppLockState

/**
 * Tutte le schermate dell'app "protette" (elenco cartelle, dettaglio
 * cartella, visualizzatore foto) estendono questa classe: ad ogni ripresa
 * in primo piano controllano se l'app era stata messa in background, e in
 * tal caso rimandano subito alla schermata di blocco.
 */
abstract class BaseActivity : AppCompatActivity() {

    override fun onResume() {
        super.onResume()
        if (AppLockState.isLocked) {
            val intent = Intent(this, LockActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
            finish()
        }
    }
}
