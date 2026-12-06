# Test della fase 2 (più client concorrenti e broadcast)

Test eseguiti avviando il server su una porta libera e collegando più client TCP in parallelo
(connessioni "grezze" con script, per controllare riga per riga ciò che il server invia).

| # | Caso | Azione | Esito atteso | Esito osservato |
|---|------|--------|--------------|-----------------|
| 1 | Secondo client mentre il primo è connesso | A fa login e resta inattivo; B si collega | B accettato subito, senza aspettare A | Come atteso: `OK LOGIN bobby` immediato |
| 2 | Notifica di ingresso | B fa login | A e B ricevono `INFO bobby e' entrato in chat` | Come atteso |
| 3 | Broadcast | A invia `MSG ciao a tutti` | A e B ricevono `MSG alice ciao a tutti` | Come atteso |
| 4 | Broadcast in senso inverso | B invia `MSG ciao alice` | A e B ricevono il messaggio | Come atteso |
| 5 | Tre client | C fa login | C, A e B ricevono l'`INFO` di ingresso | Come atteso |
| 6 | Caduta di un client senza `QUIT` | C chiude il socket | A e B ricevono `INFO carol_3 ha lasciato la chat`; il server logga `client disconnesso senza QUIT` | Come atteso |
| 7 | Chat dopo la caduta | A invia un messaggio | A e B lo ricevono, il server non va in crash | Come atteso |
| 8 | `QUIT` pulito | B invia `QUIT` | B riceve `OK BYE`, A riceve l'`INFO` di uscita | Come atteso |
| 9 | Messaggio prima del login | client D invia `MSG ciao` | `ERR Devi prima fare LOGIN`, nessun broadcast | Come atteso; D che si disconnette non genera `INFO` |
| 10 | UTF-8 | A invia `MSG perché — è così 😀` | messaggio ricevuto identico | Come atteso (sul flusso di rete) |
| 11 | Stress concorrente | 20 client loggati, ognuno invia 50 messaggi in parallelo | ogni client riceve 1000 messaggi, integri, senza duplicati né righe mescolate | Come atteso: 20 client su 20 hanno ricevuto 1000 messaggi integri e distinti, nessuna eccezione nel log |
| 12 | Chiusura simultanea | i 20 client chiudono il socket senza `QUIT` | il server logga 20 disconnessioni e resta attivo | Come atteso; un nuovo client si collega e fa login subito dopo |

Nota: nel log del server (non sulla rete) gli accenti possono comparire come `?` se la console non è
UTF-8; si risolve avviando il server con `-Dstdout.encoding=UTF-8`.

## Limiti noti della fase 2

- I nickname non sono ancora univoci (previsto in fase 3).
- Nessun timeout di inattività sulla lettura (fase 3).
- Il broadcast scrive ai client uno dopo l'altro tenendo il lock: un client con la rete molto lenta
  potrebbe rallentare gli altri. Accettabile per questo progetto; una coda di invio per client sarebbe
  lo sviluppo futuro.
- Il pool `newCachedThreadPool` non pone un limite al numero di client contemporanei.
