package utbmexpress.interfacegraphique;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Component;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import utbmexpress.modele.ActionRefuseeException;
import utbmexpress.modele.Couleur;
import utbmexpress.modele.Route;

/** Ce qui bouge dans l'écran de partie, et ce qui s'y éclaire sous la souris. */
@ExtendWith(FilDAffichage.class)
class MouvementsTest {
    /** Jolie joue ; les mouvements durent leur temps normal, ou pas du tout. */
    private static EcranAuxClics jeu(boolean mouvements) {
        try {
            EcranAuxClics jeu = new EcranAuxClics(7, "Jolie", "Koffi").choisirLesTickets().donner(0, Couleur.TER, Couleur.TER, null).ouvrir(mouvements ? 60_000 : 0);
            jeu.cliquerBouton("Voir ma main");
            return jeu;
        } catch (ActionRefuseeException e) {
            throw new AssertionError(e);
        }
    }

    // ------------------------------------------------------------------ les cartes

    @Test void laCartePrisePartDeSaPlaceEtArriveSurSaPile() {
        for (int element : new int[]{0, 3, PanneauPioches.PIOCHE}) {
            EcranAuxClics jeu = jeu(true);
            jeu.cliquerPioche(element);
            CarteEnVol carte = jeu.composant(CarteEnVol.class, 0);
            PanneauPioches pioches = jeu.composant(PanneauPioches.class, 0);
            assertTrue(carte.isVisible());
            Rectangle2D place = PanneauPioches.place(element);
            assertTrue(centre(carte).distance(dansLEcran(pioches, place.getCenterX(), place.getCenterY())) < 5, "au départ de " + element);

            Couleur prise = jeu.courant().getMain().getCartesLigne().get(3).getCouleur();
            carte.avancer(1);
            PanneauMain main = jeu.composant(PanneauMain.class, 0);
            Point2D pile = main.repere(jeu.piles().indexOf(prise)).transform(new Point2D.Double(0, 57), null);
            assertTrue(centre(carte).distance(dansLEcran(main, pile.getX(), pile.getY())) < 6, "à l'arrivée");
        }
    }

    @Test void laPileNeCompteLaCarteQuASonArrivee() {
        EcranAuxClics avec = jeu(true), sans = jeu(false);
        for (EcranAuxClics jeu : List.of(avec, sans)) jeu.cliquerPioche(PanneauPioches.PIOCHE);
        assertFalse(Arrays.equals(dessin(sans.composant(PanneauMain.class, 0)), dessin(avec.composant(PanneauMain.class, 0))));
        avec.ecran.animation.finir();
        assertFalse(avec.composant(CarteEnVol.class, 0).isVisible());
        assertArrayEquals(dessin(sans.ecran), dessin(avec.ecran));
    }

    /** Chez Jolie, la carte que prend Koffi va jusqu'à l'arrêt de Koffi, le deuxième à gauche ; tirée de la pioche, elle ne montre que son dos. */
    @Test void laCartePriseParUnAutreGlisseJusquALui() throws ActionRefuseeException {
        for (boolean cachee : new boolean[]{false, true}) {
            EcranAuxClics jeu = new EcranAuxClics(7, "Jolie", "Koffi").choisirLesTickets().ouvrirPour(0, 60_000);
            for (int i = 0; i < 2; i++) jeu.cliquerPioche(PanneauPioches.PIOCHE);
            int element = cachee ? PanneauPioches.PIOCHE : 0;
            while (!cachee && jeu.partie.getCartesVisibles().get(element).getCouleur() == Couleur.TER) element++;   // la seule carte sombre
            if (cachee) jeu.partie.prendreCarteCachee();
            else jeu.partie.prendreCarteVisible(element);
            jeu.informer();
            CarteEnVol carte = jeu.composant(CarteEnVol.class, 0);
            assertTrue(carte.isVisible());
            Rectangle2D place = PanneauPioches.place(element);
            assertTrue(centre(carte).distance(dansLEcran(jeu.composant(PanneauPioches.class, 0), place.getCenterX(), place.getCenterY())) < 5, "au départ de " + element);

            carte.avancer(1);
            assertTrue(centre(carte).distance(dansLEcran(jeu.composant(PanneauJoueurs.class, 0), 40, 145)) < 5, "à l'arrivée");
            long sombres = Arrays.stream(dessin(carte)).mapToObj(Color::new).filter(c -> Math.max(c.getRed(), Math.max(c.getGreen(), c.getBlue())) < 80).count();
            assertEquals(cachee, sombres > carte.getWidth() * carte.getHeight() / 2, "le dos des cartes est sombre");
            jeu.ecran.animation.finir();
            assertFalse(carte.isVisible());
        }
    }

