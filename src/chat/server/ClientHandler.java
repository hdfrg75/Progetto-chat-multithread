package chat.server;

import chat.common.Protocollo;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Gestisce la sessione di UN client: legge le righe, interpreta i comandi
 * del protocollo e risponde. Alla fine chiude sempre stream e socket e
 * rimuove il client dall'elenco condiviso.
 *
 * FASE 2: ogni istanza gira in un thread diverso. Gli unici dati condivisi
 * con gli altri thread sono la lista in GestoreConnessioni (protetta da
 * synchronized) e il PrintWriter di questo client, su cui println() e'
 * gia' thread-safe: le righe inviate da thread diversi non si mescolano.
 */
public class ClientHandler implements Runnable {

    private final Socket socket;
    private final GestoreConnessioni gestore;
    // volatile: scritto dal thread di questo client, letto anche dai thread degli altri (broadcast)
    private volatile String nickname; // null finche' il client non ha fatto LOGIN
    private volatile PrintWriter out;  // usato anche dagli altri thread tramite inviaRiga()

    public ClientHandler(Socket socket, GestoreConnessioni gestore) {
        this.socket = socket;
        this.gestore = gestore;
    }

    public String getNickname() {
        return nickname;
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
        // (QUIT, fine del flusso o IOException)
        try (Socket s = socket;
             BufferedReader in = new BufferedReader(
                     new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter scrittore = new PrintWriter(
                     new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), true)) {

            this.out = scrittore;
            boolean quitRicevuto = false;
            String riga;
            while (!quitRicevuto && (riga = in.readLine()) != null) {
                quitRicevuto = !elaboraRiga(riga, scrittore);
            }

            if (quitRicevuto) {
                log("sessione chiusa con QUIT");
            } else {
                // readLine() == null: il client ha chiuso senza inviare QUIT
                log("client disconnesso senza QUIT");
            }

        } catch (IOException e) {
            // Es. "Connection reset": disconnessione anomala del client
            log("errore di rete: " + e.getMessage());
        } finally {
            // In ogni caso (QUIT, disconnessione brusca, errore) il client esce dall'elenco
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
        } else {
            nickname = nick;
            out.println(Protocollo.RISP_OK + " LOGIN " + nickname);
            log("login di " + nickname);
            gestore.aggiungi(this); // da ora riceve i broadcast; tutti ricevono INFO di ingresso
        }
    }

    private void gestisciMessaggio(String testo, PrintWriter out) {
        if (nickname == null) {
            out.println(Protocollo.RISP_ERR + " Devi prima fare LOGIN");
        } else if (testo.isEmpty()) {
            out.println(Protocollo.RISP_ERR + " Messaggio vuoto");
        } else {
            log("messaggio di " + nickname + ": " + testo);
            // FASE 2: broadcast a tutti i client connessi (mittente compreso)
            gestore.inviaBroadcast(nickname, testo);
        }
    }

    private void log(String testo) {
        System.out.println("  -- SERVER --  [" + (nickname != null ? nickname : "?") + "] " + testo);
    }
}
