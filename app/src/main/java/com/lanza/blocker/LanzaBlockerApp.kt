package com.lanza.blocker

import android.app.Application
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.lanza.blocker.storage.AppLockState

/**
 * Osserva il ciclo di vita dell'intero PROCESSO (non della singola Activity):
 * `onStop` qui scatta solo quando l'utente esce davvero dall'app (es. torna
 * alla home, apre un'altra app, blocca lo schermo) — non quando si passa
 * semplicemente da una schermata all'altra dentro Lanza Blocker.
 *
 * Questo è il motivo per cui, a differenza di un controllo nella singola
 * Activity, qui non servono servizi di accessibilità: l'intera app è
 * "nostra", quindi il sistema ci avvisa direttamente.
 */
class LanzaBlockerApp : Application(), DefaultLifecycleObserver {

    override fun onCreate() {
        super<Application>.onCreate()
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
    }

    override fun onStop(owner: LifecycleOwner) {
        // L'app è passata in background: alla prossima ripresa in primo
        // piano dovrà essere richiesta di nuovo l'autenticazione.
        AppLockState.isLocked = true
    }
}
