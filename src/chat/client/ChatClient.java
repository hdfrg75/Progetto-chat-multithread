package chat.client;

import chat.common.Protocollo;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Client della chat da terminale.
 *
 * Due thread:
 *  - main: legge la tastiera e invia le richieste al server;
 *  - "ricezione-server": ascolta di continuo il socket e stampa quanto arriva.
 * Cosi' la lettura da tastiera non blocca la ricezione dei messaggi.
 *
 * Comandi utente:  testo libero = messaggio pubblico | /nick <nome> | /quit
 */
public class ChatClient {

    // Condivisi tra i due thread -> AtomicBoolean (visibilita' garantita)
    private static final AtomicBoolean connesso = new AtomicBoolean(true);
    private static final AtomicBoolean uscitaRichiesta = new AtomicBoolean(false);

    public static void main(String[] args) {
        String host = args.length > 0 ? args[0] : Protocollo.HOST_DEFAULT;
        int porta = leggiPorta(args);

        System.out.println("\n ===  CONSOLE CLIENT CHAT  === \n");

        try (Socket socket = new Socket(host, porta);
             BufferedReader tastiera = new BufferedReader(
                     new InputStreamReader(System.in, StandardCharsets.UTF_8));
             BufferedReader in = new BufferedReader(
                     new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter out = new PrintWriter(
                     new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true)) {

            System.out.println("  -- CLIENT --  Connesso a " + host + ":" + porta);
            System.out.println("  -- CLIENT --  Comandi: /nick <nome>, /quit. Altro testo = messaggio.");

            Thread ricezione = new Thread(() -> ascoltaServer(in), "ricezione-server");
            ricezione.setDaemon(true);
            ricezione.start();

            System.out.print("  -- CLIENT --  Scegli il tuo nickname: ");
            String nick = tastiera.readLine();
            if (nick != null) {
                out.println(Protocollo.CMD_LOGIN + " " + nick.trim());
                cicloInvio(tastiera, out);
            }

            // Se non e' stato inviato QUIT (es. Ctrl+D), chiudiamo comunque in modo pulito
            if (uscitaRichiesta.compareAndSet(false, true) && connesso.get()) {
                out.println(Protocollo.CMD_QUIT);
            }
            ricezione.join(2000); // lascia il tempo di ricevere "OK BYE"

        } catch (IOException e) {
            System.out.println("Errore di connessione: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Legge la tastiera e traduce i comandi utente in richieste del protocollo. */
    private static void cicloInvio(BufferedReader tastiera, PrintWriter out) throws IOException {
        String riga;
        while (connesso.get() && (riga = tastiera.readLine()) != null) {
            riga = riga.trim();
            if (riga.isEmpty()) {
                continue;
            }
            if (!connesso.get()) {
                break; // il server ha chiuso mentre aspettavamo l'input
            }

            if (riga.equalsIgnoreCase("/quit")) {
                uscitaRichiesta.set(true);
                out.println(Protocollo.CMD_QUIT);
                return;
            } else if (riga.toLowerCase().startsWith("/nick ")) {
                out.println(Protocollo.CMD_LOGIN + " " + riga.substring(6).trim());
            } else {
                out.println(Protocollo.CMD_MSG + " " + riga);
            }

            // PrintWriter non lancia eccezioni: controlliamo noi l'errore di scrittura
            if (out.checkError()) {
                System.out.println("  -- CLIENT --  Errore di invio: connessione persa.");
                connesso.set(false);
                return;
            }
        }
    }

    /** Eseguito dal thread di ricezione: stampa ogni riga inviata dal server. */
    private static void ascoltaServer(BufferedReader in) {
        try {
            String riga;
            while ((riga = in.readLine()) != null) {
                System.out.println(formatta(riga));
            }
        } catch (IOException e) {
            if (!uscitaRichiesta.get()) {
                System.out.println("  -- CLIENT --  Errore di ricezione: " + e.getMessage());
            }
        } finally {
            connesso.set(false);
            if (!uscitaRichiesta.get()) {
                System.out.println("  -- CLIENT --  Connessione chiusa dal server. Premi Invio per uscire.");
            }
        }
    }

    /** Rende leggibile una riga del protocollo. */
    private static String formatta(String riga) {
        String[] parti = Protocollo.dividi(riga);
        switch (parti[0]) {
            case Protocollo.RISP_MSG:
                String[] mt = parti[1].split(" ", 2);
                return "[" + mt[0] + "]: " + (mt.length > 1 ? mt[1] : "");
            case Protocollo.RISP_INFO:
                return "  -- INFO --  " + parti[1];
            case Protocollo.RISP_OK:
                return "  [OK] " + parti[1];
            case Protocollo.RISP_ERR:
                return "  [ERRORE] " + parti[1];
            default:
                return riga;
        }
    }

    private static int leggiPorta(String[] args) {
        if (args.length > 1) {
            try {
                return Integer.parseInt(args[1]);
            } catch (NumberFormatException e) {
                System.out.println("Porta non valida, uso " + Protocollo.PORTA_DEFAULT);
            }
        }
        return Protocollo.PORTA_DEFAULT;
    }
}
