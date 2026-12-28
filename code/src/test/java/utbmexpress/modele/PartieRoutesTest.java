package utbmexpress.modele;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Prendre une route : le paiement, les pions, les points, les routes doubles et les refus. */
class PartieRoutesTest extends MontagePartie {
    private static final String[] PSEUDOS = {"Jolie", "Koffi", "Mafor", "Serena", "Pierre"};

    @ParameterizedTest(name = "{0} cases : {1} points")
    @CsvSource({"1, 1", "2, 2", "3, 4", "4, 7", "5, 10", "6, 15"})
    void uneRouteCouteDesCartesEtDesPionsEtRapporteDesPoints(int cases, int points) throws ActionRefuseeException {
        Route ab = route("AB", Couleur.TER, cases);
        lancer("Jolie", "Koffi");
        Joueur jolie = joueur("Jolie");
        List<CarteLigne> autres = List.copyOf(jolie.getMain().getCartesLigne());

        partie.prendreRoute(ab, donner(jolie, Couleur.TER, cases));
        assertSame(jolie, ab.getProprietaire());
        assertEquals(28 - cases, jolie.getPions());
        assertEquals(points, jolie.getScore());
        assertEquals(autres, jolie.getMain().getCartesLigne());
        assertSame(joueur("Koffi"), partie.getJoueurCourant());
    }

    @Test void uneRouteGriseSePaieDUneCouleurAuChoixEtLesPassLaCompletent() throws ActionRefuseeException {
        Route grise = route("AB", Couleur.GRIS, 3), ter = route("BC", Couleur.TER, 2);
        lancer("Jolie", "Koffi");
        Joueur jolie = joueur("Jolie"), koffi = joueur("Koffi");
        CarteLigne rouge = donner(jolie, Couleur.OPTYMO_1, 1).get(0), bleue = donner(jolie, Couleur.OPTYMO_3, 1).get(0);
        CarteLigne bleue2 = donner(jolie, Couleur.OPTYMO_3, 1).get(0), pass = donner(jolie, null, 1).get(0);

        assertRefus("Route refusée : il faut une carte d'une même couleur ou un Pass par case", () -> partie.prendreRoute(grise, List.of(rouge, bleue, pass)));
        assertRefus("Route refusée : il faut une carte d'une même couleur ou un Pass par case", () -> partie.prendreRoute(grise, List.of(bleue, bleue2)));
        assertRefus("Route refusée : il faut une carte de sa couleur ou un Pass par case", () -> partie.prendreRoute(ter, List.of(bleue, bleue2)));
        partie.prendreRoute(grise, List.of(bleue, pass, bleue2));
        assertSame(jolie, grise.getProprietaire());

        partie.prendreRoute(ter, donner(koffi, null, 2));
        assertSame(koffi, ter.getProprietaire());
    }

    @Test void uneRoutePriseNeSePrendPlus() throws ActionRefuseeException {
        Route ab = route("AB", 1);
        lancer("Jolie", "Koffi");
        partie.prendreRoute(ab, donner(joueur("Jolie"), Couleur.TER, 1));
        List<CarteLigne> cartes = donner(joueur("Koffi"), Couleur.TER, 1);
        assertRefus("Route refusée : elle est déjà prise", () -> partie.prendreRoute(ab, cartes));
    }

    @Test void sansAssezDePionsLaRouteEstRefusee() throws ActionRefuseeException {
        Route ab = route("AB", 3);
        lancer("Jolie", "Koffi");
        joueur("Jolie").retirerPions(26);
        List<CarteLigne> cartes = donner(joueur("Jolie"), Couleur.TER, 3);
        assertRefus("Route refusée : pas assez de pions", () -> partie.prendreRoute(ab, cartes));
    }

    @ParameterizedTest @ValueSource(ints = {2, 3, 4, 5})
    void lesDeuxVoiesDUneRouteDoubleServentAPartirDeQuatreJoueurs(int nbJoueurs) throws ActionRefuseeException {
        Route voie1 = route("AB", Couleur.THNS_1, 2), voie2 = route("BA", Couleur.THNS_2, 2);
        lancer(Arrays.copyOf(PSEUDOS, nbJoueurs));
        partie.prendreRoute(voie1, donner(joueur("Jolie"), Couleur.THNS_1, 2));

        List<CarteLigne> cartes = donner(joueur("Koffi"), Couleur.THNS_2, 2);
        if (nbJoueurs <= 3) {
            assertRefus("Route refusée : à 2 ou 3 joueurs, une seule des deux voies peut être prise", () -> partie.prendreRoute(voie2, cartes));
        } else {
            partie.prendreRoute(voie2, cartes);
            assertSame(joueur("Koffi"), voie2.getProprietaire());
        }
    }

    @Test void unJoueurNePrendJamaisLesDeuxVoies() throws ActionRefuseeException {
        Route voie1 = route("AB", 1), voie2 = route("BA", 1), voisine = route("BC", 1);
        lancer(Arrays.copyOf(PSEUDOS, 4));
        partie.prendreRoute(voie1, donner(joueur("Jolie"), Couleur.TER, 1));
        for (int i = 0; i < 6; i++) partie.prendreCarteCachee();   // les trois autres jouent

        List<CarteLigne> cartes = donner(joueur("Jolie"), Couleur.TER, 1);
        assertRefus("Route refusée : vous avez déjà l'autre voie", () -> partie.prendreRoute(voie2, cartes));
        partie.prendreRoute(voisine, cartes);
        assertSame(joueur("Jolie"), voisine.getProprietaire());
    }

    @Test void uneMainJoueeEnEntierPasseDansLaDefausse() throws ActionRefuseeException {
        Route ab = route("AB", Couleur.TER, 3);
        route("YZ", 1);          // sans elle, personne ne pourrait agir et la partie finirait aussitôt
        paquet = paquet(1, 0);   // 8 cartes, toutes distribuées : les places visibles se rempliront avec la défausse
        lancer("Jolie", "Koffi");
        Main main = joueur("Jolie").getMain();
        main.retirerCartesLigne(List.copyOf(main.getCartesLigne()));
        List<CarteLigne> jouees = donner(joueur("Jolie"), Couleur.TER, 3);

        partie.prendreRoute(ab, main.getCartesLigne());
        assertTrue(main.getCartesLigne().isEmpty());
        assertEquals(3, partie.getCartesVisibles().size());
        assertTrue(partie.getCartesVisibles().containsAll(jouees));
    }
}
