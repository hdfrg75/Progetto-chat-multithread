# Chat Multithread Client-Server in Java

Progetto del Laboratorio di Programmazione Java: applicazione di messaggistica
istantanea basata su socket TCP e architettura client-server.

**Autore:** _Diego Scatizzi_ — **Classe: 5BIA** _..._ — **Consegna:** _10/12/2026_

## Stato del progetto

| Fase | Periodo | Contenuto | Stato |
|------|---------|-----------|-------|
| 1 | Sett. 1, giorni 1-3 | Protocollo, struttura del progetto, un client alla volta, disconnessione base | Completata |
| 2 | Sett. 1, giorni 4-7 | Più client concorrenti, broadcast sincronizzato | Da fare |
| 3 | Sett. 2, giorni 8-10 | Nickname univoci, messaggi privati, elenco utenti, gestione errori/timeout | Da fare |
| 4 | Sett. 2, giorni 11-14 | Test multi-client, pulizia del codice, documentazione finale | Da fare |

## Struttura

```
src/chat/
├── common/Protocollo.java      costanti e utilità del protocollo testuale
├── server/ChatServer.java      ascolto sulla porta e accettazione connessioni
├── server/ClientHandler.java   sessione di un singolo client
└── client/ChatClient.java      client da terminale (thread di invio + thread di ricezione)
docs/
├── PROTOCOLLO.md               specifica dei comandi e delle risposte
└── TEST_FASE1.md               casi di test della fase 1
```

## Compilazione

Dalla cartella principale del progetto:

```bash
# Linux / macOS
mkdir -p out
javac -d out $(find src -name "*.java")
```

```bat
:: Windows (cmd)
mkdir out
javac -d out src\chat\common\*.java src\chat\server\*.java src\chat\client\*.java
```

Richiede JDK 11 o superiore.

## Esecuzione

Terminale 1 — server (porta di default 5000):

```bash
java -cp out chat.server.ChatServer [porta]
```

Terminale 2 — client (default 127.0.0.1:5000):

```bash
java -cp out chat.client.ChatClient [host] [porta]
```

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
  -- CLIENT --  Scegli il tuo nickname: Mario_01
  [OK] LOGIN Mario_01
ciao a tutti
[Mario_01]: ciao a tutti
/quit
  [OK] BYE
```

## Note sulla fase 1

- Il server serve **un client alla volta** (come negli esercizi sui socket); la logica di sessione
  è già isolata in `ClientHandler` per passare ai thread nella fase 2.
- Il messaggio inviato torna al solo mittente (eco): diventerà un broadcast nella fase 2.
- Se un client cade senza `/quit`, il server lo rileva, chiude le risorse e accetta il successivo.

Dettagli in [`docs/PROTOCOLLO.md`](docs/PROTOCOLLO.md) e [`docs/TEST_FASE1.md`](docs/TEST_FASE1.md).