    /** Koffi commence à payer une route sans attendre que la carte de Jolie arrive : sa propre main reste entière. */
    @Test void laMainResteEntierePendantQueLaCarteDUnAutreGlisse() throws ActionRefuseeException {
        List<int[]> mains = new ArrayList<>();
        for (int duree : new int[]{0, 60_000}) {
            EcranAuxClics jeu = new EcranAuxClics(7, "Jolie", "Koffi").choisirLesTickets().donner(1, Couleur.TER, Couleur.TER).ouvrirPour(1, duree);
            for (int i = 0; i < 2; i++) {
                jeu.partie.prendreCarteCachee();
                jeu.informer();
            }
            jeu.cliquerRoute(jeu.plateau.getRoutes().stream().filter(r -> r.getCouleur() == Couleur.GRIS && r.getLongueur() == 2).findFirst().orElseThrow());
            assertEquals(duree > 0, jeu.composant(CarteEnVol.class, 0).isVisible(), "la carte de Jolie est en chemin");
            mains.add(dessin(jeu.composant(PanneauMain.class, 0)));
        }
        assertArrayEquals(mains.get(0), mains.get(1));
    }

    /** Un joueur rapide prend sa deuxième carte sans attendre l'arrivée de la première. */
    @Test void leGesteSuivantTermineLeMouvement() {
        EcranAuxClics jeu = jeu(true);
        for (int i = 0; i < 2; i++) jeu.cliquerPioche(PanneauPioches.PIOCHE);
        assertEquals(5, jeu.partie.getJoueurs().get(0).getMain().getCartesLigne().size());
        assertTrue(jeu.composant(CarteEnVol.class, 0).isVisible(), "la deuxième carte est en chemin");
    }

    // ------------------------------------------------------------------ les routes

    @Test void laRoutePriseSAnimeEtLeScoreAGaucheSuitLeJeton() {
        EcranAuxClics jeu = jeu(true);
        PanneauJoueurs joueurs = jeu.composant(PanneauJoueurs.class, 0);
        prendreUneRoute(jeu);
        assertEquals("0 point", joueurs.score(joueurs.etat.joueurs().get(0)));
        jeu.ecran.animation.finir();
        assertEquals("4 points", joueurs.score(joueurs.etat.joueurs().get(0)));
    }

    /** Le clic sur une route fait plonger la vue ; « Annuler », ou un clic à côté, la fait revenir et l'écran est alors comme avant. */
    @Test void laVuePlongeVersLaRouteChoisieEtEnRevient() {
        for (boolean aCote : new boolean[]{false, true}) {
            EcranAuxClics jeu = jeu(true);
            PanneauPlateau plateau = jeu.composant(PanneauPlateau.class, 0);
            int[] avant = dessin(jeu.ecran);
            jeu.cliquerRoute(routeGrise(jeu, 3));
            assertEquals(0, plateau.approche(), "elle part de tout le plateau");
            jeu.ecran.plongee.finir();
            assertEquals(1, plateau.approche());
            jeu.cliquerPile(Couleur.TER);
            assertEquals(1, plateau.approche(), "le choix des cartes ne la fait pas bouger");

            if (aCote) jeu.cliquer(plateau.getX() + 40, plateau.getY() + plateau.getHeight() - 40, 1);
            else jeu.cliquerBouton("Annuler");
            assertEquals(1, plateau.approche(), "elle repart de la route");
            jeu.ecran.plongee.finir();
            assertArrayEquals(avant, dessin(jeu.ecran));
        }
    }

