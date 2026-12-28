package utbmexpress.modele;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import utbmexpress.donnees.ChargeurDonnees;

/**
 * Des parties entières sur le vrai plateau, contrôlées après chaque action.
 * Pour en jouer davantage : ./mvnw test -Dtest=PartiesAutomatiquesTest -Dparties=1000
 */
class PartiesAutomatiquesTest {
    private static final int PARTIES = Integer.getInteger("parties", 10);

    private Plateau plateau;
    private Partie partie;
    /** Les deux voies de chaque route double. */
    private List<Route[]> doubles;

    private void lancer(int nbJoueurs, long graine) throws ActionRefuseeException {
        ChargeurDonnees donnees = new ChargeurDonnees();
        plateau = donnees.getPlateau();
        doubles = new ArrayList<>();
        for (Route voie1 : plateau.getRoutes())
            for (Route voie2 : plateau.getRoutes())
                if (voie1.getIdRoute() < voie2.getIdRoute() && voie1.touche(voie2.getDepart()) && voie1.touche(voie2.getArrivee())) doubles.add(new Route[]{voie1, voie2});
        partie = new Partie(plateau, donnees.getCartesLigne(), donnees.getTickets(), graine);
        partie.initialiserPartie(nbJoueurs);
        for (int i = 1; i <= nbJoueurs; i++) partie.ajouterJoueur("Joueur " + i);
    }

    private void jouerJusquAuBout(int nbJoueurs, long graine) throws ActionRefuseeException {
        lancer(nbJoueurs, graine);
        List<JoueurAutomatique> automates = new ArrayList<>();
        for (Joueur joueur : partie.getJoueurs()) automates.add(new JoueurAutomatique(partie, plateau, joueur, graine % 2 == 0));
        for (JoueurAutomatique automate : automates) automate.choisirTicketsDeDepart();
        for (int tours = 0; partie.getEtat() != EtatPartie.TERMINEE; tours++) {
            assertTrue(tours < 1000, "la partie ne finit pas");
            automates.get(partie.getJoueurs().indexOf(partie.getJoueurCourant())).jouerUnTour();
            controler();
        }
    }

    @ParameterizedTest(name = "à {0} joueurs") @ValueSource(ints = {2, 3, 4, 5})
    void unePartieVaJusquAuClassement(int nbJoueurs) throws ActionRefuseeException {
        for (long graine = 1; graine <= PARTIES; graine++) {
            jouerJusquAuBout(nbJoueurs, graine);
            assertEquals(nbJoueurs, partie.getClassement().size());

            int meilleurTrajet = partie.getJoueurs().stream().mapToInt(plateau::plusLongChemin).max().getAsInt();
            for (Joueur joueur : partie.getJoueurs()) {
                int attendu = pointsDesRoutes(joueur) + (plateau.plusLongChemin(joueur) == meilleurTrajet ? 10 : 0);
                for (TicketMission ticket : joueur.getMain().getTickets())
                    attendu += plateau.sontRelies(joueur, ticket.getDepart(), ticket.getArrivee()) ? ticket.getPoints() : -ticket.getPoints();
                assertEquals(attendu, joueur.getScore());
            }
        }
    }

    @Test void laMemeGraineRedonneLaMemePartie() throws ActionRefuseeException {
        jouerJusquAuBout(3, 7);
        String fin = MontagePartie.photo(partie, plateau);
        jouerJusquAuBout(3, 7);
        assertEquals(fin, MontagePartie.photo(partie, plateau));
        jouerJusquAuBout(3, 9);
        assertNotEquals(fin, MontagePartie.photo(partie, plateau));
    }

    /** Des actions tirées au hasard, souvent interdites, et des joueurs qui s'en vont. */
    @ParameterizedTest(name = "à {0} joueurs") @ValueSource(ints = {2, 3, 4, 5})
    void niLesActionsInterditesNiLesDepartsNeDereglentLaPartie(int nbJoueurs) throws ActionRefuseeException {
        for (long graine = 1; graine <= PARTIES; graine++) {
            Random hasard = new Random(graine);
            lancer(nbJoueurs, graine);
            for (int actions = 0; partie.getEtat() != EtatPartie.TERMINEE; actions++) {
                assertTrue(actions < 20_000, "la partie ne finit pas");
                String avant = MontagePartie.photo(partie, plateau);
                try {
                    if (graine % 2 == 0 && hasard.nextInt(200) == 0) partie.retirerJoueur(unParmi(partie.getJoueurs(), hasard));
                    else agirAuHasard(hasard);
                } catch (ActionRefuseeException refus) {
                    assertEquals(avant, MontagePartie.photo(partie, plateau), refus.getMessage());
                }
                controler();
            }
        }
    }

