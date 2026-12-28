package utbmexpress.enligne;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.BindException;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import utbmexpress.donnees.ChargeurDonnees;
import utbmexpress.modele.Couleur;
import utbmexpress.modele.CouleurPion;
import utbmexpress.modele.EcouteurPartie;
import utbmexpress.modele.EtatPartie;
import utbmexpress.modele.EtatVisible;
import utbmexpress.modele.EtatVisible.CarteVisible;
import utbmexpress.modele.EtatVisible.JoueurVisible;
import utbmexpress.modele.EtatVisible.TicketVisible;
import utbmexpress.modele.Partie;
import utbmexpress.modele.Site;
import utbmexpress.modele.TypeSeance;

/** Deux postes réunis sur cet ordinateur : l'hôte n'écoute que lui-même, donc aucun pare-feu n'intervient. */
class DeuxPostesTest {
    private static final InetAddress ICI = InetAddress.getLoopbackAddress();

    /** Ce qu'un poste reçoit, dans l'ordre : un état ou la raison d'un refus. Un écran n'accepte que le thread de l'interface : le poste signale les autres. */
    static class Poste implements EcouteurPartie {
        final BlockingQueue<Object> recus = new LinkedBlockingQueue<>();

        @Override public void etatRecu(EtatVisible etat) { ajouter(etat); }
        @Override public void actionRefusee(String raison) { ajouter(raison); }

        private void ajouter(Object recu) {
            recus.add(SwingUtilities.isEventDispatchThread() ? recu : "Hors du thread de l'interface : " + recu);
        }

        Object suivant() throws InterruptedException { return recus.poll(5, TimeUnit.SECONDS); }

        /** Les joueurs du prochain état reçu, ou la raison du refus si c'en est un. */
        Object joueurs() throws InterruptedException {
            Object recu = suivant();
            return recu instanceof EtatVisible etat ? etat.joueurs().stream().map(JoueurVisible::pseudo).toList() : recu;
        }
    }

    /** De quoi ouvrir une salle qui n'écoute que cet ordinateur, sur un port libre en TCP comme en UDP : Windows en réserve parfois cent de suite à un seul des deux. */
    static InetSocketAddress surCePoste() throws IOException {
        while (true) {
            try (ServerSocket liaisons = new ServerSocket(0, 1, ICI); DatagramSocket recherche = new DatagramSocket(liaisons.getLocalPort(), ICI)) {
                return new InetSocketAddress(ICI, recherche.getLocalPort());
            } catch (BindException occupe) {
                // Au suivant.
            }
        }
    }

    /** Relie un poste à l'hôte ; la fin de la liaison y arrive comme un refus. */
    private static ActionsDistantes relier(Poste poste) throws IOException {
        return new ActionsDistantes(ICI, poste, poste::actionRefusee);
    }

    private final Poste posteHote = new Poste();
    private final ChargeurDonnees donnees = new ChargeurDonnees();
    private final Partie partie = new Partie(donnees.getPlateau(), donnees.getCartesLigne(), donnees.getTickets(), 1);
    private InetSocketAddress ecouteHabituelle;
    private Hote hote;
    private String numero;

    @BeforeEach void ouvrirLaSalle() throws Exception {
        ecouteHabituelle = Hote.ecoute;
        Hote.ecoute = surCePoste();
        partie.initialiserPartie(5);
        partie.ajouterJoueur("Pierre");
        hote = new Hote(partie, posteHote);
        EtatVisible etat = (EtatVisible) posteHote.suivant();
        assertEquals(List.of("Pierre"), etat.joueurs().stream().map(JoueurVisible::pseudo).toList());
        numero = etat.numeroSalle();
    }

    @AfterEach void fermerLaSalle() {
        hote.close();
        Hote.ecoute = ecouteHabituelle;
    }

    @Test void unJoueurTrouveLaSalleEtLesDeuxPostesLeVoientArriver() throws Exception {
        Poste posteJoueur = new Poste();
        InetAddress adresse = ActionsDistantes.chercherHote(numero);

        try (ActionsDistantes joueur = new ActionsDistantes(adresse, posteJoueur, posteJoueur::actionRefusee)) {
            joueur.ajouterJoueur(numero, "Éloïse");

            assertEquals(List.of("Pierre", "Éloïse"), posteJoueur.joueurs());
            assertEquals(List.of("Pierre", "Éloïse"), posteHote.joueurs());
        }
    }

    @Test void chaquePosteRecoitSonPropreEtat() throws Exception {
        Poste posteJoueur = new Poste();
        try (ActionsDistantes joueur = relier(posteJoueur)) {
            joueur.ajouterJoueur(numero, "Jolie");
            assertEquals(CouleurPion.BLEU, ((EtatVisible) posteJoueur.suivant()).moi());
            assertEquals(CouleurPion.ROUGE, ((EtatVisible) posteHote.suivant()).moi());
        }
    }

    /** Relié avant la fermeture, un poste peut donner son pseudo juste après : sans réponse, il chercherait toujours. */
    @Test void unPosteQuiArriveQuandLaSalleFermeLApprend() throws Exception {
        Poste posteJoueur = new Poste();
        try (ActionsDistantes joueur = relier(posteJoueur)) {
            joueur.ajouterJoueur("0000", "Jolie");
            assertEquals("Numéro de salle incorrect", posteJoueur.suivant());
            hote.close();
            joueur.ajouterJoueur(numero, "Jolie");
            assertEquals("La liaison avec l'hôte est coupée", posteJoueur.suivant());
        }
    }

    @Test void unPosteNePrendQuUnePlace() throws Exception {
        Poste posteJoueur = new Poste();
        try (ActionsDistantes joueur = relier(posteJoueur)) {
            joueur.ajouterJoueur(numero, "Jolie");
            assertEquals(List.of("Pierre", "Jolie"), posteJoueur.joueurs());
            joueur.ajouterJoueur(numero, "Koffi");
            assertEquals("Message illisible", posteJoueur.joueurs());
        }
    }

