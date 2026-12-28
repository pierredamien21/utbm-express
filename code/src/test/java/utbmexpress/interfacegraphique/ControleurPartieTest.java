package utbmexpress.interfacegraphique;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import utbmexpress.modele.ActionRefuseeException;
import utbmexpress.modele.ActionsJoueur;
import utbmexpress.modele.CarteLigne;
import utbmexpress.modele.Couleur;
import utbmexpress.modele.EtatPartie;
import utbmexpress.modele.Joueur;
import utbmexpress.modele.Main;
import utbmexpress.modele.Route;

/** Ce que le joueur obtient en cliquant sur l'écran de partie. */
class ControleurPartieTest {
    private static final String A_VOUS = "À vous de jouer | Prenez deux cartes Ligne, une route ou des tickets mission.";
    /** Swing affiche les erreurs de son fil sans arrêter le test. */
    private volatile Throwable erreurDAffichage;

    private EcranAuxClics jeu;

    @BeforeEach void surveillerLAffichage() {
        Thread.setDefaultUncaughtExceptionHandler((fil, erreur) -> erreurDAffichage = erreur);
    }

    @AfterEach void aucuneErreurDAffichage() {
        Thread.setDefaultUncaughtExceptionHandler(null);
        assertNull(erreurDAffichage);
    }

    /** Une partie de Jolie et Koffi, avant leur choix de tickets. */
    private void lancer() throws ActionRefuseeException {
        jeu = new EcranAuxClics(7, "Jolie", "Koffi");
    }

    /** Jolie, qui commence, voit sa main ; les deux joueurs ont trois tickets. */
    private void jouer() throws ActionRefuseeException {
        if (jeu == null) lancer();
        jeu.choisirLesTickets().ouvrir(0).cliquerBouton("Voir ma main");
    }

    private Joueur joueur(int i) {
        return jeu.partie.getJoueurs().get(i);
    }

    private Route route(Couleur couleur, int longueur) {
        return jeu.plateau.getRoutes().stream().filter(route -> route.getCouleur() == couleur && route.getLongueur() == longueur).findFirst().orElseThrow();
    }

    private static String nom(Route route) {
        return route.getDepart().getNom() + " – " + route.getArrivee().getNom();
    }

    // ------------------------------------------------------------------ les tickets de départ

    @Test void chacunChoisitSesTicketsAvantLePremierTour() throws ActionRefuseeException {
        lancer();
        jeu.ouvrir(0);
        assertEquals("Au tour de Jolie", jeu.annonce());
        assertTrue(jeu.rienDePrive());

        jeu.cliquerBouton("Voir ma main");
        assertEquals("Vos tickets mission | Gardez-en au moins deux.", jeu.invite());
        jeu.cliquerTicketPropose(0);
        jeu.cliquerTicketPropose(2);
        jeu.cliquerBouton("Garder 2 tickets");
        assertEquals(2, joueur(0).getMain().getTickets().size());
        assertEquals("Au tour de Koffi", jeu.annonce());

        jeu.cliquerBouton("Voir ma main");
        for (int i = 0; i < 3; i++) jeu.cliquerTicketPropose(i);
        jeu.cliquerBouton("Garder 3 tickets");
        assertEquals(3, joueur(1).getMain().getTickets().size());
        assertEquals(EtatPartie.EN_COURS, jeu.partie.getEtat());
        assertEquals("Au tour de Jolie", jeu.annonce());
        jeu.cliquerBouton("Voir ma main");
        assertEquals(A_VOUS, jeu.invite());
    }

    @Test void unTicketDeDepartNeSuffitPas() throws ActionRefuseeException {
        lancer();
        jeu.ouvrir(0).cliquerBouton("Voir ma main");
        jeu.assertRefus("Garder au moins 2 tickets", () -> jeu.cliquerBouton("Garder ces tickets"));
        jeu.cliquerTicketPropose(1);
        jeu.assertRefus("Garder au moins 2 tickets", () -> jeu.cliquerBouton("Garder 1 ticket"));

        jeu.cliquerTicketPropose(1);
        assertEquals(List.of("Garder ces tickets", "Quitter la partie"), jeu.boutons(), "un second clic rend le ticket");
        assertEquals("", jeu.refus(), "le geste suivant efface le refus");
    }

