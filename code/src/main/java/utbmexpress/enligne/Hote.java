package utbmexpress.enligne;

import java.io.Closeable;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import javax.swing.SwingUtilities;
import utbmexpress.modele.ActionRefuseeException;
import utbmexpress.modele.ActionsJoueur;
import utbmexpress.modele.ActionsLocales;
import utbmexpress.modele.EcouteurPartie;
import utbmexpress.modele.EtatPartie;
import utbmexpress.modele.EtatVisible;
import utbmexpress.modele.Joueur;
import utbmexpress.modele.Partie;

/**
 * Le poste qui héberge la salle : il tient la partie. Il répond aux postes qui cherchent son numéro sur le réseau local,
 * reçoit leurs messages, puis envoie à chacun le nouvel état ou un refus.
 */
public class Hote implements Closeable {
    /**
     * Toutes les adresses de ce poste, et un seul numéro de port pour la recherche de la salle (UDP) comme pour les liaisons (TCP).
     * Les tests n'écoutent que ce poste, sur un port libre : aucun pare-feu n'intervient.
     */
    static volatile InetSocketAddress ecoute = new InetSocketAddress(48270);

    private final Partie partie;
    private final String numeroSalle;
    private final EcouteurPartie ecran;
    private final ServerSocket accueil;
    private final DatagramSocket recherche;
    /** Celui qui joue sur ce poste ; null si l'hôte ne joue pas. */
    private Joueur joueurDuPoste;
    /** Les joueurs des autres postes ; utilisé, comme la partie, dans le seul thread de l'interface. */
    private final Map<Liaison, Joueur> joueurs = new LinkedHashMap<>();

    /** Ouvre la salle d'une partie qui attend ses joueurs ; l'hôte s'y trouve déjà s'il joue. */
    public Hote(Partie partie, EcouteurPartie ecran) throws IOException {
        this.partie = partie;
        this.ecran = ecran;
        accueil = new ServerSocket(ecoute.getPort(), 50, ecoute.getAddress());
        try {
            recherche = new DatagramSocket(ecoute);
        } catch (IOException e) {
            accueil.close();
            throw e;
        }
        joueurDuPoste = partie.getJoueurs().isEmpty() ? null : partie.getJoueurs().get(0);
        numeroSalle = partie.genererNumeroSalle();
        Liaison.enArrierePlan(this::repondreAuxRecherches).start();
        Liaison.enArrierePlan(this::accueillirLesPostes).start();
        SwingUtilities.invokeLater(this::diffuser);
    }

    /** L'adresse de ce poste sur le réseau local, à donner aux joueurs dont la recherche ne trouve pas la salle. */
    public static String adresse() {
        try (DatagramSocket socket = new DatagramSocket()) {
            // Rien n'est envoyé : cette adresse d'exemple fait seulement choisir au système la bonne carte réseau.
            socket.connect(new InetSocketAddress("192.0.2.1", 9));
            return socket.getLocalAddress().getHostAddress();
        } catch (IOException e) {
            return "aucun réseau";
        }
    }

    /** Ce qu'un poste demande à tout le réseau ; l'hôte de cette salle renvoie la même chose. */
    static byte[] question(String numeroSalle) {
        return Liaison.GSON.toJson(new Liaison.Action("verifierNumeroSalle", numeroSalle, null))
                .getBytes(StandardCharsets.UTF_8);
    }

    private void repondreAuxRecherches() {
        byte[] question = question(numeroSalle);
        while (!recherche.isClosed()) {
            DatagramPacket recu = new DatagramPacket(new byte[512], 512);
            try {
                recherche.receive(recu);
                if (Arrays.equals(question, Arrays.copyOf(recu.getData(), recu.getLength()))) recherche.send(recu);
            } catch (IOException e) {
                // Salle fermée ou réponse impossible : le poste qui cherche posera la question une nouvelle fois.
            }
        }
    }

    private void accueillirLesPostes() {
        while (!accueil.isClosed()) {
            try {
                Liaison poste = new Liaison(accueil.accept());
                poste.ecouter(Liaison.Action.class, message -> traiter(poste, message), () -> partir(poste));
            } catch (IOException e) {
                // Salle fermée, ou poste reparti aussitôt : les autres peuvent toujours arriver.
            }
        }
    }

    // ------------------------------------------------------------------ les arrivées et les départs

