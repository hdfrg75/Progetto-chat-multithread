package chat.server;

import chat.common.Protocollo;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Server della chat - FASE 2: serve PIU' client contemporaneamente.
 *
 * Il thread principale fa solo accept() in ciclo e consegna ogni socket a un
 * thread del pool (ExecutorService): cosi' accept() non resta mai bloccato
 * dietro una sessione e le nuove connessioni vengono accettate subito.
 * Lo stato condiviso (client connessi) e' in GestoreConnessioni.
 */
public class ChatServer {

    public static void main(String[] args) {
        int porta = leggiPorta(args);
        GestoreConnessioni gestore = new GestoreConnessioni();
        // Pool "cached": crea un thread per client se serve e riusa quelli liberi
        ExecutorService executor = Executors.newCachedThreadPool();

        try (ServerSocket server = new ServerSocket(porta)) {
            System.out.println("\n ===  CONSOLE SERVER CHAT  === \n");
            System.out.println("[SERVER] In ascolto sulla porta " + porta + "...");

            while (true) {
                try {
                    Socket cliente = server.accept();
                    System.out.println("  -- SERVER --  Connessione da "
                            + cliente.getInetAddress().getHostAddress() + ":" + cliente.getPort());

                    // FASE 2: ogni sessione gira in un thread del pool
                    executor.submit(new ClientHandler(cliente, gestore));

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

    private static int leggiPorta(String[] args) {
        if (args.length > 0) {
            try {
                return Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.out.println("Porta non valida, uso " + Protocollo.PORTA_DEFAULT);
            }
        }
        return Protocollo.PORTA_DEFAULT;
    }
}
