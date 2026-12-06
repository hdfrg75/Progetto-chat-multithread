package chat.server;

import chat.common.Protocollo;

import java.util.ArrayList;
import java.util.List;

/**
 * Stato condiviso del server: elenco dei client che hanno fatto LOGIN.
 *
 * SINCRONIZZAZIONE: la lista viene toccata da tanti thread insieme (uno per
 * client). Ogni accesso (aggiunta, rimozione, broadcast) avviene dentro un
 * blocco synchronized sullo STESSO oggetto, la lista stessa: in questo modo
 * un thread non puo' modificare la lista mentre un altro la sta scorrendo
 * (niente ConcurrentModificationException) e due broadcast non si intrecciano.
 */
public class GestoreConnessioni {

    private final List<ClientHandler> clientConnessi = new ArrayList<>();

    /** Registra un client dopo il LOGIN e avvisa tutti dell'ingresso. */
    public void aggiungi(ClientHandler handler) {
        synchronized (clientConnessi) {
            clientConnessi.add(handler);
            inviaATutti(Protocollo.RISP_INFO + " " + handler.getNickname() + " e' entrato in chat");
        }
    }

    /** Rimuove un client e avvisa gli altri dell'uscita. Idempotente. */
    public void rimuovi(ClientHandler handler) {
        synchronized (clientConnessi) {
            if (clientConnessi.remove(handler)) {
                inviaATutti(Protocollo.RISP_INFO + " " + handler.getNickname() + " ha lasciato la chat");
            }
        }
    }

    /** Invia un messaggio pubblico a tutti i client connessi (mittente compreso). */
    public void inviaBroadcast(String mittente, String testo) {
        synchronized (clientConnessi) {
            inviaATutti(Protocollo.RISP_MSG + " " + mittente + " " + testo);
        }
    }

    /** Da chiamare SOLO con il lock di clientConnessi gia' acquisito (synchronized e' rientrante). */
    private void inviaATutti(String riga) {
        for (ClientHandler h : clientConnessi) {
            h.inviaRiga(riga);
        }
    }

    public int numeroClient() {
        synchronized (clientConnessi) {
            return clientConnessi.size();
        }
    }
}
