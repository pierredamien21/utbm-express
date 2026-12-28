package utbmexpress.enligne;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.stream.Stream;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import utbmexpress.donnees.ChargeurDonnees;
import utbmexpress.enligne.DeuxPostesTest.Poste;
import utbmexpress.modele.ActionsJoueur;
import utbmexpress.modele.EtatPartie;
import utbmexpress.modele.EtatVisible;
import utbmexpress.modele.EtatVisible.CarteVisible;
import utbmexpress.modele.EtatVisible.TicketVisible;
import utbmexpress.modele.Partie;
import utbmexpress.modele.PartieEnregistree;
import utbmexpress.modele.PartieEnregistree.Etape;

/** Une partie dont chaque joueur a son poste : toutes les actions passent par l'hôte, qui les vérifie puis répond à chacun. */
class ActionsDistantesTest {
    private static final InetAddress ICI = InetAddress.getLoopbackAddress();
    private static final List<String> PSEUDOS = List.of("Pierre", "Jolie", "Koffi", "Mafor", "Ruphine");
    /** Avec cette graine, de 2 à 5 joueurs, un autre que l'hôte pioche des tickets mission en cours de partie : la partie passe par toutes les actions. */
    private static final int GRAINE = 25;

    /** Un poste sans le code du jeu : il écrit lui-même les messages du document des choix techniques, et garde chaque ligne reçue. */
    private static class PosteBrut extends Poste implements ActionsJoueur, Closeable {
        private final Socket socket = new Socket(ICI, Hote.ecoute.getPort());
        private final BufferedReader entree = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        final List<String> lignes = new ArrayList<>();

        PosteBrut() throws IOException {
            socket.setSoTimeout(5000);
        }

