package utbmexpress.interfacegraphique;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import utbmexpress.modele.Couleur;
import utbmexpress.modele.CouleurPion;
import utbmexpress.modele.EtatPartie;
import utbmexpress.modele.EtatVisible;
import utbmexpress.modele.EtatVisible.CarteVisible;

class PanneauMainTest {
    private final PanneauMain panneau = new PanneauMain();

    /** La main du joueur rouge, dessinée ; seulement les pixels, pour les comparer. */
    private List<Integer> dessin(boolean message, Couleur... main) {
        List<CarteVisible> cartes = IntStream.range(0, main.length).mapToObj(i -> new CarteVisible(i, main[i])).toList();
        panneau.afficher(new EtatVisible("", 2, EtatPartie.EN_COURS, List.of(), CouleurPion.ROUGE, false, Map.of(), List.of(), CouleurPion.ROUGE, cartes, List.of(), List.of()), List.of());
        if (message) panneau.annoncer(CouleurPion.VERT, "Au tour de Mafor", "Koffi a pris deux cartes Ligne.");
        panneau.setSize((int) PanneauMain.LARGEUR, (int) PanneauMain.HAUTEUR);
        BufferedImage vue = new BufferedImage(panneau.getWidth(), panneau.getHeight(), BufferedImage.TYPE_INT_ARGB);
        panneau.printAll(vue.createGraphics());
        return Arrays.stream(vue.getRGB(0, 0, vue.getWidth(), vue.getHeight(), null, 0, vue.getWidth())).boxed().toList();
    }

    @Test void leMessageRemplaceEntierementLaMain() {
        assertNotEquals(dessin(false, Couleur.TER, null), dessin(false, Couleur.TER));
        assertEquals(dessin(true), dessin(true, Couleur.TER, Couleur.LIGNE_X, null, null));
    }
}
