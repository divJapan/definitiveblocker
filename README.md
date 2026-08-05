# Lanza Blocker

App Android per proteggere le tue foto:
- Sblocco all'apertura tramite impronta digitale o PIN.
- Crea cartelle personalizzate con nome e copertina (scelta tra le foto al loro interno).
- Importa foto dalla galleria: dopo l'import, l'app chiede se eliminarle anche dalla galleria del telefono.
- Screenshot sempre consentiti dentro l'app.

## Come ottenere l'APK

Questo repository contiene il codice sorgente. L'APK viene **compilato automaticamente da GitHub Actions** ad ogni push sul branch `main`:

1. Vai nella scheda **Actions** del repository su GitHub.
2. Apri l'ultima esecuzione del workflow "Build APK".
3. Scarica l'APK dalla sezione **Artifacts**, oppure dalla scheda **Releases** del repository (viene creata automaticamente una nuova release ad ogni build).
4. Trasferisci l'APK sul telefono e installalo (potrebbe servire abilitare "Installa da origini sconosciute" nelle impostazioni Android).

## Come caricare il progetto su GitHub

```bash
cd LanzaBlocker
git init
git add .
git commit -m "Prima versione di Lanza Blocker"
git branch -M main
git remote add origin https://github.com/TUO-USERNAME/TUO-REPOSITORY.git
git push -u origin main
```

Dopo il push, la build parte da sola: aspetta qualche minuto e l'APK sarà disponibile in Releases.

## Sviluppo locale (facoltativo)

Se vuoi aprire il progetto in Android Studio, aprilo direttamente dalla cartella `LanzaBlocker`: Android Studio genererà da solo il file `gradlew`/wrapper mancante al primo avvio.