    /** Même si le joueur va plus vite que la vue, elle finit toujours par revenir à tout le plateau. */
    @Test void laVueNeRestePasSurUneRoutePrise() {
        int[] attendu = null;
        for (int cas = 0; cas < 4; cas++) {
            EcranAuxClics jeu = jeu(cas > 0);
            jeu.cliquerRoute(routeGrise(jeu, 3));
            if (cas == 1) jeu.ecran.plongee.finir();
            jeu.cliquerPile(Couleur.TER);
            jeu.appuyer("ENTER");
            if (cas == 2) jeu.ecran.plongee.finir();
            jeu.ecran.animation.finir();
            jeu.ecran.plongee.finir();
            int[] plateau = dessin(jeu.composant(PanneauPlateau.class, 0));
            if (attendu == null) attendu = plateau;
            assertArrayEquals(attendu, plateau, "cas " + cas);
        }
    }

    /** Il a changé d'avis : pendant que la carte vole vers sa main, la vue revient. */
    @Test void prendreUneCarteAuLieuDePayerFaitRevenirLaVue() {
        EcranAuxClics jeu = jeu(true);
        PanneauPlateau plateau = jeu.composant(PanneauPlateau.class, 0);
        jeu.cliquerRoute(routeGrise(jeu, 3));
        jeu.ecran.plongee.finir();
        jeu.cliquerPioche(PanneauPioches.PIOCHE);
        assertTrue(jeu.composant(CarteEnVol.class, 0).isVisible());
        jeu.ecran.plongee.finir();
        assertEquals(0, plateau.approche());
    }

    /** En ligne, la vue de chacun ne suit que ses propres gestes : la route d'un autre se prend sur le plateau entier, et son départ ne dérange pas celui qui paie. */
    @Test void laVueNeSuitQueLesGestesDeSonJoueur() throws ActionRefuseeException {
        EcranAuxClics jeu = new EcranAuxClics(7, "Jolie", "Koffi", "Mafor").choisirLesTickets().donner(0, Couleur.TER).donner(1, Couleur.TER).ouvrirPour(1, 60_000);
        PanneauPlateau plateau = jeu.composant(PanneauPlateau.class, 0);
        jeu.partie.prendreRoute(routeGrise(jeu, 1), jeu.courant().getMain().getCartesLigne());
        jeu.informer();
        assertEquals(routeGrise(jeu, 1), plateau.nouvelleRoute());
        plateau.poser(.5);
        assertEquals(0, plateau.approche());

        jeu.cliquerRoute(jeu.plateau.getRoutes().stream().filter(r -> r.getCouleur() == Couleur.GRIS && r.getLongueur() == 1 && r.estLibre()).findFirst().orElseThrow());
        jeu.ecran.plongee.finir();
        jeu.ecran.animation.finir();
        jeu.ecran.plongee.finir();
        assertEquals(1, plateau.approche(), "les pions de Jolie arrivent sans déplacer la vue");
        jeu.partie.retirerJoueur(jeu.partie.getJoueurs().get(2));
        jeu.informer();
        assertEquals(1, plateau.approche());
        jeu.ecran.plongee.finir();
        assertEquals(1, plateau.approche());
    }

    /** Le joueur suivant agit pendant que mes pions arrivent : ils sont aussitôt tous là, mais ma vue ne saute pas, elle revient. */
    @Test void leGesteDUnAutreNeFaitPasSauterLaVue() throws ActionRefuseeException {
        EcranAuxClics jeu = new EcranAuxClics(7, "Jolie", "Koffi").choisirLesTickets().donner(0, Couleur.TER, Couleur.TER, null).ouvrirPour(0, 60_000);
        PanneauPlateau plateau = jeu.composant(PanneauPlateau.class, 0);
        prendreUneRoute(jeu);
        jeu.ecran.plongee.finir();
        jeu.partie.prendreCarteCachee();
        jeu.informer();
        assertNull(plateau.nouvelleRoute());
        assertEquals(1, plateau.approche());
        jeu.ecran.plongee.finir();
        assertEquals(0, plateau.approche());
    }

