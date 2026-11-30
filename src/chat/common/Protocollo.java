package chat.common;

/**
 * Protocollo testuale della chat (UTF-8, un messaggio per riga).
 *
 * RICHIESTE  Client -> Server:
 *   LOGIN <nickname>   registra il nickname (3-16 caratteri: lettere, cifre, '_')
 *   MSG <testo>        invia un messaggio pubblico
 *   QUIT               chiude la sessione in modo pulito
 *
 * RISPOSTE   Server -> Client:
 *   OK <testo>         comando eseguito
 *   ERR <motivo>       comando rifiutato (non chiude la connessione)
 *   MSG <mittente> <testo>   messaggio di chat
 *   INFO <testo>       notifica del server
 *
 * Ogni riga ha la forma "<COMANDO> <argomento>": il comando termina al primo spazio.
 * Il comando e' case-insensitive, l'argomento viene lasciato intatto.
 */
public final class Protocollo {

    public static final String HOST_DEFAULT = "127.0.0.1";
    public static final int PORTA_DEFAULT = 5000;

    // Comandi Client -> Server
    public static final String CMD_LOGIN = "LOGIN";
    public static final String CMD_MSG = "MSG";
    public static final String CMD_QUIT = "QUIT";

    // Prefissi delle righe Server -> Client
    public static final String RISP_OK = "OK";
    public static final String RISP_ERR = "ERR";
    public static final String RISP_MSG = "MSG";
    public static final String RISP_INFO = "INFO";

    private static final String NICK_REGEX = "[A-Za-z0-9_]{3,16}";

    private Protocollo() {
        // classe di sole costanti e utilita': non istanziabile
    }

    /** Divide una riga in {comando, argomento}. L'argomento e' "" se assente. */
    public static String[] dividi(String riga) {
        String pulita = riga.trim();
        int spazio = pulita.indexOf(' ');
        if (spazio < 0) {
            return new String[]{pulita.toUpperCase(), ""};
        }
        return new String[]{
                pulita.substring(0, spazio).toUpperCase(),
                pulita.substring(spazio + 1).trim()
        };
    }

    public static boolean nicknameValido(String nick) {
        return nick != null && nick.matches(NICK_REGEX);
    }
}
