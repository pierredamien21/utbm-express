package utbmexpress.enligne;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import java.io.BufferedReader;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import javax.swing.SwingUtilities;
import utbmexpress.modele.EtatVisible;

/**
 * La liaison entre le poste d'un joueur et celui de l'hôte. Un message est un objet JSON écrit sur une seule ligne,
 * en UTF-8. Il est lu et envoyé hors du thread de l'interface, mais traité dans ce thread.
 */
final class Liaison implements Closeable {
    /**
     * Du joueur vers l'hôte : le nom de l'opération demandée et ce qu'il lui faut ; une valeur null ne s'écrit pas dans le message.
     * Une action de la partie ne porte que des identifiants : l'hôte retrouve lui-même les objets.
     */
    record Action(String action, String numeroSalle, String pseudo, Integer indice, Integer idRoute, List<Integer> idCartes, List<Integer> idTickets) {
        /** Pour trouver la salle, puis y entrer. */
        Action(String action, String numeroSalle, String pseudo) {
            this(action, numeroSalle, pseudo, null, null, null, null);
        }

        /** Pendant la partie. */
        Action(String action, Integer indice, Integer idRoute, List<Integer> idCartes, List<Integer> idTickets) {
            this(action, null, null, indice, idRoute, idCartes, idTickets);
        }
    }

    /** De l'hôte vers un joueur : un nouvel état, ou la raison d'un refus. */
    record Reponse(String type, EtatVisible etat, String raison) { }

    static final Gson GSON = new Gson();
    /** Un poste muet aussi longtemps, en millisecondes, est considéré comme parti ; les tests raccourcissent ce délai. */
    static volatile int silenceMax = 30_000;

    private final Socket socket;
    private final Writer sortie;
    /** Un seul thread d'envoi par liaison : les messages partent dans l'ordre. Une fois la liaison coupée, ils sont abandonnés. */
    private final ScheduledExecutorService envois = new ScheduledThreadPoolExecutor(1, Liaison::enArrierePlan, new ThreadPoolExecutor.DiscardPolicy());

    Liaison(Socket socket) throws IOException {
        this.socket = socket;
        this.sortie = new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8);
        socket.setSoTimeout(silenceMax);
        // Un signe de vie, que l'autre poste ignore : sans cette ligne vide, une perte du Wi-Fi ne serait jamais signalée.
        envois.scheduleWithFixedDelay(() -> ecrire(""), silenceMax / 3, silenceMax / 3, TimeUnit.MILLISECONDS);
    }

    /** Un thread qui n'empêche pas le programme de se terminer. */
    static Thread enArrierePlan(Runnable tache) {
        Thread thread = new Thread(tache, "réseau");
        thread.setDaemon(true);
        return thread;
    }

    /** Appelle traiter pour chaque message reçu (null s'il est illisible), puis fin quand la liaison est coupée. */
    <T> void ecouter(Class<T> type, Consumer<T> traiter, Runnable fin) {
        enArrierePlan(() -> {
            // shortcut: longueur d'une ligne non limitée, à borner si le jeu sort un jour du réseau local
            try (BufferedReader entree = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
                for (String ligne; (ligne = entree.readLine()) != null; ) {
                    if (ligne.isEmpty()) continue;
                    T message = lire(ligne, type);
                    SwingUtilities.invokeLater(() -> traiter.accept(message));
                }
            } catch (IOException e) {
                // Liaison coupée ou poste muet trop longtemps : la suite est la même que pour un départ normal.
            }
            couper();
            SwingUtilities.invokeLater(fin);
        }).start();
    }

    private static <T> T lire(String ligne, Class<T> type) {
        try {
            return GSON.fromJson(ligne, type);
        } catch (JsonParseException e) {
            return null;
        }
    }

    void envoyer(Object message) {
        envois.execute(() -> ecrire(GSON.toJson(message)));
    }

    private void ecrire(String ligne) {
        try {
            sortie.write(ligne + "\n");
            sortie.flush();
        } catch (IOException e) {
            // L'autre poste est parti : la lecture s'arrête aussi et appelle fin.
        }
    }

    /** Coupe la liaison une fois partis les messages en attente : sans cela, le dernier état de la partie pourrait se perdre. */
    @Override public void close() {
        envois.execute(this::couper);
        envois.shutdown();
    }

    private void couper() {
        envois.shutdownNow();
        try {
            socket.close();
        } catch (IOException e) {
            // Déjà coupée.
        }
    }
}
