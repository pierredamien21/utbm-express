package utbmexpress.interfacegraphique;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.Font;
import org.junit.jupiter.api.Test;

/** Les polices embarquées : une police absente serait remplacée sans prévenir par celle du système. */
class ThemeTest {
    @Test void lesPolicesDuJeuSontDansLeProjet() {
        assertEquals("Work Sans Bold", Theme.TITRE.getFontName());
        assertEquals("Instrument Sans Regular", Theme.TEXTE.getFontName());
        assertEquals("Instrument Sans Bold", Theme.GRAS.getFontName());
    }

    @Test void ellesSaventEcrireLesNomsDuPlateau() {
        String noms = "Œufs Frais, Clémenceau, Sévenans, Techn'Hom 1 / UTBM, Bâtiment A, Étupes, Île, ç, 1er R.A., évolitY, l’UTBM, …, « », ·";
        for (Font police : new Font[] {Theme.TITRE, Theme.TEXTE, Theme.GRAS})
            assertEquals(-1, police.canDisplayUpTo(noms), police.getFontName());
    }
}
