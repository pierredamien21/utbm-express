package utbmexpress.interfacegraphique;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import utbmexpress.modele.Couleur;
import utbmexpress.modele.CouleurPion;
import utbmexpress.modele.EtatPartie;
import utbmexpress.modele.EtatVisible;
import utbmexpress.modele.EtatVisible.CarteVisible;
import utbmexpress.modele.EtatVisible.JoueurVisible;

class PanneauPiochesTest {
    private final PanneauPioches panneau = new PanneauPioches();

    /** Ce que le joueur rouge peut cliquer : 0 à 4 les cartes visibles, 5 la pioche, 6 les tickets. */
    private List<Integer> cliquables(CouleurPion courant, int cartesVisibles) {
        List<CarteVisible> visibles = IntStream.range(0, cartesVisibles).mapToObj(i -> new CarteVisible(i, Couleur.TER)).toList();
        List<JoueurVisible> joueurs = List.of(new JoueurVisible("Jolie", CouleurPion.ROUGE, 28, 0, false, 0, false, List.of()));
        panneau.afficher(new EtatVisible("", 2, EtatPartie.EN_COURS, joueurs, courant, false, Map.of(), visibles, CouleurPion.ROUGE, List.of(), List.of(), List.of()));
        return IntStream.rangeClosed(0, PanneauPioches.TICKETS).filter(element -> {
            Rectangle2D place = PanneauPioches.place(element);
            Integer touche = panneau.sous(new Point2D.Double(place.getCenterX(), place.getCenterY()));
            return touche != null && touche == element;
        }).boxed().toList();
    }

    @Test void quandIlManqueUneCarteVisibleLaPiocheEstVide() {
        assertEquals(List.of(0, 1, 2, 3, 4, 5, 6), cliquables(CouleurPion.ROUGE, 5));
        assertEquals(List.of(0, 1, 2, 6), cliquables(CouleurPion.ROUGE, 3));
        assertEquals(List.of(6), cliquables(CouleurPion.ROUGE, 0));
    }

    @Test void pendantLeTourDUnAutreRienNEstCliquable() {
        assertEquals(List.of(), cliquables(CouleurPion.BLEU, 5));
    }
}
