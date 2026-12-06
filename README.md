# Chat Multithread Client-Server in Java

Progetto del Laboratorio di Programmazione Java: applicazione di messaggistica
istantanea basata su socket TCP e architettura client-server.

**Autore:** _Diego Scatizzi_ — **Classe: 5BIA** _..._ — **Consegna:** _10/12/2026_

## Stato del progetto

| Fase | Periodo | Contenuto | Stato |
|------|---------|-----------|-------|
| 1 | Sett. 1, giorni 1-3 | Protocollo, struttura del progetto, un client alla volta, disconnessione base | ☑ |
| 2 | Sett. 1, giorni 4-7 | Più client concorrenti, broadcast sincronizzato | ☑ |
| 3 | Sett. 2, giorni 8-10 | Nickname univoci, messaggi privati, elenco utenti, gestione errori/timeout | ☐ |
| 4 | Sett. 2, giorni 11-14 | Test multi-client, pulizia del codice, documentazione finale | ☐ |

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
└── TEST_FASE2.md               casi di test della fase 2 (multi-client)
```

## Esecuzione

Terminale 1 — server (porta di default 5000)
Terminale 2 — client (default 127.0.0.1:5000)

### Comandi del client

| Digiti | Effetto |
|--------|---------|
| testo libero | invia un messaggio pubblico |
| `/nick <nome>` | effettua il login con quel nickname (3-16 caratteri: lettere, cifre, `_`) |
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

## Esecuzione

```
mkdir out
javac -d out $(find src -name '*.java')
java -cp out chat.server.ChatServer [porta]            # terminale 1
java -cp out chat.client.ChatClient [host] [porta]     # terminali 2, 3, ... (uno per utente)
```

Per vedere correttamente accenti ed emoji nel log del server: `java -Dstdout.encoding=UTF-8 -cp out chat.server.ChatServer`.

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
- Limiti noti (fase 3): i nickname non sono ancora univoci; nessun timeout di inattività.

Dettagli in [`docs/PROTOCOLLO.md`](docs/PROTOCOLLO.md) e [`docs/TEST_FASE1.md`](docs/TEST_FASE1.md) e [`docs/TEST_FASE2.md`](docs/TEST_FASE2.md).