    /** Un joueur qui renonce à partir retrouve les tickets qu'il avait cochés. */
    @Test void onPeutQuitterPendantLeChoixDesTickets() throws ActionRefuseeException {
        jeu = new EcranAuxClics(7, "Jolie", "Koffi", "Mafor");
        jeu.ouvrir(0).cliquerBouton("Voir ma main");
        jeu.cliquerTicketPropose(1);
        jeu.cliquerBouton("Quitter la partie");
        jeu.cliquerBouton("Continuer à jouer");
        assertEquals(List.of("Garder 1 ticket", "Quitter la partie"), jeu.boutons());

        jeu.cliquerBouton("Quitter la partie");
        jeu.cliquerBouton("Quitter");
        assertTrue(joueur(0).aQuitte());
        assertEquals("Au tour de Koffi | Jolie a quitté la partie.", jeu.annonce());
    }

    @Test void avantLePremierTourRienDAutreNEstPossible() throws ActionRefuseeException {
        lancer();
        jeu.ouvrir(0).cliquerBouton("Voir ma main");
        String raison = "Les tickets de départ ne sont pas encore tous choisis";
        jeu.assertRefus(raison, () -> jeu.cliquerPioche(0));
        jeu.assertRefus(raison, () -> jeu.cliquerPioche(PanneauPioches.PIOCHE));
        jeu.assertRefus(raison, () -> jeu.cliquerPioche(PanneauPioches.TICKETS));
        jeu.assertRefus(raison, () -> jeu.cliquerRoute(route(Couleur.GRIS, 1)));
    }

    // ------------------------------------------------------------------ prendre deux cartes Ligne

    @Test void deuxCartesFinissentLeTour() throws ActionRefuseeException {
        jouer();
        CarteLigne visible = jeu.partie.getCartesVisibles().stream().filter(carte -> !carte.estUnPass()).findFirst().orElseThrow();
        assertEquals(A_VOUS, jeu.invite());

        jeu.cliquerPioche(jeu.partie.getCartesVisibles().indexOf(visible));
        assertTrue(joueur(0).getMain().getCartesLigne().contains(visible));
        assertEquals("Encore une carte | Vous avez pris une carte " + Theme.nom(visible.getCouleur()) + ". | Prenez la deuxième, visible ou cachée.", jeu.invite());

        jeu.cliquerPioche(PanneauPioches.PIOCHE);
        assertEquals(6, joueur(0).getMain().getCartesLigne().size());
        assertEquals("Au tour de Koffi | Jolie a pris deux cartes Ligne.", jeu.annonce());
    }

    @Test void unDoubleClicNePrendQuUneCarte() throws ActionRefuseeException {
        jouer();
        jeu.doubleCliquerPioche(PanneauPioches.PIOCHE);
        assertEquals(5, joueur(0).getMain().getCartesLigne().size());
        assertEquals("Jolie", jeu.partie.getJoueurCourant().getPseudo());
    }

    @Test void enDeuxiemeCarteNiPassVisibleNiAutreAction() throws ActionRefuseeException {
        for (long graine = 1; jeu == null || places(true).isEmpty(); graine++) jeu = new EcranAuxClics(graine, "Jolie", "Koffi");
        jouer();
        jeu.cliquerPioche(PanneauPioches.PIOCHE);
        jeu.assertRefus("Pass visible interdit en 2e carte", () -> jeu.cliquerPioche(places(true).get(0)));
        jeu.assertRefus("Prenez d'abord votre deuxième carte", () -> jeu.cliquerPioche(PanneauPioches.TICKETS));
        jeu.assertRefus("Prenez d'abord votre deuxième carte", () -> jeu.cliquerRoute(route(Couleur.GRIS, 1)));

        jeu.cliquerPioche(places(false).get(0));
        assertEquals("", jeu.refus(), "le geste suivant efface le refus");
        assertEquals("Koffi", jeu.partie.getJoueurCourant().getPseudo());
    }

    @Test void unPassVisibleFinitLeTour() throws ActionRefuseeException {
        for (long graine = 1; jeu == null || places(true).isEmpty(); graine++) jeu = new EcranAuxClics(graine, "Jolie", "Koffi");
        jouer();
        jeu.cliquerPioche(places(true).get(0));
        assertEquals("Au tour de Koffi | Jolie a pris un Pass visible.", jeu.annonce());
    }