    private void agirAuHasard(Random hasard) throws ActionRefuseeException {
        if (partie.getEtat() == EtatPartie.MISE_EN_PLACE && hasard.nextInt(10) > 0) {
            Joueur joueur = unParmi(partie.getJoueurs(), hasard);
            partie.choisirTicketsDeDepart(joueur, quelquesUns(joueur.getTicketsProposes(), hasard));
            return;
        }
        Joueur joueur = partie.getJoueurCourant();
        Route route = unParmi(plateau.getRoutes(), hasard);
        switch (hasard.nextInt(8)) {
            case 0, 1 -> partie.prendreCarteCachee();
            case 2 -> partie.prendreCarteVisible(hasard.nextInt(7) - 1);
            case 3 -> partie.piocherTickets();
            case 4, 5 -> partie.validerTickets(quelquesUns(joueur.getTicketsProposes(), hasard));
            case 6 -> partie.prendreRoute(route, JoueurAutomatique.paiement(joueur, route));
            default -> partie.prendreRoute(route, quelquesUns(joueur.getMain().getCartesLigne(), hasard));
        }
    }

    private static <T> T unParmi(List<T> liste, Random hasard) {
        return liste.get(hasard.nextInt(liste.size()));
    }

    private static <T> List<T> quelquesUns(List<T> liste, Random hasard) {
        return liste.stream().filter(element -> hasard.nextInt(3) > 0).toList();
    }

    // ------------------------------------------------------------------ ce qui doit rester vrai après chaque action

    private void controler() {
        List<Carte> cartes = new ArrayList<>(contenu("piocheLignes")), tickets = new ArrayList<>(contenu("piocheTickets"));
        cartes.addAll(partie.getCartesVisibles());
        for (Joueur joueur : partie.getJoueurs()) {
            cartes.addAll(joueur.getMain().getCartesLigne());
            tickets.addAll(joueur.getMain().getTickets());
            tickets.addAll(joueur.getTicketsProposes());

            assertEquals(28 - plateau.getRoutesDe(joueur).stream().mapToInt(Route::getLongueur).sum(), joueur.getPions());
            assertTrue(joueur.getPions() >= 0);
            if (partie.getEtat() != EtatPartie.TERMINEE) assertEquals(pointsDesRoutes(joueur), joueur.getScore());
        }
        assertEquals(72, cartes.size(), "les 72 cartes Ligne");
        assertEquals(72, new HashSet<>(cartes).size(), "aucune carte Ligne en double");
        assertEquals(30, tickets.size(), "les 30 tickets mission");
        assertEquals(30, new HashSet<>(tickets).size(), "aucun ticket en double");

        List<CarteLigne> visibles = partie.getCartesVisibles();
        assertTrue(visibles.size() == 5 || contenu("piocheLignes").isEmpty(), "une place reste vide alors qu'il reste des cartes");
        long couleursRestantes = contenu("piocheLignes").stream().filter(carte -> !((CarteLigne) carte).estUnPass()).count()
                + visibles.stream().filter(carte -> !carte.estUnPass()).count();
        if (visibles.size() == 5 && couleursRestantes >= 3) assertTrue(visibles.stream().filter(CarteLigne::estUnPass).count() < 3, "trois Pass visibles");

        if (partie.getEtat() == EtatPartie.EN_COURS || partie.getEtat() == EtatPartie.DERNIER_TOUR) {
            assertFalse(partie.getJoueurCourant().aQuitte());
            assertTrue(partie.peutAgir(partie.getJoueurCourant()) || !partie.getJoueurCourant().getTicketsProposes().isEmpty(), "le joueur courant est bloqué");
        }
        for (Route[] voies : doubles) {
            if (voies[0].estLibre() || voies[1].estLibre()) continue;
            assertTrue(partie.getJoueurs().size() >= 4, "les deux voies sont prises à 2 ou 3 joueurs");
            assertNotEquals(voies[0].getProprietaire(), voies[1].getProprietaire(), "les deux voies au même joueur");
        }
    }

    private int pointsDesRoutes(Joueur joueur) {
        return plateau.getRoutesDe(joueur).stream().mapToInt(Route::points).sum();
    }

    /** Les cartes d'une pioche et de sa défausse, que rien d'autre ne permet de compter. */
    private List<Carte> contenu(String pioche) {
        try {
            Object p = lire(partie, pioche);
            List<Carte> cartes = new ArrayList<>();
            for (String partieDeLaPioche : List.of("cartes", "defausse"))
                for (Object carte : (Iterable<?>) lire(p, partieDeLaPioche)) cartes.add((Carte) carte);
            return cartes;
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static Object lire(Object objet, String attribut) throws ReflectiveOperationException {
        var champ = objet.getClass().getDeclaredField(attribut);
        champ.setAccessible(true);
        return champ.get(objet);
    }
}
