# Specifica del protocollo

Comunicazione su socket TCP, testo **UTF-8**, **un messaggio per riga** (terminatore `\n`).
Formato di ogni riga: `<COMANDO> <argomento>`. Il comando termina al primo spazio ed è
case-insensitive (`msg` = `MSG`); l'argomento viene passato così com'è.

## Richieste Client → Server

| Comando | Sintassi | Descrizione | Possibili errori |
|---------|----------|-------------|------------------|
| `LOGIN` | `LOGIN <nickname>` | Registra il nickname della sessione. Nickname: 3-16 caratteri tra lettere, cifre e `_`, univoco (maiuscole e minuscole non contano). | nickname non valido; nickname già in uso; login già effettuato |
| `MSG` | `MSG <testo>` | Invia un messaggio pubblico, inoltrato a tutti i client loggati (mittente compreso). | login non fatto; testo vuoto |
| `PRIV` | `PRIV <destinatario> <testo>` | Invia un messaggio privato solo al destinatario. | login non fatto; sintassi errata; utente non trovato; destinatario = se stessi |
| `LIST` | `LIST` | Chiede l'elenco degli utenti connessi. | login non fatto |
| `QUIT` | `QUIT` | Chiude la sessione in modo pulito. | — |

## Risposte Server → Client

| Prefisso | Sintassi | Significato |
|----------|----------|-------------|
| `OK` | `OK <testo>` | Comando eseguito (`OK LOGIN <nick>`, `OK BYE`) |
| `ERR` | `ERR <motivo>` | Comando rifiutato. La connessione resta aperta |
| `MSG` | `MSG <mittente> <testo>` | Messaggio di chat |
| `PRIV` | `PRIV <mittente> <testo>` | Messaggio privato ricevuto (arriva solo al destinatario) |
| `USERS` | `USERS <nick> <nick> ...` | Elenco degli utenti connessi (risposta a `LIST`) |
| `INFO` | `INFO <testo>` | Notifica del server a tutti i client loggati: `INFO <nick> e' entrato in chat`, `INFO <nick> ha lasciato la chat` |

## Regole generali

- Prima del `LOGIN` sono accettati solo `LOGIN` e `QUIT`; `MSG`, `PRIV` e `LIST` ricevono `ERR Devi prima fare LOGIN`.
- Una riga vuota o un comando sconosciuto producono un `ERR`, senza chiudere la connessione.
- Dopo `QUIT` il server risponde `OK BYE` e chiude il socket.
- Se il client chiude la connessione senza `QUIT`, il server lo tratta come disconnessione e libera le risorse.
- Una riga di oltre 500 caratteri riceve `ERR Riga troppo lunga (massimo 500 caratteri)` e la connessione resta aperta.
- Se il client non invia nulla per il tempo di timeout (default 300 s) il server invia `ERR Timeout di inattivita': sessione chiusa` e chiude il socket.

## Notifiche di ingresso/uscita (fase 2)

Dopo un `LOGIN` riuscito il server invia `INFO <nick> e' entrato in chat` a tutti i client loggati
(compreso quello appena entrato). Quando un client loggato esce (con `QUIT` o per caduta della
connessione) gli altri ricevono `INFO <nick> ha lasciato la chat`.

## Esempio

```
C: LOGIN hdfrg75
S: OK LOGIN hdfrg75
C: MSG ciao a tutti
S: MSG hdfrg75 ciao a tutti        (inviato a tutti i client loggati)
C: LIST
S: USERS hdfrg75 mario
C: PRIV mario ciao, solo per te
S: OK PRIV mario                   (mario riceve: PRIV hdfrg75 ciao, solo per te)
C: PRIV nessuno ciao
S: ERR Utente non trovato: nessuno
C: FOO
S: ERR Comando sconosciuto: FOO
C: QUIT
S: OK BYE
```