    /** Les places des Pass visibles, ou des autres cartes visibles. */
    private List<Integer> places(boolean pass) {
        List<CarteLigne> visibles = jeu.partie.getCartesVisibles();
        return IntStream.range(0, visibles.size()).filter(i -> visibles.get(i).estUnPass() == pass).boxed().toList();
    }

    /** En ligne, la réponse de l'hôte prend du temps : jusque-là, un second clic demanderait une seconde action. */
    @Test void tantQueLaReponseNEstPasLaLesClicsSontIgnores() throws ActionRefuseeException {
        jouer();
        List<String> demandes = new ArrayList<>();
        jeu.controleur.agirPar((ActionsJoueur) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{ActionsJoueur.class}, (hote, action, valeurs) -> {
            demandes.add(action.getName());
            return null;
        }));
        jeu.cliquerPioche(PanneauPioches.PIOCHE);
        jeu.cliquerPioche(0);
        jeu.cliquerRoute(route(Couleur.LIGNE_X, 6));
        jeu.cliquerBouton("Quitter la partie");
        assertEquals(List.of("prendreCarteCachee"), demandes);
        assertEquals(A_VOUS, jeu.invite());

        jeu.controleur.actionRefusee("Il ne reste aucune carte Ligne");
        assertEquals("Il ne reste aucune carte Ligne", jeu.refus());
        jeu.cliquerPioche(0);
        assertEquals(List.of("prendreCarteCachee", "prendreCarteVisible"), demandes);
    }

    // ------------------------------------------------------------------ prendre une route

    @Test void quandUneSeuleCouleurConvientElleEstDejaChoisie() throws ActionRefuseeException {
        lancer();
        jeu.donner(0, Couleur.LIGNE_X, Couleur.LIGNE_X, Couleur.LIGNE_X, Couleur.LIGNE_X, Couleur.LIGNE_X, null, null, Couleur.TER);
        jouer();
        Route route = route(Couleur.LIGNE_X, 6);
        jeu.cliquerRoute(route);
        assertEquals(nom(route) + " | 5 cartes Ligne X et 1 Pass pour 15 points", jeu.invite());
        assertEquals(List.of("Prendre la route", "Annuler"), jeu.boutons());

        jeu.cliquerBouton("Prendre la route");
        assertSame(joueur(0), route.getProprietaire());
        assertEquals(15, joueur(0).getScore());
        assertEquals(22, joueur(0).getPions());
        assertEquals(1, joueur(0).getMain().compterCartes(null));
        assertEquals("Au tour de Koffi | Jolie a pris la route " + nom(route) + ".", jeu.annonce());
    }

    @Test void uneRouteGriseSePaieAvecLaPileCliquee() throws ActionRefuseeException {
        lancer();
        jeu.donner(0, Couleur.OPTYMO_1, Couleur.OPTYMO_1, Couleur.TER, Couleur.TER, null);
        jouer();
        Route route = route(Couleur.GRIS, 2);
        assertFalse(jeu.estCliquable(Couleur.TER), "les piles ne servent qu'à payer");
        jeu.cliquerRoute(route);
        assertTrue(jeu.estCliquable(Couleur.TER));
        assertEquals(nom(route) + " | Choisissez une pile de votre main : il faut 2 cartes.", jeu.invite());
        assertEquals(List.of("Annuler"), jeu.boutons());

        jeu.cliquerPile(Couleur.OPTYMO_1);
        jeu.cliquerPile(Couleur.TER);
        assertEquals(nom(route) + " | 2 cartes TER pour 2 points", jeu.invite());
        jeu.cliquerPile(null);
        assertEquals(nom(route) + " | 1 carte TER et 1 Pass pour 2 points", jeu.invite());

        jeu.cliquerBouton("Prendre la route");
        assertSame(joueur(0), route.getProprietaire());
        Main main = joueur(0).getMain();
        assertEquals(List.of(2, 1, 0), List.of(main.compterCartes(Couleur.OPTYMO_1), main.compterCartes(Couleur.TER), main.compterCartes(null)));
    }

    @Test void onPeutChangerDeRouteOuRenoncerAvantDePayer() throws ActionRefuseeException {
        lancer();
        jeu.donner(0, Couleur.TER, Couleur.TER);
        jouer();
        String avant = jeu.photo();
        jeu.cliquerRoute(route(Couleur.GRIS, 1));
        assertEquals(nom(route(Couleur.GRIS, 1)) + " | 1 carte TER pour 1 point", jeu.invite());
        jeu.cliquerRoute(route(Couleur.GRIS, 2));
        assertEquals(A_VOUS, jeu.invite(), "on ne voyait que la première : un clic ailleurs y renonce");
        jeu.cliquerRoute(route(Couleur.GRIS, 2));
        assertEquals(nom(route(Couleur.GRIS, 2)) + " | 2 cartes TER pour 2 points", jeu.invite());
        jeu.cliquerBouton("Annuler");
        assertEquals(A_VOUS, jeu.invite());
        assertEquals(List.of("Quitter la partie"), jeu.boutons());
        assertEquals(avant, jeu.photo());
    }

    @Test void uneRouteQueLeJoueurNePeutPasPayerEstRefusee() throws ActionRefuseeException {
        lancer();
        jeu.donner(0, Couleur.LIGNE_X, null);
        jouer();
        jeu.assertRefus("Route refusée : il faut une carte de sa couleur ou un Pass par case", () -> jeu.cliquerRoute(route(Couleur.LIGNE_X, 6)));
        jeu.assertRefus("Route refusée : il faut une carte d'une même couleur ou un Pass par case", () -> jeu.cliquerRoute(route(Couleur.GRIS, 3)));
    }

    @Test void ilFautAssezDePions() throws ActionRefuseeException {
        lancer();
        jeu.donner(0, Couleur.TER, Couleur.TER, Couleur.TER);
        joueur(0).retirerPions(26);
        jouer();
        jeu.assertRefus("Route refusée : pas assez de pions", () -> jeu.cliquerRoute(route(Couleur.GRIS, 3)));
    }

    @Test void uneRoutePriseOuSonAutreVoieSontRefusees() throws ActionRefuseeException {
        lancer();
        Couleur[] pass = new Couleur[8];
        jeu.donner(0, pass).donner(1, pass).choisirLesTickets();
        List<Route> voies = jeu.plateau.getRoutes().stream().filter(voie -> voie.touche(route(Couleur.THNS_1, 2).getDepart()) && voie.touche(route(Couleur.THNS_1, 2).getArrivee())).toList();
        assertEquals(2, voies.size());
        jeu.partie.prendreRoute(voies.get(0), joueur(0).getMain().getCartesLigne().subList(0, 2));

        jeu.ouvrir(0).cliquerBouton("Voir ma main");
        jeu.assertRefus("Route refusée : elle est déjà prise", () -> jeu.cliquerRoute(voies.get(0)));
        jeu.assertRefus("Route refusée : à 2 ou 3 joueurs, une seule des deux voies peut être prise", () -> jeu.cliquerRoute(voies.get(1)));

        jeu.cliquerPioche(PanneauPioches.PIOCHE);
        jeu.cliquerPioche(PanneauPioches.PIOCHE);
        jeu.cliquerBouton("Voir ma main");
        jeu.assertRefus("Route refusée : vous avez déjà l'autre voie", () -> jeu.cliquerRoute(voies.get(1)));
    }

    // ------------------------------------------------------------------ prendre des tickets mission

    @Test void onConfirmeAvantDePiocherPuisOnGardeAuMoinsUnTicket() throws ActionRefuseeException {
        jouer();
        String avant = jeu.photo();
        jeu.cliquerPioche(PanneauPioches.TICKETS);
        assertEquals(List.of("Piocher des tickets", "Annuler"), jeu.boutons());
        jeu.cliquerBouton("Annuler");
        assertEquals(avant, jeu.photo(), "rien n'est pioché avant la confirmation");

        jeu.cliquerPioche(PanneauPioches.TICKETS);
        jeu.cliquerBouton("Piocher des tickets");
        assertEquals("Vos tickets mission | Gardez-en au moins un.", jeu.invite());
        jeu.assertRefus("Garder au moins 1 ticket", () -> jeu.cliquerBouton("Garder ces tickets"));
        jeu.assertRefus("Choisissez d'abord vos tickets mission", () -> jeu.cliquerPioche(0));
        jeu.assertRefus("Choisissez d'abord vos tickets mission", () -> jeu.cliquerPioche(PanneauPioches.TICKETS));
        jeu.assertRefus("Choisissez d'abord vos tickets mission", () -> jeu.cliquerRoute(route(Couleur.GRIS, 1)));

        jeu.cliquerTicketPropose(1);
        jeu.cliquerBouton("Garder 1 ticket");
        assertEquals(4, joueur(0).getMain().getTickets().size());
        assertEquals("Au tour de Koffi | Jolie a pris des tickets mission.", jeu.annonce());
    }

    @Test void quandIlNResteAucunTicketLaPiocheLeDit() throws ActionRefuseeException {
        lancer();
        jeu.choisirLesTickets();
        for (int i = 0; i < 8; i++) {
            jeu.partie.piocherTickets();
            jeu.partie.validerTickets(jeu.partie.getJoueurCourant().getTicketsProposes());
        }
        jeu.ouvrir(0).cliquerBouton("Voir ma main");
        jeu.cliquerPioche(PanneauPioches.TICKETS);
        jeu.assertRefus("Il ne reste aucun ticket mission", () -> jeu.cliquerBouton("Piocher des tickets"));
    }

    // ------------------------------------------------------------------ entre deux tours, sur un seul poste

    @Test void entreDeuxToursPersonneNeVoitLaMainDUnAutre() throws ActionRefuseeException {
        jouer();
        jeu.cliquerPioche(PanneauPioches.PIOCHE);
        jeu.cliquerPioche(PanneauPioches.PIOCHE);
        assertTrue(jeu.rienDePrive());
        assertEquals("", jeu.invite());

        String avant = jeu.photo();
        jeu.cliquerPioche(0);
        jeu.cliquerPioche(PanneauPioches.TICKETS);
        jeu.cliquerRoute(route(Couleur.GRIS, 1));
        assertEquals(avant, jeu.photo(), "Koffi n'a pas encore demandé sa main");
        assertEquals("", jeu.refus());
        assertEquals(List.of("Voir ma main"), jeu.boutons());
    }

    @Test void leJoueurVoitSaDeuxiemeCarteAvantDeLaisserLaPlace() throws Exception {
        lancer();
        jeu.choisirLesTickets();
        SwingUtilities.invokeAndWait(() -> {
            jeu.ouvrir(200).cliquerBouton("Voir ma main");
            jeu.cliquerPioche(PanneauPioches.PIOCHE);
            jeu.cliquerPioche(PanneauPioches.PIOCHE);
            assertNull(jeu.annonce(), "sa main reste visible");
            assertTrue(jeu.invite().startsWith("Au tour de Koffi | Vous avez pris "), jeu.invite());
            assertEquals(List.of(), jeu.boutons());

            String avant = jeu.photo();
            jeu.cliquerPioche(0);
            jeu.cliquerPioche(PanneauPioches.TICKETS);
            assertEquals(avant, jeu.photo(), "un clic de trop jouerait pour Koffi");
        });
        String[] annonce = new String[1];
        for (int essais = 0; essais < 100 && annonce[0] == null; essais++) {
            Thread.sleep(20);
            SwingUtilities.invokeAndWait(() -> annonce[0] = jeu.annonce());
        }
        assertEquals("Au tour de Koffi | Jolie a pris deux cartes Ligne.", annonce[0]);
    }

    // ------------------------------------------------------------------ le clavier

    @Test void entreeAppuieSurLeBoutonBlancEtEchapSurLAutre() throws ActionRefuseeException {
        lancer();
        jeu.choisirLesTickets().ouvrir(0);
        jeu.appuyer("ENTER");
        assertEquals(A_VOUS, jeu.invite());

        jeu.cliquerPioche(PanneauPioches.TICKETS);
        jeu.appuyer("ESCAPE");
        assertEquals(A_VOUS, jeu.invite());
        jeu.appuyer("ENTER");
        assertEquals(A_VOUS, jeu.invite(), "sans bouton blanc, Entrée ne fait rien");

        jeu.cliquerPioche(PanneauPioches.TICKETS);
        jeu.appuyer("ENTER");
        assertEquals("Vos tickets mission | Gardez-en au moins un.", jeu.invite());
    }

    // ------------------------------------------------------------------ quitter, finir

    @Test void leDernierTourEstAnnonce() throws ActionRefuseeException {
        lancer();
        joueur(0).retirerPions(26);
        jouer();
        jeu.cliquerPioche(PanneauPioches.PIOCHE);
        jeu.cliquerPioche(PanneauPioches.PIOCHE);
        assertEquals("Au tour de Koffi | Jolie a pris deux cartes Ligne. C'est le dernier tour.", jeu.annonce());
        jeu.cliquerBouton("Voir ma main");
        assertTrue(jeu.invite().startsWith("Votre dernier tour | "), jeu.invite());
    }

    @Test void quitterSeConfirme() throws ActionRefuseeException {
        jeu = new EcranAuxClics(7, "Jolie", "Koffi", "Mafor");
        jouer();
        jeu.cliquerBouton("Quitter la partie");
        jeu.cliquerBouton("Continuer à jouer");
        assertEquals(A_VOUS, jeu.invite());
        assertFalse(joueur(0).aQuitte());

        jeu.cliquerBouton("Quitter la partie");
        jeu.cliquerBouton("Quitter");
        assertTrue(joueur(0).aQuitte());
        assertEquals("Au tour de Koffi | Jolie a quitté la partie.", jeu.annonce());
        assertTrue(jeu.rienDePrive());
    }

    @Test void laPartieFinieLeClassementSOuvre() throws ActionRefuseeException {
        jouer();
        jeu.cliquerBouton("Quitter la partie");
        jeu.cliquerBouton("Quitter");
        assertEquals(EtatPartie.TERMINEE, jeu.partie.getEtat());
        PanneauClassement classement = (PanneauClassement) ((EcranClassement) jeu.fenetre.ecran).getComponent(0);
        assertEquals("Koffi gagne la partie", classement.titre);
        assertNull(jeu.fenetre.question.get(), "plus rien à perdre en fermant la fenêtre");
        jeu.fenetre.cliquer("Retour à l'accueil");
        assertInstanceOf(EcranAccueil.class, jeu.fenetre.ecran);
    }

    /** La dernière route est posée, mais le décompte n'a pas commencé : les scores ne comptent que les routes, et plus rien ne se clique. */
    @Test void leDernierGesteResteUnInstantALEcran() throws Exception {
        finirParUneRoute();
        SwingUtilities.invokeAndWait(() -> {
            assertSame(jeu.ecran, jeu.fenetre.ecran);
            assertEquals("Partie terminée | Vous avez pris la route " + nom(route(Couleur.GRIS, 1)) + ".", jeu.invite());
            assertEquals(List.of("Jolie 1", "Koffi 0"), jeu.scores());
            assertEquals(List.of(), jeu.boutons());
            jeu.cliquerPioche(0);
            assertEquals("", jeu.refus());
        });
        for (int essais = 0; essais < 100 && jeu.fenetre.ecran == jeu.ecran; essais++) Thread.sleep(20);
        SwingUtilities.invokeAndWait(() -> assertInstanceOf(EcranClassement.class, jeu.fenetre.ecran));
    }

    /** Sinon, le classement rouvrirait une fenêtre que le joueur vient de fermer. */
    @Test void uneFenetreFermeeNeMontrePasLeClassement() throws Exception {
        finirParUneRoute();
        SwingUtilities.invokeAndWait(jeu.fenetre.fermeture);
        Thread.sleep(400);
        SwingUtilities.invokeAndWait(() -> assertSame(jeu.ecran, jeu.fenetre.ecran));
    }

    /** Jolie joue le dernier tour de la partie : elle prend une route d'une case. */
    private void finirParUneRoute() throws Exception {
        lancer();
        joueur(0).retirerPions(26);
        jeu.choisirLesTickets();
        for (int i = 0; i < 4; i++) jeu.partie.prendreCarteCachee();
        jeu.donner(0, Couleur.TER);
        SwingUtilities.invokeAndWait(() -> {
            jeu.ouvrir(200).cliquerBouton("Voir ma main");
            jeu.cliquerRoute(route(Couleur.GRIS, 1));
            jeu.cliquerPile(Couleur.TER);
            jeu.cliquerBouton("Prendre la route");
        });
        assertEquals(EtatPartie.TERMINEE, jeu.partie.getEtat());
    }
}
