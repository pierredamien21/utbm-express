package utbmexpress.modele;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Les chemins et les routes d'un joueur, sur de petits réseaux dont la réponse se compte à la main. */
class PlateauTest extends PetitPlateau {
    private final Joueur jolie = new Joueur(1, "Jolie", CouleurPion.ROUGE);
    private final Joueur koffi = new Joueur(2, "Koffi", CouleurPion.BLEU);

    private void prendre(Joueur joueur, Route... prises) {
        for (Route route : prises) route.attribuer(joueur);
    }

    @Test void deuxLieuxSontReliesParUneSuiteContinueDeRoutes() {
        route("AB", 1);
        route("CB", 1);
        route("DE", 1);

        assertTrue(plateau().sontRelies(lieu("A"), lieu("C")));
        assertTrue(plateau().sontRelies(lieu("C"), lieu("A")));
        assertFalse(plateau().sontRelies(lieu("A"), lieu("D")));
    }

    @Test void unJoueurNeComptePasSurLesRoutesDesAutres() {
        prendre(jolie, route("AB", 1));
        prendre(koffi, route("BC", 1));
        assertFalse(plateau().sontRelies(jolie, lieu("A"), lieu("C")));

        prendre(jolie, route("BC", 1));
        assertTrue(plateau().sontRelies(jolie, lieu("A"), lieu("C")));
        assertFalse(plateau().sontRelies(koffi, lieu("A"), lieu("C")));
    }

    @Test void lesRoutesDUnJoueurSontCellesQuIlAPrises() {
        Route ab = route("AB", 1), bc = route("BC", 1), cd = route("CD", 1);
        prendre(jolie, ab, cd);
        prendre(koffi, bc);

        assertEquals(List.of(ab, cd), plateau().getRoutesDe(jolie));
    }

    @Test void aDeuxOuTroisJoueursUneRouteDoubleNeSertQuUneFois() {
        Route voie1 = route("AB", 1), voie2 = route("BA", 1), simple = route("BC", 1);
        for (int nbJoueurs = 2; nbJoueurs <= 5; nbJoueurs++)
            assertEquals(List.of(voie1, voie2, simple), plateau().getRoutesLibres(nbJoueurs));

        prendre(jolie, voie1);
        assertEquals(List.of(simple), plateau().getRoutesLibres(2));
        assertEquals(List.of(simple), plateau().getRoutesLibres(3));
        assertEquals(List.of(voie2, simple), plateau().getRoutesLibres(4));
        assertEquals(List.of(voie2, simple), plateau().getRoutesLibres(5));
    }

    @Test void lePlusLongCheminChoisitLesMeilleuresBranches() {
        prendre(jolie, route("AD", 3), route("AC", 2), route("AB", 1));   // la moins bonne branche en dernier
        assertEquals(5, plateau().plusLongChemin(jolie), "C-A-D");
    }

    @Test void lePlusLongCheminFaitLeTourDUneBoucle() {
        prendre(jolie, route("DA", 4), route("AB", 2), route("BC", 3), route("CA", 1));
        assertEquals(10, plateau().plusLongChemin(jolie), "D-A-B-C-A");
    }

    @Test void lePlusLongCheminRepasseParUnLieuMaisJamaisParUneRoute() {
        prendre(jolie, route("AB", 1), route("BC", 1), route("CA", 1), route("AD", 1), route("DE", 1), route("EA", 1));
        assertEquals(6, plateau().plusLongChemin(jolie), "deux boucles qui se touchent en A");

        prendre(jolie, route("BF", 5));
        assertEquals(11, plateau().plusLongChemin(jolie), "les deux boucles, puis F");
        prendre(jolie, route("DG", 6));
        assertEquals(15, plateau().plusLongChemin(jolie), "F-B-C-A-E-D-G");
    }

    @Test void lePlusLongCheminEstDUnSeulTenantEtAuSeulJoueur() {
        assertEquals(0, plateau().plusLongChemin(jolie));
        prendre(jolie, route("AB", 2), route("CD", 3));
        prendre(koffi, route("BC", 6));
        assertEquals(3, plateau().plusLongChemin(jolie));
    }

    @Test void lesPointsDUneRouteDependentDeSaLongueur() {
        int[] points = {1, 2, 4, 7, 10, 15};
        for (int longueur = 1; longueur <= 6; longueur++) assertEquals(points[longueur - 1], route("AB", longueur).points());
    }
}