    /** Le classement reprend le plateau : un mouvement encore en cours y dessinerait une route qui n'est plus nouvelle, ou une autre vue. */
    @Test void lePlateauNEstCedeQuImmobile() {
        for (boolean prise : new boolean[]{true, false}) {
            EcranAuxClics jeu = jeu(true);
            if (prise) {
                prendreUneRoute(jeu);
            } else {
                jeu.cliquerRoute(routeGrise(jeu, 3));
                jeu.ecran.plongee.finir();
                jeu.cliquerBouton("Annuler");
            }
            PanneauPlateau plateau = jeu.ecran.cederLePlateau();
            assertEquals(0, plateau.approche());
            plateau.afficher(jeu.composant(PanneauJoueurs.class, 0).etat);
            int[] immobile = dessin(plateau);
            jeu.ecran.animation.finir();
            jeu.ecran.plongee.finir();
            assertArrayEquals(immobile, dessin(plateau));
        }
    }

    private static void prendreUneRoute(EcranAuxClics jeu) {
        jeu.cliquerRoute(routeGrise(jeu, 3));
        jeu.cliquerPile(Couleur.TER);
        jeu.cliquerBouton("Prendre la route");
    }

    private static Route routeGrise(EcranAuxClics jeu, int longueur) {
        return jeu.plateau.getRoutes().stream().filter(route -> route.getCouleur() == Couleur.GRIS && route.getLongueur() == longueur).findFirst().orElseThrow();
    }

    // ------------------------------------------------------------------ les aides

    @Test void leTicketCliqueResteEntoureSurLePlateau() {
        EcranAuxClics jeu = jeu(false);
        PanneauPlateau plateau = jeu.composant(PanneauPlateau.class, 0);
        PanneauTickets tickets = jeu.composant(PanneauTickets.class, 1);
        int[] avant = dessin(plateau);
        Rectangle2D place = tickets.place(1);
        Point2D ticket = dansLEcran(tickets, place.getCenterX(), place.getCenterY());

        survoler(tickets, place.getCenterX(), place.getCenterY());
        int[] entoure = dessin(plateau);
        assertFalse(Arrays.equals(avant, entoure), "sous la souris");
        sortir(tickets);
        assertArrayEquals(avant, dessin(plateau));

        jeu.cliquer((int) ticket.getX(), (int) ticket.getY(), 1);
        sortir(tickets);
        assertArrayEquals(entoure, dessin(plateau), "la souris est partie, les cercles restent");
        jeu.cliquerPioche(PanneauPioches.PIOCHE);
        jeu.cliquerPioche(PanneauPioches.PIOCHE);
        assertEquals("Au tour de Koffi | Jolie a pris deux cartes Ligne.", jeu.annonce());
        EcranAuxClics temoin = jeu(false);
        temoin.cliquerPioche(PanneauPioches.PIOCHE);
        temoin.cliquerPioche(PanneauPioches.PIOCHE);
        assertArrayEquals(dessin(temoin.ecran), dessin(jeu.ecran), "Koffi ne voit rien du ticket de Jolie");
    }

    /** Avant de garder un ticket, le joueur regarde où il mène. */
    @Test void unTicketProposeEntoureAussiSesDeuxLieux() throws ActionRefuseeException {
        EcranAuxClics jeu = new EcranAuxClics(7, "Jolie", "Koffi").ouvrir(0);
        jeu.cliquerBouton("Voir ma main");
        PanneauTickets proposes = jeu.composant(PanneauTickets.class, 0);
        for (int i : new int[] {0, 2}) {
            survoler(proposes, proposes.place(i).getCenterX(), proposes.place(i).getCenterY());
            assertEquals(proposes.tickets.get(i), jeu.composant(PanneauPlateau.class, 0).ticket);
        }
        sortir(proposes);
        assertNull(jeu.composant(PanneauPlateau.class, 0).ticket);
    }

