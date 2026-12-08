# Chat Multithread Client-Server in Java

Progetto del Laboratorio di Programmazione Java: applicazione di messaggistica
istantanea basata su socket TCP e architettura client-server.

**Autore:** _Diego Scatizzi_ — **Classe: 5BIA** _..._ — **Consegna:** _10/12/2026_

## Stato del progetto

| Fase | Periodo | Contenuto | Stato |
|------|---------|-----------|-------|
| 1 | Sett. 1, giorni 1-3 | Protocollo, struttura del progetto, un client alla volta, disconnessione base | ☑ |
| 2 | Sett. 1, giorni 4-7 | Più client concorrenti, broadcast sincronizzato | ☑ |
| 3 | Sett. 2, giorni 8-10 | Nickname univoci, messaggi privati, elenco utenti, gestione errori/timeout | ☑ |
| 4 | Sett. 2, giorni 11-14 | Test multi-client, pulizia del codice, documentazione finale | ☑ |

## Struttura

```
src/chat/
├── common/Protocollo.java      costanti e utilità del protocollo testuale
├── server/ChatServer.java      ascolto sulla porta, pool di thread (ExecutorService)
├── server/ClientHandler.java   sessione di un singolo client (un thread per client)
├── server/GestoreConnessioni.java  elenco client connessi, broadcast e notifiche (synchronized)
└── client/ChatClient.java      client da terminale (thread di invio + thread di ricezione)
docs/
├── PROTOCOLLO.md               specifica dei comandi e delle risposte
├── TEST_FASE1.md               casi di test della fase 1
├── TEST_FASE2.md               casi di test della fase 2 (multi-client)
└── TEST_FASE3.md               casi di test della fase 3 (nickname, privati, elenco, timeout)
```

## Esecuzione

Terminale 1 — server (porta di default 5000; secondo parametro facoltativo: timeout di inattività in secondi, default 300)
Terminale 2 — client (default 127.0.0.1:5000)

### Comandi del client

| Digiti | Effetto |
|--------|---------|
| testo libero | invia un messaggio pubblico |
| `/nick <nome>` | effettua il login con quel nickname (3-16 caratteri: lettere, cifre, `_`; deve essere libero) |
| `/priv <nome> <testo>` | invia un messaggio privato a un solo utente |
| `/list` | mostra gli utenti connessi |
| `/quit` | chiude la sessione |

### Esempio di sessione

```
 ===  CONSOLE CLIENT CHAT  ===

  -- CLIENT --  Connesso a 127.0.0.1:5000
  -- CLIENT --  Scegli il tuo nickname: hdfrg75
  [OK] LOGIN hdfrg75
ciao a tutti
[hdfrg75]: ciao a tutti
/quit
  [OK] BYE
```

### Esempio di sessione (due client)

```
Client A:  Scegli il tuo nickname: mario          Client B:  Scegli il tuo nickname: bob
  [OK] LOGIN mario                                  [OK] LOGIN bob
  -- INFO --  mario e' entrato in chat              -- INFO --  bob e' entrato in chat
  -- INFO --  bob e' entrato in chat
ciao a tutti
[mario]: ciao a tutti                             [mario]: ciao a tutti
```

## Note sulla fase 2

- Il server accetta ogni connessione in `ChatServer` e la affida a un thread del pool
  (`Executors.newCachedThreadPool()`): `accept()` non resta mai bloccato dietro una sessione.
- L'elenco dei client loggati è in `GestoreConnessioni`; ogni accesso (aggiunta, rimozione, broadcast)
  è in un blocco `synchronized` sulla stessa lista, quindi niente `ConcurrentModificationException`
  né broadcast intrecciati.
- `MSG` ora è un **broadcast** a tutti i client loggati (mittente compreso); ingresso e uscita
  generano una notifica `INFO` per tutti.
- Se un client cade senza `/quit`, `ClientHandler` lo toglie dall'elenco (blocco `finally`) e gli altri
  continuano a chattare.

## Note sulla fase 3

- **Nickname univoci:** il controllo "nick già in uso" (senza distinguere maiuscole/minuscole) e l'inserimento
  nell'elenco avvengono nello stesso blocco `synchronized` (`GestoreConnessioni.registra`), così due login
  simultanei con lo stesso nome non possono riuscire entrambi.
- **Messaggi privati** (`PRIV`): inviati solo al destinatario; il mittente riceve `OK PRIV <destinatario>`.
  Errori gestiti: utente inesistente, messaggio a se stessi, testo mancante, login non fatto.
- **Elenco utenti** (`LIST` → `USERS nick1 nick2 ...`).
- **Timeout:** `setSoTimeout` sul socket del server: un client che non invia nulla per il tempo stabilito riceve
  `ERR Timeout...` e viene disconnesso (il thread si libera). Il client usa un timeout di 5 s per collegarsi.
- **Input non validi:** righe oltre 500 caratteri rifiutate con `ERR` (la connessione resta aperta).
- Limiti noti: la lunghezza massima è controllata dopo la lettura della riga, quindi non protegge da una riga
  enorme senza fine; non c'è un limite al numero di client contemporanei.

Documentazione completa (realizzazione, funzionamento, test, criticità): `docs/DOCUMENTAZIONE.pdf`.

Dettagli in [`docs/PROTOCOLLO.md`](docs/PROTOCOLLO.md) e [`docs/TEST_FASE1.md`](docs/TEST_FASE1.md), [`docs/TEST_FASE2.md`](docs/TEST_FASE2.md) e [`docs/TEST_FASE3.md`](docs/TEST_FASE3.md).
