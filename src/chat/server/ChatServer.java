package chat.server;

import chat.common.Protocollo;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Server della chat: serve PIU' client contemporaneamente.
 *
 * Il thread principale fa solo accept() in ciclo e consegna ogni socket a un
 * thread del pool (ExecutorService): cosi' accept() non resta mai bloccato
 * dietro una sessione e le nuove connessioni vengono accettate subito.
 * Lo stato condiviso (client connessi) e' in GestoreConnessioni.
 *
 * Uso: ChatServer [porta] [timeoutInattivitaSecondi]
 */
public class ChatServer {

    public static void main(String[] args) {
        int porta = leggiIntero(args, 0, Protocollo.PORTA_DEFAULT, "Porta");
        int timeoutSec = leggiIntero(args, 1, Protocollo.TIMEOUT_INATTIVITA_DEFAULT_SEC, "Timeout");
        GestoreConnessioni gestore = new GestoreConnessioni();
        // Pool "cached": crea un thread per client se serve e riusa quelli liberi
        ExecutorService executor = Executors.newCachedThreadPool();

        try (ServerSocket server = new ServerSocket(porta)) {
            System.out.println("\n ===  CONSOLE SERVER CHAT  === \n");
            System.out.println("[SERVER] In ascolto sulla porta " + porta
                    + " (timeout di inattivita': " + timeoutSec + " s)...");

            while (true) {
                try {
                    Socket cliente = server.accept();
                    System.out.println("  -- SERVER --  Connessione da "
                            + cliente.getInetAddress().getHostAddress() + ":" + cliente.getPort());

                    // Ogni sessione gira in un thread del pool
                    executor.submit(new ClientHandler(cliente, gestore, timeoutSec * 1000));

                } catch (IOException e) {
                    // Un errore su un singolo client non deve fermare il server
                    System.out.println("  -- SERVER --  Errore accept: " + e.getMessage());
                }
            }
        } catch (IOException e) {
            System.out.println("Errore avvio server: " + e.getMessage());
        } finally {
            executor.shutdown();
        }
    }

    /** Legge l'argomento numero 'indice' come intero positivo, altrimenti usa il valore di default. */
    private static int leggiIntero(String[] args, int indice, int predefinito, String nome) {
        if (args.length > indice) {
            try {
                int valore = Integer.parseInt(args[indice]);
                if (valore > 0) {
                    return valore;
                }
            } catch (NumberFormatException e) {
                // gestito sotto: valore non valido
            }
            System.out.println(nome + " non valido, uso " + predefinito);
        }
        return predefinito;
    }
}
