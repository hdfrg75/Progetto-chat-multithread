# Test della fase 1 (un client alla volta)

Per ogni caso: azione, esito atteso, esito osservato. Test eseguiti avviando il server su una
porta libera e usando sia il client Java sia una connessione TCP "grezza" per inviare input non validi.

| # | Caso | Azione | Esito atteso | Esito osservato |
|---|------|--------|--------------|-----------------|
| 1 | Sessione normale | Login `hdfrg75`, un messaggio, `/quit` | `OK LOGIN`, eco del messaggio, `OK BYE` | Come atteso; il server logga `sessione chiusa con QUIT` |
| 2 | Messaggio prima del login | `MSG ciao` senza `LOGIN` | `ERR Devi prima fare LOGIN` | Come atteso |
| 3 | Nickname troppo corto | `LOGIN ab` | `ERR Nickname non valido ...` | Come atteso |
| 4 | Nickname con spazi | `LOGIN nome con spazi` | `ERR Nickname non valido ...` | Come atteso |
| 5 | Comando sconosciuto | `FOO bar` | `ERR Comando sconosciuto: FOO` | Come atteso, sessione ancora attiva |
| 6 | Riga vuota | invio di una riga vuota | `ERR Riga vuota` | Come atteso |
| 7 | Doppio login | `LOGIN hdfrg_7`, poi `LOGIN Altro` | secondo comando: `ERR Hai gia' effettuato il login` | Come atteso |
| 8 | Messaggio vuoto | `MSG` con solo spazi | `ERR Messaggio vuoto` | Come atteso |
| 9 | Comando in minuscolo | `login hdfrg_7` | accettato (case-insensitive) | Come atteso |
| 10 | Disconnessione brusca | client chiuso senza `QUIT` dopo il login | server logga `client disconnesso senza QUIT` e resta attivo | Come atteso |
| 11 | Nuovo client dopo la caduta | nuova connessione dopo il caso 10 | server accetta e serve il nuovo client | Come atteso |
| 12 | Connessione senza dati | apertura e chiusura immediata del socket | nessun crash, server pronto per il successivo | Come atteso |
| 13 | Caratteri UTF-8 | messaggio con accenti, `—` ed emoji | messaggio restituito identico | Come atteso (verificato sul flusso di rete) |
| 14 | Server che cade | server terminato mentre il client è connesso | il client segnala la chiusura ed esce | Come atteso: `Connessione chiusa dal server` |
| 15 | Server non raggiungibile | client avviato senza server | messaggio d'errore, nessuna eccezione non gestita | `Errore di connessione: Connection refused` |

## Limiti noti della fase 1

- Un solo client alla volta: un secondo client resta in attesa finché il primo non esce (risolto in fase 2).
- Nessun timeout di inattività sulla lettura (previsto in fase 3).
- Lunghezza massima delle righe non limitata (da valutare in fase 3).
