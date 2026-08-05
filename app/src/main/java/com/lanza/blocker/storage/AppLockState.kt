package com.lanza.blocker.storage

/**
 * Stato di blocco dell'app, condiviso tra tutte le Activity.
 * Vive solo in memoria (si azzera se il processo viene terminato dal
 * sistema, il che va bene: al riavvio l'app parte comunque dalla
 * schermata di blocco).
 */
object AppLockState {
    @Volatile
    var isLocked: Boolean = false
}