    @Test void unSixiemeJoueurEstRefuse() throws Exception {
        List<ActionsDistantes> arrives = new ArrayList<>();
        try {
            for (String pseudo : List.of("Jolie", "Koffi", "Mafor", "Ruphine")) {
                arrives.add(relier(new Poste()));
                arrives.get(arrives.size() - 1).ajouterJoueur(numero, pseudo);
                posteHote.suivant();
            }
            Poste posteEnTrop = new Poste();
            arrives.add(relier(posteEnTrop));
            arrives.get(4).ajouterJoueur(numero, "Éloïse");
            assertEquals("Partie complète ou déjà démarrée", posteEnTrop.joueurs());
        } finally {
            arrives.forEach(ActionsDistantes::close);
        }
    }

    @Test void unEtatCompletTraverseLeReseauSansRienPerdre() {
        TicketVisible ticket = new TicketVisible(4, TypeSeance.TD, "Clémenceau", "Bâtiment A", Site.BELFORT, "Salles de cours", 5, true);
        EtatVisible etat = new EtatVisible("4821", 2, EtatPartie.EN_COURS,
                List.of(new JoueurVisible("Pierre", CouleurPion.ROUGE, 27, 1, false, 0, false, List.of()),
                        new JoueurVisible("Éloïse", CouleurPion.BLEU, 28, 0, true, 0, true, List.of(ticket))),
                CouleurPion.ROUGE, true, Map.of(25, CouleurPion.ROUGE, 99, CouleurPion.BLEU),
                List.of(new CarteVisible(12, Couleur.OPTYMO_2), new CarteVisible(70, null)), CouleurPion.BLEU,
                List.of(new CarteVisible(37, Couleur.THNS_1)), List.of(ticket), List.of());

        assertEquals(etat, Liaison.GSON.fromJson(Liaison.GSON.toJson(etat), EtatVisible.class));
    }

    @Test void unJoueurQuiFermeSaFenetreLibereSaPlace() throws Exception {
        Poste posteJoueur = new Poste();
        try (ActionsDistantes joueur = relier(posteJoueur)) {
            joueur.ajouterJoueur(numero, "Jolie");
            posteJoueur.suivant();
            assertEquals(List.of("Pierre", "Jolie"), posteHote.joueurs());
        }
        assertEquals(List.of("Pierre"), posteHote.joueurs());
        assertNull(posteJoueur.recus.poll(300, TimeUnit.MILLISECONDS), "partir de soi-même n'est pas une erreur");
    }

    @Test void unJoueurApprendQueLHoteAFermeSonProgramme() throws Exception {
        Poste posteJoueur = new Poste();
        try (ActionsDistantes joueur = relier(posteJoueur)) {
            joueur.ajouterJoueur(numero, "Jolie");
            posteJoueur.suivant();
            hote.close();
            assertEquals("La liaison avec l'hôte est coupée", posteJoueur.suivant());
        }
    }

    @Test void unPosteMuetEstConsidereCommePartiMaisPasUnJoueurQuiReflechit() throws Exception {
        int delaiHabituel = Liaison.silenceMax;
        Liaison.silenceMax = 600;
        Poste posteJoueur = new Poste();
        try (ActionsDistantes joueur = relier(posteJoueur);
             Socket muet = new Socket(ICI, Hote.ecoute.getPort())) {
            joueur.ajouterJoueur(numero, "Jolie");
            assertEquals(List.of("Pierre", "Jolie"), posteHote.joueurs());
            muet.getOutputStream().write((Liaison.GSON.toJson(new Liaison.Action("ajouterJoueur", numero, "Mafor")) + "\n").getBytes(StandardCharsets.UTF_8));
            assertEquals(List.of("Pierre", "Jolie", "Mafor"), posteHote.joueurs());

            assertEquals(List.of("Pierre", "Jolie"), posteHote.joueurs());
            assertNull(posteHote.recus.poll(1500, TimeUnit.MILLISECONDS), "Jolie ne joue pas, mais son poste est là");
            assertEquals(3, posteJoueur.recus.size(), "deux arrivées et un départ : un signe de vie n'est pas un message");
        } finally {
            Liaison.silenceMax = delaiHabituel;
        }
    }

    @Test void personneNeRepondPourUnAutreNumero() throws Exception {
        assertNull(ActionsDistantes.chercherHote("0000"));   // un numéro de salle ne commence jamais par 0
    }

    @Test void unMauvaisNumeroEstRefuseMemeAvecLaBonneAdresse() throws Exception {
        Poste posteJoueur = new Poste();
        try (ActionsDistantes joueur = relier(posteJoueur)) {
            joueur.ajouterJoueur("0000", "Jolie");
            assertEquals("Numéro de salle incorrect", posteJoueur.suivant());
        }
    }

    @Test void unMessageIllisibleEstRefusePuisLaSalleContinue() throws Exception {
        try (Socket brut = new Socket(ICI, Hote.ecoute.getPort())) {
            OutputStream sortie = brut.getOutputStream();
            sortie.write("bonjour\n{}\n[1]\n".getBytes(StandardCharsets.UTF_8));
            BufferedReader entree = new BufferedReader(new InputStreamReader(brut.getInputStream(), StandardCharsets.UTF_8));
            brut.setSoTimeout(5000);
            for (int i = 0; i < 3; i++)
                assertEquals("{\"type\":\"refus\",\"raison\":\"Message illisible\"}", entree.readLine());
        }
        unJoueurTrouveLaSalleEtLesDeuxPostesLeVoientArriver();
    }
}
