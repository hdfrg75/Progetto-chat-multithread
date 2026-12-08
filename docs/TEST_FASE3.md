# Test della fase 3 (nickname univoci, messaggi privati, elenco utenti, errori e timeout)

Per ogni caso: azione, esito atteso, esito osservato. La colonna **Esito osservato** va compilata
rifacendo il caso a mano con più terminali (un terminale per il server, uno per ogni client).
Per il caso 14 avviare il server con un timeout breve: `java -cp out chat.server.ChatServer 5000 10`.

| # | Caso | Azione | Esito atteso | Esito osservato |
|---|------|--------|--------------|-----------------|
| 1 | Nickname libero | A: login `mario` | `OK LOGIN mario` | Come atteso: `OK LOGIN mario` |
| 2 | Nickname già in uso | B: login `mario` | `ERR Nickname gia' in uso: mario`, connessione ancora aperta | Come atteso: errore "Nickname già in uso", il client resta connesso |
| 3 | Nickname in uso con maiuscole diverse | B: login `MARIO` | `ERR Nickname gia' in uso: MARIO` | 	Come atteso |
| 4 | Nuovo tentativo con nick libero | B: `/nick bob` | `OK LOGIN bob`; A riceve `INFO bob e' entrato in chat` | Come atteso; A vede l'`INFO` di ingresso di bob |
| 5 | Elenco utenti | A: `/list` | elenco con `mario` e `bob` | Come atteso: `mario, bob` |
| 6 | Messaggio privato | A: `/priv bob ciao` | A: `OK PRIV bob`; solo B riceve il privato da mario | Come atteso: A riceve `OK PRIV bob`, B vede `[privato da mario]: ciao` |
| 7 | Privato con terzo client | C collegato e loggato durante il caso 6 | C non vede il messaggio privato | Come atteso: C non vede il messaggio |
| 8 | Destinatario inesistente | A: `/priv nessuno ciao` | `ERR Utente non trovato: nessuno` | Come atteso |
| 9 | Privato a se stessi | A: `/priv mario ciao` | `ERR Non puoi scrivere a te stesso` | Come atteso |
| 10 | Privato senza testo | A: `/priv bob` | `ERR Uso: PRIV <destinatario> <testo>` | Come atteso |
| 11 | `LIST` e `PRIV` prima del login | client D collegato senza login: `/list`, `/priv mario ciao` | `ERR Devi prima fare LOGIN` per entrambi | Come atteso: errore "Devi prima fare LOGIN" per entrambi i comandi |
| 12 | Riga troppo lunga | A: messaggio di oltre 500 caratteri | `ERR Riga troppo lunga (massimo 500 caratteri)`, sessione ancora attiva | Come atteso: la sessione resta attiva e posso scrivere ancora |
| 13 | Elenco dopo un'uscita | B: `/quit`, poi A: `/list` | A riceve `INFO bob ha lasciato la chat`; l'elenco non contiene più `bob` | Come atteso: A vede `INFO bob ha lasciato la chat` e `/list` mostra solo mario |
| 14 | Timeout di inattività | client collegato che non scrive per più del timeout | `ERR Timeout di inattivita'...`, client disconnesso, gli altri continuano | Come atteso: dopo circa 10 secondi arriva il messaggio di timeout e il client viene chiuso; gli altri client continuano |
| 15 | Server non raggiungibile | client avviato senza server | `Errore di connessione: Connection refused...`, nessuna eccezione non gestita | Come atteso: `Errore di connessione: Connection refused: getsockopt` |

## Limiti noti della fase 3

- La lunghezza massima della riga è controllata dopo la lettura: non protegge da una riga enorme senza fine.
- Nessun limite al numero di client contemporanei (`newCachedThreadPool`).
- Il broadcast e i privati scrivono tenendo il lock: un client con la rete molto lenta potrebbe rallentare gli altri.
