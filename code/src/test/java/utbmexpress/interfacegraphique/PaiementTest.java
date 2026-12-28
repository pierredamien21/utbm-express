package utbmexpress.interfacegraphique;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static utbmexpress.modele.Couleur.GRIS;
import static utbmexpress.modele.Couleur.LIGNE_X;
import static utbmexpress.modele.Couleur.OPTYMO_1;
import static utbmexpress.modele.Couleur.TER;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import utbmexpress.modele.Couleur;
import utbmexpress.modele.CouleurPion;
import utbmexpress.modele.EtatPartie;
import utbmexpress.modele.EtatVisible;
import utbmexpress.modele.EtatVisible.CarteVisible;
import utbmexpress.modele.EtatVisible.JoueurVisible;
import utbmexpress.modele.Lieu;
import utbmexpress.modele.Plateau;
import utbmexpress.modele.Route;

/** Le choix des cartes pour payer une route. Les cartes de la main sont numérotées à partir de 1 ; null est un Pass. */
class PaiementTest {
    private static final Couleur PASS = null;

    private static Paiement paiement(Couleur couleur, int cases, Couleur... main) {
        Lieu a = new Lieu("A", "Lieu A", null, ""), b = new Lieu("B", "Lieu B", null, "");
        Route route = new Route(1, a, b, couleur, cases, false);
        List<CarteVisible> cartes = new ArrayList<>();
        for (Couleur c : main) cartes.add(new CarteVisible(cartes.size() + 1, c));
        JoueurVisible jolie = new JoueurVisible("Jolie", CouleurPion.ROUGE, 28, 0, false, 0, false, List.of());
        EtatVisible etat = new EtatVisible("", 2, EtatPartie.EN_COURS, List.of(jolie), CouleurPion.ROUGE, false, Map.of(), List.of(), CouleurPion.ROUGE, cartes, List.of(), List.of());
        return new Paiement(route, etat, new Plateau(List.of(a, b), List.of(route)));
    }

    @Test void uneSeuleCouleurPossibleEstChoisieAvecLeMoinsDePass() {
        Paiement paiement = paiement(TER, 4, PASS, TER, OPTYMO_1, TER, PASS, TER);
        assertEquals("3 cartes TER et 1 Pass pour 7 points", paiement.toString());
        assertEquals(List.of(1, 2, 4, 6), paiement.idCartes());
    }

    @Test void entrePlusieursCouleursLeJoueurChoisitSaPile() {
        Paiement paiement = paiement(GRIS, 2, TER, TER, LIGNE_X, LIGNE_X, OPTYMO_1);
        assertFalse(paiement.estComplet());
        assertEquals(List.of(), paiement.idCartes());

        paiement.choisir(LIGNE_X);
        assertTrue(paiement.estComplet());
        assertEquals(List.of(3, 4), paiement.idCartes());
        paiement.choisir(TER);
        assertEquals(List.of(1, 2), paiement.idCartes());
        paiement.choisir(OPTYMO_1);
        assertEquals(List.of(1, 2), paiement.idCartes(), "une seule Optymo 1 ne suffit pas");
    }

    @Test void chaqueClicSurLesPassEnMetUnDePlusPuisRevientAuMoins() {
        Paiement paiement = paiement(TER, 3, TER, TER, TER, PASS, PASS);
        List<String> textes = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            textes.add(paiement.toString());
            paiement.choisir(PASS);
        }
        assertEquals(List.of("3 cartes TER pour 4 points", "2 cartes TER et 1 Pass pour 4 points", "1 carte TER et 2 Pass pour 4 points", "3 cartes TER pour 4 points"), textes);
    }

    @Test void desPassSuffisentSeuls() {
        assertEquals("1 Pass pour 1 point", paiement(LIGNE_X, 1, TER, PASS).toString());

        Paiement auChoix = paiement(GRIS, 2, TER, TER, LIGNE_X, LIGNE_X, PASS, PASS);
        auChoix.choisir(PASS);
        assertEquals(List.of(5, 6), auChoix.idCartes());
        auChoix.choisir(TER);
        assertEquals(List.of(1, 2), auChoix.idCartes(), "le joueur peut encore changer d'avis");
    }

    @Test void uneRouteTropChereEstImpossible() {
        assertFalse(paiement(TER, 3, TER, PASS, LIGNE_X, LIGNE_X, LIGNE_X).estPossible());
        assertTrue(paiement(GRIS, 3, TER, PASS, LIGNE_X, LIGNE_X, LIGNE_X).estPossible());
    }
}