    private void traiter(Liaison poste, Liaison.Action message) {
        Joueur joueur = joueurs.get(poste);
        if (accueil.isClosed()) {
            if (joueur == null) poste.close();   // il est arrivé pendant que la salle fermait
        } else if (message == null || message.action() == null) {
            refuser(poste, "Message illisible");
        } else if (joueur == null) {
            accueillir(poste, message);
        } else {
            jouer(poste, joueur, message);
        }
    }

    private void accueillir(Liaison poste, Liaison.Action message) {
        if (!message.action().equals("ajouterJoueur") || message.pseudo() == null) {
            refuser(poste, "Message illisible");
        } else if (!partie.verifierNumeroSalle(message.numeroSalle())) {
            refuser(poste, "Numéro de salle incorrect");
        } else {
            try {
                joueurs.put(poste, partie.ajouterJoueur(message.pseudo()));
                diffuser();
            } catch (ActionRefuseeException refus) {
                refuser(poste, refus.getMessage());
            }
        }
    }

    private static void refuser(Liaison poste, String raison) {
        poste.envoyer(new Liaison.Reponse("refus", null, raison));
    }

    private void partir(Liaison poste) {
        Joueur joueur = joueurs.remove(poste);
        if (joueur == null) return;
        partie.retirerJoueur(joueur);
        diffuser();
    }

    /** L'hôte laisse sa place de joueur ; la salle reste ouverte sur son poste. */
    public void retirerHote() {
        partie.retirerHote();
        joueurDuPoste = null;
        diffuser();
    }

    // ------------------------------------------------------------------ la partie

    /** Les actions de celui qui joue sur ce poste : elles ne passent pas par le réseau, mais les autres en voient aussitôt l'effet. */
    public ActionsJoueur getActions() {
        return new ActionsLocales(partie, joueurDuPoste, reponses(ecran::actionRefusee)) {
            /** La partie reste sur ce poste : l'hôte continue de la suivre, sans jouer. */
            @Override public void quitter() {
                retirerHote();
            }
        };
    }

    /** Une action acceptée donne un nouvel état à tous ; un refus ne regarde que son auteur. */
    private EcouteurPartie reponses(Consumer<String> refuser) {
        return new EcouteurPartie() {
            @Override public void etatRecu(EtatVisible etat) {
                diffuser();
            }

            @Override public void actionRefusee(String raison) {
                refuser.accept(raison);
            }
        };
    }

    /** Un identifiant absent du message est traité comme un identifiant inconnu : l'action est impossible. */
    private void jouer(Liaison poste, Joueur joueur, Liaison.Action message) {
        ActionsJoueur actions = new ActionsLocales(partie, joueur, reponses(raison -> refuser(poste, raison)));
        List<Integer> idCartes = Objects.requireNonNullElse(message.idCartes(), List.of()), idTickets = Objects.requireNonNullElse(message.idTickets(), List.of());
        switch (message.action()) {
            case "choisirTicketsDeDepart" -> actions.choisirTicketsDeDepart(idTickets);
            case "prendreCarteVisible" -> actions.prendreCarteVisible(Objects.requireNonNullElse(message.indice(), -1));
            case "prendreCarteCachee" -> actions.prendreCarteCachee();
            case "prendreRoute" -> actions.prendreRoute(Objects.requireNonNullElse(message.idRoute(), -1), idCartes);
            case "piocherTickets" -> actions.piocherTickets();
            case "validerTickets" -> actions.validerTickets(idTickets);
            default -> refuser(poste, "Message illisible");
        }
    }

    /** Chaque poste reçoit son propre état ; l'hôte affiche le sien sans passer par le réseau. */
    private void diffuser() {
        if (accueil.isClosed()) return;   // la salle a fermé ou la partie est finie : les postes s'en vont, il n'y a plus rien à annoncer
        joueurs.forEach((poste, joueur) -> poste.envoyer(new Liaison.Reponse("etat", EtatVisible.pour(joueur, partie), null)));
        if (partie.getEtat() == EtatPartie.TERMINEE) nePlusAccueillir();
        ecran.etatRecu(EtatVisible.pour(joueurDuPoste, partie));
    }

    /** La salle est introuvable à partir de maintenant : cet ordinateur peut en ouvrir une autre. */
    private void nePlusAccueillir() {
        recherche.close();
        try {
            accueil.close();
        } catch (IOException e) {
            // Déjà fermée.
        }
    }

    @Override public void close() {
        nePlusAccueillir();
        SwingUtilities.invokeLater(() -> joueurs.keySet().forEach(Liaison::close));
    }
}
