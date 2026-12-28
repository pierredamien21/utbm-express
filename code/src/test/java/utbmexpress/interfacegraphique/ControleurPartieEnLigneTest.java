package utbmexpress.interfacegraphique;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import utbmexpress.modele.ActionRefuseeException;
import utbmexpress.modele.ActionsJoueur;
import utbmexpress.modele.Couleur;
import utbmexpress.modele.EtatVisible;
import utbmexpress.modele.Joueur;
import utbmexpress.modele.Route;

/** L'écran d'un joueur qui a son propre poste : ce que font les autres y arrive à tout moment. Le réseau lui-même est dans PartieEnLigneTest. */
@ExtendWith(FilDAffichage.class)
class ControleurPartieEnLigneTest {
    private EcranAuxClics jeu;

    /** Une partie de Jolie, Koffi et Mafor, dans cet ordre, vue par l'un d'eux. */
    private void ouvrirPour(int joueur, boolean ticketsChoisis) throws ActionRefuseeException {
        jeu = new EcranAuxClics(7, "Jolie", "Koffi", "Mafor");
        if (ticketsChoisis) jeu.choisirLesTickets();
        jeu.donner(0, Couleur.TER, Couleur.TER).ouvrirPour(joueur, 0);
    }

    private Joueur joueur(int i) {
        return jeu.partie.getJoueurs().get(i);
    }

    private Route route(Couleur couleur, int longueur) {
        return jeu.plateau.getRoutes().stream().filter(route -> route.getCouleur() == couleur && route.getLongueur() == longueur).findFirst().orElseThrow();
    }

    /** Le joueur courant prend une carte cachée ; chaque carte s'annonce à tous. */
    private void jouerUneCarte() throws ActionRefuseeException {
        jeu.partie.prendreCarteCachee();
        jeu.informer();
    }

    private void jouerDeuxCartes() throws ActionRefuseeException {
        jouerUneCarte();
        jouerUneCarte();
    }

    private void partir(int joueur) {
        jeu.partie.retirerJoueur(joueur(joueur));
        jeu.informer();
    }

    // ------------------------------------------------------------------ ce que les autres viennent de faire

    @Test void chacunLitLaDerniereActionPuisJoueEnLaConnaissant() throws ActionRefuseeException {
        ouvrirPour(2, true);
        assertEquals("Au tour de Jolie", jeu.invite());
        jouerUneCarte();
        assertEquals("Au tour de Jolie", jeu.invite(), "son tour n'est pas fini");
        jouerUneCarte();
        assertEquals("Au tour de Koffi | Jolie a pris deux cartes Ligne.", jeu.invite());

        jeu.donner(1, Couleur.TER);
        Route route = route(Couleur.GRIS, 1);
        jeu.partie.prendreRoute(route, joueur(1).getMain().getCartesLigne());
        jeu.informer();
        assertEquals("À vous de jouer | Koffi a pris la route " + DerniereAction.nom(route) + ". | Prenez deux cartes Ligne, une route ou des tickets mission.", jeu.invite());
        assertEquals(Map.of(joueur(0).getCouleurPions(), "Deux cartes Ligne", joueur(1).getCouleurPions(), DerniereAction.nom(route)), jeu.composant(PanneauJoueurs.class, 0).prises);
    }

    /** Tant qu'un autre joue, rien d'autre ne lui rappelle son pseudo et sa couleur : la pastille « vous » suit le joueur de ce poste, pas le tour. */
    @ParameterizedTest(name = "joueur {0}") @ValueSource(ints = {0, 1, 2})
    void laColonneDitAuJoueurLequelIlEst(int moi) throws ActionRefuseeException {
        ouvrirPour(moi, true);
        PanneauJoueurs joueurs = jeu.composant(PanneauJoueurs.class, 0);
        int[] avec = MouvementsTest.dessin(joueurs);
        joueurs.afficher(joueurs.etat.sansMain(), null);
        int[] sans = MouvementsTest.dessin(joueurs);
        Set<Integer> marques = IntStream.range(0, avec.length).filter(i -> avec[i] != sans[i]).mapToObj(i -> (i / joueurs.getWidth() - 6) / 105).collect(Collectors.toSet());
        assertEquals(Set.of(moi), marques, "les joueurs marqués, de haut en bas");
    }

    @Test void leDernierTourSAnnonceAussiACeuxQuiAttendent() throws ActionRefuseeException {
        ouvrirPour(2, true);
        joueur(0).retirerPions(26);
        jouerDeuxCartes();
        String attente = "Au tour de Koffi | Jolie a pris deux cartes Ligne. | C'est le dernier tour.";
        assertEquals(attente, jeu.invite());
        jouerUneCarte();
        assertEquals(attente, jeu.invite(), "la première carte de Koffi n'efface pas ce que Jolie a fait");
        jouerUneCarte();
        assertTrue(jeu.invite().startsWith("Votre dernier tour | Koffi a pris deux cartes Ligne. | "), jeu.invite());
    }

    /** Lui sait laquelle : les autres lisent seulement « deux cartes Ligne ». */
    @Test void celuiQuiFinitSonTourLitLaCarteQuIlVientDeRecevoir() throws ActionRefuseeException {
        ouvrirPour(0, true);
        jouerDeuxCartes();
        Couleur recue = joueur(0).getMain().getCartesLigne().get(3).getCouleur();
        assertEquals("Au tour de Koffi | Vous avez pris une carte " + Theme.nom(recue) + ".", jeu.invite());
    }

