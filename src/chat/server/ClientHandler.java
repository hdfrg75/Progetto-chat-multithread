package chat.server;

import chat.common.Protocollo;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;

/**
 * Gestisce la sessione di UN client: legge le righe, interpreta i comandi
 * del protocollo e risponde. Alla fine chiude sempre stream e socket e
 * rimuove il client dall'elenco condiviso.
 *
 * Ogni istanza gira in un thread diverso. Gli unici dati condivisi
 * con gli altri thread sono la lista in GestoreConnessioni (protetta da
 * synchronized) e il PrintWriter di questo client, su cui println() e'
 * gia' thread-safe: le righe inviate da thread diversi non si mescolano.
 *
 * TIMEOUT: sul socket e' impostato setSoTimeout: se il client non invia nulla
 * per il tempo stabilito, readLine() lancia SocketTimeoutException e la sessione
 * viene chiusa (cosi' un client "muto" non occupa un thread per sempre).
 */
public class ClientHandler implements Runnable {

    private final Socket socket;
    private final GestoreConnessioni gestore;
    private final int timeoutMs;
    // volatile: scritto dal thread di questo client, letto anche dai thread degli altri (broadcast)
    private volatile String nickname; // null finche' il client non ha fatto LOGIN
    private volatile PrintWriter out;  // usato anche dagli altri thread tramite inviaRiga()

    public ClientHandler(Socket socket, GestoreConnessioni gestore, int timeoutMs) {
        this.socket = socket;
        this.gestore = gestore;
        this.timeoutMs = timeoutMs;
    }

    public String getNickname() {
        return nickname;
    }

    /** Chiamato da GestoreConnessioni (dentro il suo lock) quando il login va a buon fine. */
    void impostaNickname(String nick) {
        this.nickname = nick;
    }

    /** Invia una riga a questo client. Chiamabile da qualsiasi thread (println e' sincronizzato). */
    public void inviaRiga(String riga) {
        PrintWriter w = out;
        if (w != null) {
            w.println(riga);
        }
    }

    @Override
    public void run() {
        // try-with-resources: stream e socket vengono chiusi in ogni caso
        // (QUIT, fine del flusso, timeout o IOException)
        try (Socket s = socket;
             BufferedReader in = new BufferedReader(
                     new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter scrittore = new PrintWriter(
                     new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), true)) {

            this.out = scrittore;
            s.setSoTimeout(timeoutMs);

            String esito = "client disconnesso senza QUIT"; // se readLine() == null
            try {
                String riga;
                boolean quitRicevuto = false;
                while (!quitRicevuto && (riga = in.readLine()) != null) {
                    quitRicevuto = !elaboraRiga(riga, scrittore);
                }
                if (quitRicevuto) {
                    esito = "sessione chiusa con QUIT";
                }
            } catch (SocketTimeoutException e) {
                // Il socket e' ancora aperto: avvisiamo il client prima di chiuderlo
                scrittore.println(Protocollo.RISP_ERR + " Timeout di inattivita': sessione chiusa");
                esito = "timeout di inattivita' (" + (timeoutMs / 1000) + " s)";
            }
            log(esito);

        } catch (IOException e) {
            // Es. "Connection reset": disconnessione anomala del client
            log("errore di rete: " + e.getMessage());
        } finally {
            // In ogni caso (QUIT, timeout, disconnessione brusca, errore) il client esce dall'elenco
            // condiviso, cosi' gli altri non provano a scrivergli piu' e vengono avvisati.
            if (nickname != null) {
                gestore.rimuovi(this);
            }
        }
    }

    /**
     * Interpreta una riga ricevuta.
     * @return true se la sessione continua, false se il client ha chiesto QUIT
     */
    private boolean elaboraRiga(String riga, PrintWriter out) {
        if (riga.length() > Protocollo.MAX_LUNGHEZZA_RIGA) {
            out.println(Protocollo.RISP_ERR + " Riga troppo lunga (massimo "
                    + Protocollo.MAX_LUNGHEZZA_RIGA + " caratteri)");
            return true;
        }
        if (riga.trim().isEmpty()) {
            out.println(Protocollo.RISP_ERR + " Riga vuota");
            return true;
        }

        String[] parti = Protocollo.dividi(riga);
        String comando = parti[0];
        String argomento = parti[1];

        switch (comando) {
            case Protocollo.CMD_LOGIN:
                gestisciLogin(argomento, out);
                return true;
            case Protocollo.CMD_MSG:
                gestisciMessaggio(argomento, out);
                return true;
            case Protocollo.CMD_PRIV:
                gestisciPrivato(argomento, out);
                return true;
            case Protocollo.CMD_LIST:
                gestisciElenco(out);
                return true;
            case Protocollo.CMD_QUIT:
                out.println(Protocollo.RISP_OK + " BYE");
                return false;
            default:
                out.println(Protocollo.RISP_ERR + " Comando sconosciuto: " + comando);
                return true;
        }
    }

    private void gestisciLogin(String nick, PrintWriter out) {
        if (nickname != null) {
            out.println(Protocollo.RISP_ERR + " Hai gia' effettuato il login come " + nickname);
        } else if (!Protocollo.nicknameValido(nick)) {
            out.println(Protocollo.RISP_ERR
                    + " Nickname non valido (3-16 caratteri: lettere, cifre, underscore)");
        } else if (gestore.registra(this, nick)) {
            // registra() ha gia' inviato OK LOGIN e l'INFO di ingresso a tutti
            log("login di " + nickname);
        } else {
            out.println(Protocollo.RISP_ERR + " Nickname gia' in uso: " + nick);
        }
    }

    private void gestisciMessaggio(String testo, PrintWriter out) {
        if (nickname == null) {
            out.println(Protocollo.RISP_ERR + " Devi prima fare LOGIN");
        } else if (testo.isEmpty()) {
            out.println(Protocollo.RISP_ERR + " Messaggio vuoto");
        } else {
            log("messaggio di " + nickname + ": " + testo);
            gestore.inviaBroadcast(nickname, testo); // a tutti, mittente compreso
        }
    }

    private void gestisciPrivato(String argomento, PrintWriter out) {
        if (nickname == null) {
            out.println(Protocollo.RISP_ERR + " Devi prima fare LOGIN");
            return;
        }
        String[] parti = argomento.split(" ", 2); // {destinatario, testo}
        String destinatario = parti[0];
        String testo = parti.length > 1 ? parti[1].trim() : "";

        if (destinatario.isEmpty() || testo.isEmpty()) {
            out.println(Protocollo.RISP_ERR + " Uso: PRIV <destinatario> <testo>");
        } else if (destinatario.equalsIgnoreCase(nickname)) {
            out.println(Protocollo.RISP_ERR + " Non puoi scrivere a te stesso");
        } else if (gestore.inviaPrivato(nickname, destinatario, testo)) {
            out.println(Protocollo.RISP_OK + " PRIV " + destinatario);
            log("privato per " + destinatario);
        } else {
            out.println(Protocollo.RISP_ERR + " Utente non trovato: " + destinatario);
        }
    }

    private void gestisciElenco(PrintWriter out) {
        if (nickname == null) {
            out.println(Protocollo.RISP_ERR + " Devi prima fare LOGIN");
        } else {
            out.println(Protocollo.RISP_USERS + " " + gestore.elencoNickname());
        }
    }

    private void log(String testo) {  //  stampa sulla console un messaggio di log legato a una specifica connessione
        System.out.println("  -- SERVER --  [" + (nickname != null ? nickname : "?") + "] " + testo);
    }
}
