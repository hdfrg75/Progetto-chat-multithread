package chat.server;

import chat.common.Protocollo;

import java.util.ArrayList;
import java.util.List;

/**
 * Stato condiviso del server: elenco dei client che hanno fatto LOGIN.
 *
 * SINCRONIZZAZIONE: la lista viene toccata da tanti thread insieme (uno per
 * client). Ogni accesso (registrazione, rimozione, broadcast, messaggio privato,
 * elenco utenti) avviene dentro un blocco synchronized sullo STESSO oggetto, la
 * lista stessa: un thread non puo' modificare la lista mentre un altro la sta
 * scorrendo (niente ConcurrentModificationException) e due invii non si intrecciano.
 *
 * UNICITA' DEL NICKNAME: il controllo "nick gia' in uso" e l'inserimento nella
 * lista avvengono nello STESSO blocco synchronized (registra). Se fossero separati,
 * due client con lo stesso nick potrebbero passare entrambi il controllo (race condition).
 */
public class GestoreConnessioni {

    private final List<ClientHandler> clientConnessi = new ArrayList<>();

    /**
     * Registra il client con il nickname scelto, se libero (confronto senza distinguere
     * maiuscole/minuscole). In caso di successo invia l'OK al client e avvisa tutti dell'ingresso.
     * @return true se il login e' riuscito, false se il nickname e' gia' in uso
     */
    public boolean registra(ClientHandler handler, String nick) {
        synchronized (clientConnessi) {
            if (cerca(nick) != null) {
                return false;
            }
            handler.impostaNickname(nick);
            clientConnessi.add(handler);
            handler.inviaRiga(Protocollo.RISP_OK + " " + Protocollo.CMD_LOGIN + " " + nick);
            inviaATutti(Protocollo.RISP_INFO + " " + nick + " e' entrato in chat");
            return true;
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

    /**
     * Invia un messaggio privato al solo destinatario.
     * @return true se il destinatario e' connesso, false altrimenti
     */
    public boolean inviaPrivato(String mittente, String destinatario, String testo) {
        synchronized (clientConnessi) {
            ClientHandler dest = cerca(destinatario);
            if (dest == null) {
                return false;
            }
            dest.inviaRiga(Protocollo.RISP_PRIV + " " + mittente + " " + testo);
            return true;
        }
    }

    /** Nickname degli utenti connessi, separati da spazio (i nick non contengono spazi). */
    public String elencoNickname() {
        synchronized (clientConnessi) {
            StringBuilder sb = new StringBuilder();
            for (ClientHandler h : clientConnessi) {
                if (sb.length() > 0) {
                    sb.append(' ');
                }
                sb.append(h.getNickname());
            }
            return sb.toString();
        }
    }

    /** Da chiamare SOLO con il lock di clientConnessi gia' acquisito (synchronized e' rientrante). */
    private ClientHandler cerca(String nick) {
        for (ClientHandler h : clientConnessi) {
            if (h.getNickname().equalsIgnoreCase(nick)) {
                return h;
            }
        }
        return null;
    }

    /** Da chiamare SOLO con il lock di clientConnessi gia' acquisito. */
    private void inviaATutti(String riga) {
        for (ClientHandler h : clientConnessi) {
            h.inviaRiga(riga);
        }
    }
}