    /** Une autre action peut arriver pendant que le joueur regarde un de ses tickets. */
    @Test void lesCerclesRestentTantQueLaSourisEstSurLeTicket() {
        EcranAuxClics jeu = jeu(false);
        PanneauTickets tickets = jeu.composant(PanneauTickets.class, 1);
        survoler(tickets, tickets.place(1).getCenterX(), tickets.place(1).getCenterY());
        jeu.cliquerPioche(PanneauPioches.PIOCHE);
        assertEquals(tickets.tickets.get(1), jeu.composant(PanneauPlateau.class, 0).ticket);
    }

    @Test void unDeuxiemeClicEnleveLesCercles() {
        EcranAuxClics jeu = jeu(false);
        PanneauTickets tickets = jeu.composant(PanneauTickets.class, 1);
        int[] avant = dessin(tickets);
        Point2D ticket = dansLEcran(tickets, tickets.place(2).getCenterX(), tickets.place(2).getCenterY());
        jeu.cliquer((int) ticket.getX(), (int) ticket.getY(), 1);
        assertFalse(Arrays.equals(avant, dessin(tickets)), "dans la liste aussi, on voit quel ticket est choisi");
        jeu.cliquerPioche(PanneauPioches.PIOCHE);
        assertEquals(tickets.tickets.get(2), jeu.composant(PanneauPlateau.class, 0).ticket);
        jeu.cliquer((int) ticket.getX(), (int) ticket.getY(), 1);
        EcranAuxClics temoin = jeu(false);
        temoin.cliquerPioche(PanneauPioches.PIOCHE);
        assertArrayEquals(dessin(temoin.ecran), dessin(jeu.ecran));
    }

    @Test void survolerUnJoueurFaitRessortirSonReseau() {
        EcranAuxClics jeu = jeu(false);
        PanneauPlateau plateau = jeu.composant(PanneauPlateau.class, 0);
        PanneauJoueurs joueurs = jeu.composant(PanneauJoueurs.class, 0);
        int[] avant = dessin(plateau);
        survoler(joueurs, 100, 145);
        assertEquals("Koffi", joueurs.survole().pseudo());
        assertFalse(Arrays.equals(avant, dessin(plateau)));
        survoler(joueurs, 100, 400);
        assertArrayEquals(avant, dessin(plateau), "il n'y a pas de quatrième joueur");
    }

    // ------------------------------------------------------------------ outils

    private static Point2D centre(Component c) {
        return new Point2D.Double(c.getBounds().getCenterX(), c.getBounds().getCenterY());
    }

    private static Point2D dansLEcran(PanneauDessine<?> panneau, double x, double y) {
        Point2D p = panneau.versFenetre().transform(new Point2D.Double(x, y), null);
        return new Point2D.Double(panneau.getX() + p.getX(), panneau.getY() + p.getY());
    }

    private static void survoler(PanneauDessine<?> panneau, double x, double y) {
        Point2D p = panneau.versFenetre().transform(new Point2D.Double(x, y), null);
        panneau.dispatchEvent(new MouseEvent(panneau, MouseEvent.MOUSE_MOVED, 0, 0, (int) p.getX(), (int) p.getY(), 0, false));
    }

    private static void sortir(PanneauDessine<?> panneau) {
        panneau.dispatchEvent(new MouseEvent(panneau, MouseEvent.MOUSE_EXITED, 0, 0, -1, -1, 0, false));
    }

    static int[] dessin(Component c) {
        BufferedImage vue = new BufferedImage(c.getWidth(), c.getHeight(), BufferedImage.TYPE_INT_RGB);
        c.printAll(vue.createGraphics());
        return vue.getRGB(0, 0, vue.getWidth(), vue.getHeight(), null, 0, vue.getWidth());
    }
}
