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
 * del protocollo e risponde. Alla fine chiude sempre stream e socket.
 */
public class ClientHandler implements Runnable {

    private final Socket socket;
    private String nickname; // null finche' il client non ha fatto LOGIN

    public ClientHandler(Socket socket) {
        this.socket = socket;
    }

    @Override
    public void run() {
        // try-with-resources: stream e socket vengono chiusi in ogni caso
        // (QUIT, fine del flusso o IOException)
        try (Socket s = socket;
             BufferedReader in = new BufferedReader(
                     new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter out = new PrintWriter(
                     new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), true)) {

            boolean quitRicevuto = false;
            String riga;
            while (!quitRicevuto && (riga = in.readLine()) != null) {
                quitRicevuto = !elaboraRiga(riga, out);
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
        }
    }

    private void gestisciMessaggio(String testo, PrintWriter out) {
        if (nickname == null) {
            out.println(Protocollo.RISP_ERR + " Devi prima fare LOGIN");
        } else if (testo.isEmpty()) {
            out.println(Protocollo.RISP_ERR + " Messaggio vuoto");
        } else {
            log("messaggio di " + nickname + ": " + testo);
            // FASE 1: eco al solo mittente.
            // FASE 2: diventera' un broadcast a tutti i client connessi.
            out.println(Protocollo.RISP_MSG + " " + nickname + " " + testo);
        }
    }

    private void log(String testo) {
        System.out.println("  -- SERVER --  [" + (nickname != null ? nickname : "?") + "] " + testo);
    }
}
