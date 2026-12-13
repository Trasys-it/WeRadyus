# Come proporre una modifica

1. Crea un fork e un ramo dedicato a partire da main.
2. Descrivi il problema, la piattaforma interessata e il comportamento atteso. Includi test riproducibili e segnala cosa resta da verificare. Per Android indica anche l'impatto su Android Auto.
3. Apri una pull request verso main. Escludi dati personali, credenziali, chiavi di firma e file generati. Proponi solo codice che puoi distribuire sotto GPL-3.0-only.

## Decisioni sul repository ufficiale

- Tutti possono proporre modifiche. Un commento, una revisione esterna o un test superato non autorizzano l'integrazione.
- Solo @trasys-adm può autorizzare il merge della revisione proposta. Nuovi commit richiedono una nuova approvazione.
- Ogni esecuzione di codice esterno su GitHub Actions richiede un'autorizzazione separata di @trasys-adm per quella revisione. Anche una ripetizione richiede autorizzazione. L'approvazione del merge non vale come autorizzazione di esecuzione.
- Nessun contributo esterno deve ricevere segreti, chiavi di firma o token di scrittura. Non usare pull_request_target per eseguire codice di un fork.
- Queste regole riguardano il repository ufficiale. Chi crea un fork può sviluppare e provare la propria copia secondo la licenza.
