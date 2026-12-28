package utbmexpress.interfacegraphique;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JTextArea;
import javax.swing.text.BadLocationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import utbmexpress.modele.ActionRefuseeException;
import utbmexpress.modele.CouleurPion;
import utbmexpress.modele.Route;

/** La place de chaque élément de l'écran de partie, de la plus petite fenêtre au plein écran. */
class EcranPartieTest {
    @ParameterizedTest(name = "{0} × {1}")
    @CsvSource({"1024, 601", "1280, 640", "1280, 720", "1024, 690", "1536, 784", "1920, 1000", "800, 1200"})
    void lePlateauPrendToutLEspaceEtLeResteSeRepartit(int largeur, int hauteur) throws ActionRefuseeException {
        EcranPartie ecran = new EcranAuxClics(7, "Jolie", "Koffi").ouvrir(0).ecran;
        ecran.setSize(largeur, hauteur);
        ecran.doLayout();
        for (Component c : ecran.getComponents())
            assertTrue(!c.isVisible() || c.getBounds().isEmpty() || new Rectangle(largeur, hauteur).contains(c.getBounds()), c.getClass() + " sort de la fenêtre : " + c.getBounds());

        Rectangle plateau = place(ecran, PanneauPlateau.class), joueurs = place(ecran, PanneauJoueurs.class),
                pioches = place(ecran, PanneauPioches.class), main = place(ecran, PanneauMain.class);
        double echelle = plateau.width / 848.;
        assertEquals(1978 / 1319., plateau.getWidth() / plateau.height, .01, "le plateau garde ses proportions");
        double entreColonnes = pioches.x + 10 * echelle - joueurs.getMaxX(), sousLePlateau = main.getMaxY() - plateau.getMaxY();
        assertTrue(plateau.width > entreColonnes - 20 * echelle || sousLePlateau < 146 * echelle && plateau.y < 14 * echelle, "le plateau pourrait être plus grand");

        assertEquals(joueurs.x, plateau.x - joueurs.getMaxX(), 3, "à gauche, autant d'espace des deux côtés de la colonne");
        assertEquals(plateau.x - joueurs.getMaxX(), pioches.x - plateau.getMaxX() - 6 * echelle, 3, "autant à droite qu'à gauche");
        assertEquals(plateau.y - 12 * echelle, hauteur - main.getMaxY(), 3, "autant d'espace au-dessus du plateau que sous la main");
        assertEquals(plateau.y - 12 * echelle, main.y - plateau.getMaxY() + 17.5 * echelle, 3, "et entre les deux");
    }

    /** Des pseudos et des lieux aux noms longs, et même deux joueurs bloqués : l'invite ne passe jamais sous ses boutons. */
    @ParameterizedTest(name = "{0} × {1}") @CsvSource({"1024, 601", "1280, 720", "1920, 1000"})
    void lInviteTientAuDessusDeSesBoutons(int largeur, int hauteur) throws ActionRefuseeException, BadLocationException {
        EcranAuxClics jeu = new EcranAuxClics(7, "Jolie", "Koffi").ouvrir(0);
        jeu.ecran.setSize(largeur, hauteur);
        for (Route route : jeu.plateau.getRoutes()) {
            String action = "Maximilien-Luc a pris la route " + DerniereAction.nom(route) + ".";
            for (String suite : List.of("", " Aucune action possible pour Wilhelmine-Eve et Anne-Charlotte : tour passé.")) {
                jeu.ecran.inviter("Au tour de Wilhelmine-Eve", action + suite, "C'est le dernier tour.", "", "Quitter la partie");
                verifierLInvite(jeu.ecran, action + suite);
                jeu.ecran.inviter("À vous de jouer", action + suite, "Prenez deux cartes Ligne, une route ou des tickets mission.", "", "Quitter la partie");
                verifierLInvite(jeu.ecran, action + suite);
            }
            jeu.ecran.inviter("", DerniereAction.nom(route), "5 cartes Optymo 2 et 1 Pass pour 15 points", "Prendre la route", "Annuler");
            verifierLInvite(jeu.ecran, DerniereAction.nom(route));
        }
        jeu.ecran.inviter("Quitter la partie ?", "", "Vos pions restent sur le plateau et vous ne pourrez pas revenir.", "Quitter", "Continuer à jouer");
        verifierLInvite(jeu.ecran, "Quitter la partie ?");
        jeu.ecran.inviter("Vous suivez la partie", "", "Elle se trouve sur cet ordinateur : laissez cette fenêtre ouverte et évitez la mise en veille.", "", "Fermer la salle");
        verifierLInvite(jeu.ecran, "Vous suivez la partie");
    }

    private static void verifierLInvite(EcranPartie ecran, String texte) throws BadLocationException {
        List<JTextArea> textes = Arrays.stream(ecran.getComponents()).filter(JTextArea.class::isInstance).map(JTextArea.class::cast).filter(t -> !t.getText().isEmpty()).toList();
        int bas = textes.stream().mapToInt(t -> t.getY() + t.getHeight()).max().orElseThrow();
        int haut = Arrays.stream(ecran.getComponents()).filter(c -> c instanceof JButton && c.isVisible()).mapToInt(Component::getY).min().orElseThrow();
        assertTrue(bas <= haut, "l'invite descend à " + bas + ", le bouton est à " + haut + " : " + texte);
        double taille = textes.stream().mapToDouble(t -> t.getFont().getSize2D()).min().orElseThrow() / ecran.echelle();
        assertTrue(taille >= 9, "trop petit pour se lire, " + taille + " : " + texte);
        for (JTextArea t : textes)
            for (int i = 2; i < t.getText().length(); i++)
                if ("–:?".indexOf(t.getText().charAt(i)) >= 0)
                    assertEquals(t.modelToView2D(i - 2).getY(), t.modelToView2D(i).getY(), "« " + t.getText().charAt(i) + " » commence une ligne : " + texte);
    }

    /** Sous le nom d'un joueur, aucune route ne dépasse de la colonne. */
    @Test void laPriseDeChacunTientDansLaColonne() throws ActionRefuseeException {
        EcranAuxClics jeu = new EcranAuxClics(7, "Jolie", "Koffi").ouvrir(0);
        PanneauJoueurs joueurs = jeu.composant(PanneauJoueurs.class, 0);
        for (Route route : jeu.plateau.getRoutes()) {
            joueurs.prises.put(CouleurPion.ROUGE, DerniereAction.nom(route));
            BufferedImage vue = new BufferedImage(joueurs.getWidth(), joueurs.getHeight(), BufferedImage.TYPE_INT_ARGB);
            joueurs.printAll(vue.createGraphics());
            for (int y = 0; y < 200; y++) assertEquals(0, vue.getRGB(210, y), DerniereAction.nom(route));
        }
    }

    private static Rectangle place(EcranPartie ecran, Class<?> panneau) {
        return Arrays.stream(ecran.getComponents()).filter(panneau::isInstance).findFirst().orElseThrow().getBounds();
    }
}
