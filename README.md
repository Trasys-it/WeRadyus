# WeRadyus

WeRadyus è un lettore multimediale open source di TRASYS per ascoltare radio in diretta, seguire podcast e guardare canali TV via Internet. Sul telefono puoi scaricare una puntata prima di partire, ritrovarla in Android Auto e continuare l’ascolto anche senza rete.

## Cosa puoi fare

| Funzione | Android 0.191 | Android Auto | Windows 0.1.2 beta |
| --- | --- | --- | --- |
| Radio | Ricerca, ascolto e riordino dei preferiti | Ascolto e preferiti del telefono | Ricerca, ascolto e preferiti locali |
| Podcast | Catalogo, feed RSS, cronologia e ripresa | Ricerca, canali preferiti, recenti e scaricati | Catalogo per mercato, episodi e preferiti |
| Ascolto offline | Download nel formato originale | Puntate già scaricate sul telefono | Episodi MP3 fino a 512 MB |
| TV | Ricerca per Paese e categoria, preferiti e schermo intero | Solo audio radio e podcast | Funzione assente |

Android Auto usa i dati del telefono collegato. Nella sezione Scaricati, se manca un file, il lettore evita di passare automaticamente allo streaming. Le funzioni di ricerca disponibili dipendono anche dall’autoradio. Windows mantiene una raccolta indipendente.

## Da dove arrivano i contenuti

WeRadyus consulta [Radio Browser](https://www.radio-browser.info/), il catalogo Apple Podcasts, i feed degli editori e i dati di [IPTV-org](https://github.com/iptv-org). Ricerche e riproduzione online contattano servizi esterni. Disponibilità, formati e limiti geografici dipendono dai fornitori. La licenza del codice non concede diritti sulle trasmissioni, le copertine o gli episodi.

## Per sviluppatori

- [Android e Android Auto](android/) · Android 6 o successivo, SDK di compilazione 36. Apri la cartella Android come progetto Gradle. Leggi le [note della versione](android/RELEASE-0.191.txt) e i [test](android/tests/). Il comportamento dei comandi in auto richiede verifica su unità reale.
- [Windows](windows/) · C# e WPF per Windows 10 e 11. [Scarica la beta](https://github.com/Trasys-it/WeRadyus/releases) o consulta la [guida](windows/Leggimi.txt). Il pulsante Apri log mostra il registro locale del player.

Per compilare Android usa un keystore di sviluppo personale con alias `weradyus`. Imposta la proprietà Gradle utente `weradyusKeystore` con il percorso assoluto e le variabili `WERADYUS_STORE_PASSWORD` e `WERADYUS_KEY_PASSWORD`. Da `android/` esegui `gradle :app:assembleDebug`. Una firma personale non consente di aggiornare l'app ufficiale. Tieni chiavi e password fuori dal repository.

## Contribuire

Chiunque può aprire una [pull request](https://github.com/Trasys-it/WeRadyus/pulls) da un fork. Solo [@trasys-adm](https://github.com/trasys-adm) autorizza l'integrazione dei contributi e l'esecuzione di codice esterno nel progetto ufficiale. Leggi le [regole per i contributi](CONTRIBUTING.md).

## Licenza

Il codice originale di WeRadyus è distribuito con [GNU GPL versione 3](LICENSE), esclusivamente nella versione 3 (`GPL-3.0-only`), senza garanzia. Le dipendenze conservano le proprie licenze.
