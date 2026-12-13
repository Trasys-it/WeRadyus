# WeRadyus · TRASYS

Radio, podcast e ascolto offline.

## Android e Android Auto · 0.191

Aprire `android/` come progetto Gradle con SDK 36. Le regole di sviluppo per telefono e auto sono in [AGENTS.md](android/AGENTS.md). I test si trovano in `android/tests/`.

Per firmare gli aggiornamenti utilizzare il keystore originale esterno al repository. Impostare la proprietà Gradle utente `weradyusKeystore` con il percorso assoluto e fornire le variabili d'ambiente `WERADYUS_STORE_PASSWORD` e `WERADYUS_KEY_PASSWORD`. Non caricare chiavi o credenziali su GitHub.

## Windows · 0.1 beta

Implementazione sperimentale C# e WPF. Consultare [Leggimi](windows/Leggimi.txt). Il setup compila localmente. Compilazione e riproduzione su Windows da verificare.
