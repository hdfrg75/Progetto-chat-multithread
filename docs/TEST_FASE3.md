# Test della fase 3 (nickname univoci, messaggi privati, elenco utenti, errori e timeout)

Per ogni caso: azione, esito atteso, esito osservato. La colonna **Esito osservato** va compilata
rifacendo il caso a mano con più terminali (un terminale per il server, uno per ogni client).
Per il caso 14 avviare il server con un timeout breve: `java -cp out chat.server.ChatServer 5000 10`.

| # | Caso | Azione | Esito atteso | Esito osservato |
|---|------|--------|--------------|-----------------|
| 1 | Nickname libero | A: login `mario` | `OK LOGIN mario` | |
| 2 | Nickname già in uso | B: login `mario` | `ERR Nickname gia' in uso: mario`, connessione ancora aperta | |
| 3 | Nickname in uso con maiuscole diverse | B: login `MARIO` | `ERR Nickname gia' in uso: MARIO` | |
| 4 | Nuovo tentativo con nick libero | B: `/nick bob_22` | `OK LOGIN bob_22`; A riceve `INFO bob_22 e' entrato in chat` | |
| 5 | Elenco utenti | A: `/list` | elenco con `mario` e `bob_22` | |
| 6 | Messaggio privato | A: `/priv bob_22 ciao` | A: `OK PRIV bob_22`; solo B riceve il privato da mario | |
| 7 | Privato con terzo client | C collegato e loggato durante il caso 6 | C non vede il messaggio privato | |
| 8 | Destinatario inesistente | A: `/priv nessuno ciao` | `ERR Utente non trovato: nessuno` | |
| 9 | Privato a se stessi | A: `/priv mario ciao` | `ERR Non puoi scrivere a te stesso` | |
| 10 | Privato senza testo | A: `/priv bob_22` | `ERR Uso: PRIV <destinatario> <testo>` | |
| 11 | `LIST` e `PRIV` prima del login | client D collegato senza login: `/list`, `/priv mario ciao` | `ERR Devi prima fare LOGIN` per entrambi | |
| 12 | Riga troppo lunga | A: messaggio di oltre 500 caratteri | `ERR Riga troppo lunga (massimo 500 caratteri)`, sessione ancora attiva | |
| 13 | Elenco dopo un'uscita | B: `/quit`, poi A: `/list` | A riceve `INFO bob_22 ha lasciato la chat`; l'elenco non contiene più `bob_22` | |
| 14 | Timeout di inattività | client collegato che non scrive per più del timeout | `ERR Timeout di inattivita'...`, client disconnesso, gli altri continuano | |
| 15 | Server non raggiungibile | client avviato senza server | `Errore di connessione: Connection refused...`, nessuna eccezione non gestita | |

## Limiti noti della fase 3

- La lunghezza massima della riga è controllata dopo la lettura: non protegge da una riga enorme senza fine.
- Nessun limite al numero di client contemporanei (`newCachedThreadPool`).
- Il broadcast e i privati scrivono tenendo il lock: un client con la rete molto lenta potrebbe rallentare gli altri.