        void ecrire(String message) {
            try {
                socket.getOutputStream().write((message + "\n").getBytes(StandardCharsets.UTF_8));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }

        @Override Object suivant() {
            try {
                String ligne = entree.readLine();
                while (ligne.isEmpty()) ligne = entree.readLine();   // l'hôte rappelle seulement qu'il est là
                lignes.add(ligne);
                Liaison.Reponse reponse = Liaison.GSON.fromJson(ligne, Liaison.Reponse.class);
                assertEquals(ligne, Liaison.GSON.toJson(reponse), "la ligne contient autre chose qu'un état ou un refus");
                return reponse.etat() == null ? reponse.raison() : reponse.etat();
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }

        @Override public void choisirTicketsDeDepart(List<Integer> idTickets) { ecrire("{\"action\":\"choisirTicketsDeDepart\",\"idTickets\":" + idTickets + "}"); }
        @Override public void prendreCarteVisible(int indice) { ecrire("{\"action\":\"prendreCarteVisible\",\"indice\":" + indice + "}"); }
        @Override public void prendreCarteCachee() { ecrire("{\"action\":\"prendreCarteCachee\"}"); }
        @Override public void prendreRoute(int idRoute, List<Integer> idCartes) { ecrire("{\"action\":\"prendreRoute\",\"idRoute\":" + idRoute + ",\"idCartes\":" + idCartes + "}"); }
        @Override public void piocherTickets() { ecrire("{\"action\":\"piocherTickets\"}"); }
        @Override public void validerTickets(List<Integer> idTickets) { ecrire("{\"action\":\"validerTickets\",\"idTickets\":" + idTickets + "}"); }
        @Override public void quitter() { close(); }

        @Override public void close() {
            try {
                socket.close();
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
    }

    private InetSocketAddress ecouteHabituelle;
    private String numero;
    private final List<Closeable> ouverts = new ArrayList<>();
    /** Un poste et des actions par joueur, dans l'ordre des tours ; l'hôte est le premier. */
    private final List<Poste> postes = new ArrayList<>();
    private final List<ActionsJoueur> actions = new ArrayList<>();

    @BeforeEach void nEcouterQueCetOrdinateur() throws IOException {
        ecouteHabituelle = Hote.ecoute;
        Hote.ecoute = DeuxPostesTest.surCePoste();
    }

    @AfterEach void toutFermer() throws IOException {
        for (Closeable ouvert : ouverts) ouvert.close();
        Hote.ecoute = ecouteHabituelle;
    }

    /** La salle de l'hôte, puis tous les autres joueurs, avec le jeu ou avec un poste brut. */
    private void lancer(int nbJoueurs, boolean postesBruts) throws Exception {
        ChargeurDonnees donnees = new ChargeurDonnees();
        Partie partie = new Partie(donnees.getPlateau(), donnees.getCartesLigne(), donnees.getTickets(), GRAINE);
        partie.initialiserPartie(nbJoueurs);
        partie.ajouterJoueur(PSEUDOS.get(0));
        postes.add(new Poste());
        Hote hote = new Hote(partie, postes.get(0));
        ouverts.add(hote);
        actions.add(hote.getActions());
        numero = ((EtatVisible) postes.get(0).suivant()).numeroSalle();
        while (postes.size() < nbJoueurs) {
            String pseudo = PSEUDOS.get(postes.size());
            if (postesBruts) {
                PosteBrut brut = new PosteBrut();
                brut.ecrire("{\"action\":\"ajouterJoueur\",\"numeroSalle\":\"" + numero + "\",\"pseudo\":\"" + pseudo + "\"}");
                postes.add(brut);
                actions.add(brut);
                ouverts.add(brut);
            } else {
                Poste poste = new Poste();
                ActionsDistantes distantes = new ActionsDistantes(ICI, poste, poste::actionRefusee);
                distantes.ajouterJoueur(numero, pseudo);
                postes.add(poste);
                actions.add(distantes);
                ouverts.add(distantes);
            }
            tousRecoivent();
        }
    }

    private void jouer(int joueur, Consumer<ActionsJoueur> action) {
        SwingUtilities.invokeLater(() -> action.accept(actions.get(joueur)));
    }

    /** Le nouvel état de chacun, dans l'ordre des tours. */
    private List<EtatVisible> tousRecoivent() throws InterruptedException {
        List<EtatVisible> etats = new ArrayList<>();
        for (Poste poste : postes) etats.add((EtatVisible) poste.suivant());
        return etats;
    }

    private void personneNeRecoitRien() throws InterruptedException {
        for (Poste poste : postes) assertNull(poste.recus.poll(200, TimeUnit.MILLISECONDS));
    }

    /** La même partie, jouée d'avance sur un seul poste. */
    private List<Etape> jouerDAvance() throws Exception {
        return new PartieEnregistree(GRAINE, numero, PSEUDOS.subList(0, postes.size())).etapes;
    }

    /** Rejoue par le réseau la partie jouée d'avance, et compare ce que chacun voit après chaque action. */
    private List<Etape> rejouer() throws Exception {
        List<Etape> etapes = jouerDAvance();
        for (Etape etape : etapes) {
            jouer(etape.auteur(), etape.action());
            assertEquals(etape.vues(), tousRecoivent());
        }
        return etapes;
    }

    @ParameterizedTest(name = "à {0} joueurs") @ValueSource(ints = {2, 3, 4, 5})
    void unePartieEntiereDonneLeMemeResultatQueSurUnSeulPoste(int nbJoueurs) throws Exception {
        lancer(nbJoueurs, false);
        List<Etape> etapes = rejouer();
        personneNeRecoitRien();   // la fin s'annonce une seule fois, même si chaque poste s'en va ensuite
        assertTrue(etapes.stream().anyMatch(etape -> etape.auteur() > 0 && etape.vues().get(0).etat() == EtatPartie.EN_COURS
                && !etape.vues().get(etape.auteur()).ticketsProposes().isEmpty()), "choisir une graine où un autre que l'hôte pioche des tickets");
    }

    @Test void laMainDUnJoueurNEstJamaisEnvoyeeAUnAutre() throws Exception {
        lancer(3, true);
        List<Etape> etapes = rejouer();
        for (int joueur = 1; joueur < 3; joueur++) {
            List<String> toutes = ((PosteBrut) postes.get(joueur)).lignes, lignes = toutes.subList(toutes.size() - etapes.size(), toutes.size());
            for (int i = 0; i < etapes.size(); i++)
                for (EtatVisible vue : etapes.get(i).vues())
                    for (String prive : vue == etapes.get(i).vues().get(joueur) ? List.<String>of() : prive(vue)) assertFalse(lignes.get(i).contains(prive), lignes.get(i));
        }
    }

    /** Le début de chaque carte de la main d'un joueur et de chacun de ses tickets, tels qu'ils s'écriraient dans un message. Les tickets sont révélés à la fin. */
    private static List<String> prive(EtatVisible vue) {
        Stream<String> cartes = vue.main().stream().map(carte -> "{\"idCarte\":" + carte.idCarte() + (carte.couleur() == null ? "}" : ",\"couleur\""));
        Stream<TicketVisible> tickets = vue.etat() == EtatPartie.TERMINEE ? Stream.of() : Stream.concat(vue.tickets().stream(), vue.ticketsProposes().stream());
        return Stream.concat(cartes, tickets.map(ticket -> "{\"idCarte\":" + ticket.idCarte() + ",\"type\"")).toList();
    }

    @Test void uneActionPartDansLaFormeDuDocument() throws Exception {
        try (ServerSocket hote = new ServerSocket(Hote.ecoute.getPort(), 1, ICI);
             ActionsDistantes joueur = new ActionsDistantes(ICI, new Poste(), raison -> { });
             BufferedReader entree = new BufferedReader(new InputStreamReader(hote.accept().getInputStream(), StandardCharsets.UTF_8))) {
            joueur.prendreRoute(25, List.of(37));
            joueur.prendreCarteCachee();
            assertEquals("{\"action\":\"prendreRoute\",\"idRoute\":25,\"idCartes\":[37]}", entree.readLine());
            assertEquals("{\"action\":\"prendreCarteCachee\"}", entree.readLine());
        }
    }

    // ------------------------------------------------------------------ ce que l'hôte refuse

    /** Chacun garde ses trois tickets de départ ; rend l'état de chacun au premier tour, celui de l'hôte. */
    private List<EtatVisible> choisirLesTickets() throws Exception {
        List<EtatVisible> etats = null;
        for (Etape etape : jouerDAvance().subList(0, postes.size())) {
            jouer(etape.auteur(), etape.action());
            etats = tousRecoivent();
        }
        return etats;
    }

    /** C'est au deuxième joueur : ni l'hôte, ni le troisième ne peuvent jouer à sa place. */
    @Test void uneActionHorsDeSonTourEstRefuseeASonAuteurSeulement() throws Exception {
        lancer(3, false);
        choisirLesTickets();
        for (int carte = 0; carte < 2; carte++) {
            jouer(0, ActionsJoueur::prendreCarteCachee);
            tousRecoivent();
        }
        for (Consumer<ActionsJoueur> action : List.<Consumer<ActionsJoueur>>of(ActionsJoueur::prendreCarteCachee, a -> a.prendreCarteVisible(0),
                a -> a.prendreRoute(25, List.of()), ActionsJoueur::piocherTickets, a -> a.validerTickets(List.of()), a -> a.choisirTicketsDeDepart(List.of()))) {
            for (int joueur : new int[]{0, 2}) {
                jouer(joueur, action);
                assertEquals("Ce n'est pas votre tour", postes.get(joueur).suivant());
            }
        }
        personneNeRecoitRien();
    }

    /** Un refus de la partie elle-même, avant puis pendant les tours, chez l'hôte comme chez un autre joueur. */
    @Test void unRefusDeLaPartieNArriveQuASonAuteur() throws Exception {
        lancer(2, false);
        for (int joueur = 0; joueur < 2; joueur++) {
            jouer(joueur, ActionsJoueur::prendreCarteCachee);
            assertEquals("Les tickets de départ ne sont pas encore tous choisis", postes.get(joueur).suivant());
            jouer(joueur, a -> a.choisirTicketsDeDepart(List.of()));
            assertEquals("Garder au moins 2 tickets", postes.get(joueur).suivant());
        }
        choisirLesTickets();
        jouer(0, a -> a.validerTickets(List.of()));
        assertEquals("Aucun ticket ne vous est proposé", postes.get(0).suivant());
        personneNeRecoitRien();
    }

    @Test void unMessageIllisibleOuIncompletNeChangeRien() throws Exception {
        lancer(2, true);
        PosteBrut jolie = (PosteBrut) postes.get(1);
        List<Integer> ticketsDePierre = jouerDAvance().get(0).vues().get(0).tickets().stream().map(TicketVisible::idCarte).toList();
        for (String tickets : List.of("", ",\"idTickets\":[null,null]", ",\"idTickets\":[998,999]", ",\"idTickets\":" + ticketsDePierre)) {
            jolie.ecrire("{\"action\":\"choisirTicketsDeDepart\"" + tickets + "}");
            assertEquals("Garder au moins 2 tickets", jolie.suivant(), tickets);
        }
        choisirLesTickets();
        jouer(0, ActionsJoueur::prendreCarteCachee);
        tousRecoivent();
        jouer(0, ActionsJoueur::prendreCarteCachee);
        List<EtatVisible> avant = tousRecoivent();
        for (String message : List.of("bonjour", "{}", "[]", "null", "{\"idRoute\":25}", "{\"action\":\"quitter\"}", "{\"action\":\"tricher\"}",
                "{\"action\":\"prendreCarteVisible\",\"indice\":\"un\"}", "{\"action\":\"prendreCarteVisible\",\"indice\":99999999999}",
                "{\"action\":\"ajouterJoueur\",\"numeroSalle\":\"" + numero + "\",\"pseudo\":\"Koffi\"}")) {
            jolie.ecrire(message);
            assertEquals("Message illisible", jolie.suivant(), message);
        }
        for (String message : List.of("{\"action\":\"prendreCarteVisible\"}", "{\"action\":\"prendreCarteVisible\",\"indice\":5}", "{\"action\":\"prendreCarteVisible\",\"indice\":-1}")) {
            jolie.ecrire(message);
            assertEquals("Cette carte n'est pas visible", jolie.suivant(), message);
        }
        for (String message : List.of("{\"action\":\"prendreRoute\"}", "{\"action\":\"prendreRoute\",\"idRoute\":999,\"idCartes\":[1]}")) {
            jolie.ecrire(message);
            assertEquals("Cette route n'existe pas", jolie.suivant(), message);
        }
        List<Integer> cartesDePierre = avant.get(0).main().stream().map(CarteVisible::idCarte).toList();
        for (String cartes : List.of("", ",\"idCartes\":[]", ",\"idCartes\":[null]", ",\"idCartes\":[999]", ",\"idCartes\":" + cartesDePierre)) {
            jolie.ecrire("{\"action\":\"prendreRoute\",\"idRoute\":25" + cartes + "}");
            assertEquals("Route refusée", jolie.suivant().toString().split(" :")[0], cartes);
        }
        jolie.ecrire("{\"action\":\"validerTickets\"}");
        assertEquals("Aucun ticket ne vous est proposé", jolie.suivant());

        jolie.prendreCarteCachee();   // après tous ces refus, son tour reste entier
        List<EtatVisible> apres = tousRecoivent();
        assertEquals(avant.get(0).main(), apres.get(0).main());
        assertEquals(avant.get(1).main().size() + 1, apres.get(1).main().size());
        assertEquals(avant.get(1).cartesVisibles(), apres.get(1).cartesVisibles());
    }

    // ------------------------------------------------------------------ les départs

    private EtatVisible recoit(int joueur) throws InterruptedException {
        return (EtatVisible) postes.get(joueur).suivant();
    }

    @Test void unJoueurPeutPartirPendantLeTourDUnAutre() throws Exception {
        lancer(3, false);
        List<EtatVisible> avant = choisirLesTickets();
        jouer(1, ActionsJoueur::quitter);
        EtatVisible pierre = recoit(0), koffi = recoit(2);
        assertTrue(pierre.joueurs().get(1).aQuitte());
        assertTrue(pierre.aMonTour(), "Pierre continue son tour");
        assertEquals(avant.get(0).main(), pierre.main());
        assertEquals(avant.get(2).main(), koffi.main());

        for (int carte = 0; carte < 2; carte++) {
            jouer(0, ActionsJoueur::prendreCarteCachee);
            recoit(0);
            koffi = recoit(2);
        }
        assertTrue(koffi.aMonTour(), "le tour de celui qui est parti est sauté");
        assertEquals("", postes.get(1).suivant(), "il est parti de lui-même");
        assertNull(postes.get(1).recus.poll(200, TimeUnit.MILLISECONDS), "il ne suit plus la partie");
    }

    /** Un message déjà reçu, mais pas encore affiché quand le joueur s'en va, le ramènerait dans la partie. */
    @Test void unMessageArriveJusteAvantLeDepartEstOublie() throws Exception {
        Poste poste = new Poste();
        try (ServerSocket hote = new ServerSocket(Hote.ecoute.getPort(), 1, ICI);
             ActionsDistantes joueur = new ActionsDistantes(ICI, poste, raison -> { });
             Socket liaison = hote.accept()) {
            Semaphore depart = new Semaphore(0);
            SwingUtilities.invokeLater(() -> {
                depart.acquireUninterruptibly();
                joueur.close();
            });
            liaison.getOutputStream().write("{\"type\":\"refus\",\"raison\":\"Route refusée\"}\n".getBytes(StandardCharsets.UTF_8));
            Thread.sleep(200);   // il attend maintenant son tour derrière le départ
            depart.release();
            assertNull(poste.recus.poll(200, TimeUnit.MILLISECONDS));
        }
    }

    /** Fenêtre fermée d'un coup, ou programme arrêté : aucun message ne prévient l'hôte. */
    @Test void celuiQuiDisparaitAuMilieuDeSonTourLaisseJouerLeSuivant() throws Exception {
        lancer(3, true);
        choisirLesTickets();
        jouer(0, ActionsJoueur::prendreCarteCachee);
        tousRecoivent();
        jouer(0, ActionsJoueur::prendreCarteCachee);
        tousRecoivent();
        jouer(1, ActionsJoueur::prendreCarteCachee);
        assertTrue(tousRecoivent().get(1).deuxiemeCarte());

        ((PosteBrut) postes.get(1)).close();
        assertTrue(recoit(0).joueurs().get(1).aQuitte());
        EtatVisible koffi = recoit(2);
        assertTrue(koffi.aMonTour());
        assertFalse(koffi.deuxiemeCarte(), "le suivant a droit à ses deux cartes");
    }

    @Test void unDepartPendantLeChoixDesTicketsNeBloquePasLaPartie() throws Exception {
        lancer(3, false);
        for (int joueur : new int[]{0, 2}) {
            jouer(joueur, jouerDAvance().get(joueur).action());
            tousRecoivent();
        }
        jouer(1, ActionsJoueur::quitter);
        assertTrue(recoit(0).aMonTour());
        assertEquals(EtatPartie.EN_COURS, recoit(2).etat());
    }

    /** Sa main disparaît, mais la partie est dans son programme : il continue de la suivre. */
    @Test void lHotePeutQuitterLaPartieSansLArreter() throws Exception {
        lancer(3, false);
        choisirLesTickets();
        jouer(0, ActionsJoueur::prendreCarteCachee);
        tousRecoivent();
        jouer(0, ActionsJoueur::prendreCarteCachee);
        tousRecoivent();
        jouer(0, ActionsJoueur::quitter);   // au tour de Jolie
        List<EtatVisible> etats = tousRecoivent();
        assertNull(etats.get(0).moi());
        assertEquals(List.of(), etats.get(0).main());
        assertTrue(etats.get(1).joueurs().get(0).aQuitte());
        assertTrue(etats.get(1).aMonTour());

        jouer(1, ActionsJoueur::prendreCarteCachee);
        assertEquals(etats.get(1).main().size() + 1, tousRecoivent().get(1).main().size());
    }

    /** L'hôte n'attend pas : il quitte la partie, ce qui la termine, et ferme la salle dans le même geste. L'autre garde son classement à l'écran. */
    @Test void leClassementPartAvantQueLHoteCoupeLesLiaisons() throws Exception {
        lancer(2, false);
        SwingUtilities.invokeLater(() -> {
            actions.get(0).quitter();
            ((Hote) ouverts.get(0)).close();
        });
        assertEquals(EtatPartie.TERMINEE, recoit(1).etat());
        assertNull(postes.get(1).recus.poll(200, TimeUnit.MILLISECONDS), "la liaison coupée ne le regarde plus");
    }

    @Test void toutCeQuiAttendPartAvantLaCoupure() throws Exception {
        try (ServerSocket accueil = new ServerSocket(0, 1, ICI); Socket lecteur = new Socket(ICI, accueil.getLocalPort());
             BufferedReader entree = new BufferedReader(new InputStreamReader(lecteur.getInputStream(), StandardCharsets.UTF_8))) {
            Liaison liaison = new Liaison(accueil.accept());
            for (int i = 0; i < 500; i++) liaison.envoyer(new Liaison.Reponse("refus", null, "Route refusée"));
            liaison.close();
            assertEquals(500, entree.lines().count());
        }
    }

    @Test void leDernierJoueurPresentGagne() throws Exception {
        lancer(3, false);
        choisirLesTickets();
        jouer(2, ActionsJoueur::quitter);
        assertEquals("", postes.get(2).suivant());
        recoit(0);
        recoit(1);
        jouer(0, ActionsJoueur::quitter);
        for (int joueur : new int[]{0, 1}) {
            EtatVisible fin = recoit(joueur);
            assertEquals(EtatPartie.TERMINEE, fin.etat());
            assertEquals("Jolie", fin.joueurs().get(0).pseudo());
        }
        personneNeRecoitRien();
    }
}