    /** Les autres n'ont rien pu faire et Jolie rejoue : sur l'écran de l'hôte qui suit la partie, « vous » ne désigne personne. */
    @Test void lAnnonceNommeToujoursLesJoueurs() throws ActionRefuseeException {
        ouvrirPour(-1, true);
        Route route = route(Couleur.GRIS, 2);
        jeu.partie.prendreRoute(route, joueur(0).getMain().getCartesLigne());
        EtatVisible apres = EtatVisible.pour(null, jeu.partie);
        jeu.controleur.etatRecu(new EtatVisible(apres.numeroSalle(), 3, apres.etat(), apres.joueurs(), joueur(0).getCouleurPions(), false,
                apres.routesPrises(), apres.cartesVisibles(), null, List.of(), List.of(), List.of()));
        assertEquals("Au tour de Jolie | Jolie a pris la route " + DerniereAction.nom(route) + ". Aucune action possible pour Koffi et Mafor : tour passé.", jeu.annonce());
    }

    /** Avant le premier tour, l'hôte qui suit la partie lit une annonce qui ne désigne personne : elle se dessine sans bus. */
    @Test void leChoixDesTicketsSAnnonceSansJoueur() throws ActionRefuseeException {
        ouvrirPour(-1, false);
        assertEquals("Choix des tickets de départ", jeu.annonce());
        assertTrue(Arrays.stream(MouvementsTest.dessin(jeu.composant(PanneauMain.class, 0))).distinct().count() > 1, "le message est dessiné");
    }

    /** Un seul appel par tour, et un dès le choix des tickets : la partie s'est lancée seule quand la salle a été complète. */
    @Test void laFenetreAppelleLeJoueurQuandLaPartieLAttend() throws ActionRefuseeException {
        ouvrirPour(1, false);
        assertEquals(1, jeu.fenetre.signaux, "ses tickets de départ");
        jeu.choisirLesTickets().informer();
        jouerUneCarte();
        assertEquals(1, jeu.fenetre.signaux, "Jolie joue");
        jouerUneCarte();
        assertEquals(2, jeu.fenetre.signaux, "son tour arrive");
        jouerUneCarte();
        assertEquals(2, jeu.fenetre.signaux, "sa deuxième carte");
        jouerUneCarte();
        jouerDeuxCartes();
        assertEquals(2, jeu.fenetre.signaux, "les autres jouent");
        jouerDeuxCartes();
        assertEquals(3, jeu.fenetre.signaux, "son tour revient");
    }

    // ------------------------------------------------------------------ un geste commencé quand un autre agit

    @Test void lesTicketsCochesLeRestentQuandUnAutreChoisitLesSiens() throws ActionRefuseeException {
        ouvrirPour(0, false);
        jeu.cliquerTicketPropose(0);
        jeu.cliquerTicketPropose(2);
        jeu.partie.choisirTicketsDeDepart(joueur(1), joueur(1).getTicketsProposes());
        jeu.informer();
        assertEquals(List.of("Garder 2 tickets", "Quitter la partie"), jeu.boutons());
        jeu.cliquerBouton("Garder 2 tickets");
        assertEquals(2, joueur(0).getMain().getTickets().size());
    }

    @Test void laRouteEnTrainDEtrePayeeLeResteQuandUnAutrePart() throws ActionRefuseeException {
        ouvrirPour(0, true);
        Route route = route(Couleur.GRIS, 2);
        jeu.cliquerRoute(route);
        String paiement = jeu.invite();
        partir(2);
        assertEquals(paiement, jeu.invite());
        jeu.cliquerBouton("Prendre la route");
        assertSame(joueur(0), route.getProprietaire());
    }

    @Test void laQuestionPoseeAttendSaReponsePendantQueLesAutresJouent() throws ActionRefuseeException {
        ouvrirPour(2, true);
        jeu.cliquerBouton("Quitter la partie");
        jouerDeuxCartes();
        assertTrue(jeu.invite().startsWith("Quitter la partie ?"), jeu.invite());
        jeu.cliquerBouton("Continuer à jouer");
        assertTrue(jeu.invite().startsWith("Au tour de Koffi"), jeu.invite());
    }

    /** Sinon, il pourrait partir sans avoir vu que c'est à lui de jouer. */
    @Test void sonTourQuiArriveRemplaceLaQuestion() throws ActionRefuseeException {
        ouvrirPour(1, true);
        jeu.cliquerBouton("Quitter la partie");
        jouerDeuxCartes();
        assertTrue(jeu.invite().startsWith("À vous de jouer | "), jeu.invite());
        assertEquals(List.of("Quitter la partie"), jeu.boutons());
    }

    /** L'hôte n'a pas encore répondu : ce que fait un autre entre-temps n'est pas la réponse attendue. */
    @Test void seuleLaReponseALActionRendLesClics() throws ActionRefuseeException {
        ouvrirPour(0, true);
        List<String> demandes = new ArrayList<>();
        jeu.controleur.agirPar((ActionsJoueur) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{ActionsJoueur.class}, (hote, action, valeurs) -> {
            demandes.add(action.getName());
            return null;
        }));
        jeu.cliquerCarteCachee();
        partir(2);
        jeu.cliquerCarteCachee();
        assertEquals(List.of("prendreCarteCachee"), demandes);

        jeu.partie.prendreCarteCachee();
        jeu.informer();
        jeu.cliquerCarteCachee();
        assertEquals(List.of("prendreCarteCachee", "prendreCarteCachee"), demandes);
    }
}
