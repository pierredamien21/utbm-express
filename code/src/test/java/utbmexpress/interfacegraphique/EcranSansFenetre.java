package utbmexpress.interfacegraphique;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.awt.Component;
import java.awt.event.InputEvent;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import utbmexpress.donnees.ChargeurDonnees;
import utbmexpress.modele.Couleur;
import utbmexpress.modele.Route;

/** Un écran de partie sans fenêtre : chaque clic va, comme dans Swing, au premier composant sous la souris qui l'écoute. */
public class EcranSansFenetre {
    final ChargeurDonnees donnees;
    final EcranPartie ecran;
    private long heure = 1000;

    public EcranSansFenetre(EcranPartie ecran) {
        this(ecran, new ChargeurDonnees());
    }

    EcranSansFenetre(EcranPartie ecran, ChargeurDonnees donnees) {
        this.ecran = ecran;
        this.donnees = donnees;
        ecran.setSize(1280, 720);
        ecran.doLayout();
    }

    // ------------------------------------------------------------------ la souris

    public void cliquerRoute(Route route) {
        PanneauPlateau panneau = composant(PanneauPlateau.class, 0);
        cliquer(panneau, PanneauPlateau.zone(lieu(route.getDepart().getId()), lieu(route.getArrivee().getId()), donnees.getCotes().get(route.getIdRoute())).getBounds2D(), 1);
    }

    private Point2D lieu(String id) {
        return donnees.getPositions().get(id);
    }

    /** Une carte visible de 0 à 4, PanneauPioches.PIOCHE ou PanneauPioches.TICKETS. */
    public void cliquerPioche(int element) {
        cliquer(composant(PanneauPioches.class, 0), PanneauPioches.place(element), 1);
    }

    public void cliquerCarteCachee() {
        cliquerPioche(PanneauPioches.PIOCHE);
    }

    void doubleCliquerPioche(int element) {
        cliquerPioche(element);
        heure -= 900;   // le second clic suit le premier d'un dixième de seconde
        cliquer(composant(PanneauPioches.class, 0), PanneauPioches.place(element), 2);
    }

    /** Une pile de la main ; null : les Pass. */
    public void cliquerPile(Couleur couleur) {
        Point2D milieu = milieu(couleur);
        cliquer(composant(PanneauMain.class, 0), new Rectangle2D.Double(milieu.getX(), milieu.getY(), 0, 0), 1);
    }

    boolean estCliquable(Couleur pile) {
        return composant(PanneauMain.class, 0).sous(milieu(pile)) != null;
    }

    private Point2D milieu(Couleur pile) {
        return composant(PanneauMain.class, 0).repere(piles().indexOf(pile)).transform(new Point2D.Double(0, 60), null);
    }

    public void cliquerTicketPropose(int i) {
        PanneauTickets proposes = composant(PanneauTickets.class, 0);
        cliquer(proposes, proposes.place(i), 1);
    }

    public void cliquerBouton(String texte) {
        JButton bouton = composants(JButton.class).filter(b -> b.isVisible() && b.getText().equals(texte)).findFirst()
                .orElseThrow(() -> new AssertionError("pas de bouton « " + texte + " » : " + boutons()));
        cliquer(bouton.getX() + bouton.getWidth() / 2, bouton.getY() + bouton.getHeight() / 2, 1);
    }

    /** ENTER ou ESCAPE. Un bouton qui prendrait le clavier quand on le clique garderait ces touches pour lui. */
    void appuyer(String touche) {
        composants(JButton.class).forEach(bouton -> assertFalse(bouton.isFocusable()));
        ecran.getActionForKeyStroke(KeyStroke.getKeyStroke(touche)).actionPerformed(null);
    }

    private void cliquer(PanneauDessine<?> panneau, Rectangle2D place, int compte) {
        Point2D p = panneau.versFenetre().transform(new Point2D.Double(place.getCenterX(), place.getCenterY()), null);
        cliquer(panneau.getX() + (int) p.getX(), panneau.getY() + (int) p.getY(), compte);
    }

    void cliquer(int x, int y, int compte) {
        heure += 1000;
        for (Component c : ecran.getComponents()) {   // du dessus vers le dessous
            if (!c.isVisible() || c.getMouseListeners().length == 0 || !c.contains(x - c.getX(), y - c.getY())) continue;
            for (int type : new int[]{MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_RELEASED})
                c.dispatchEvent(new MouseEvent(c, type, heure, InputEvent.BUTTON1_DOWN_MASK, x - c.getX(), y - c.getY(), compte, false, MouseEvent.BUTTON1));
            return;
        }
    }

    // ------------------------------------------------------------------ ce que l'écran montre

    /** Les textes de l'invite, séparés par une barre. */
    public String invite() {
        return composants(JTextArea.class).map(JTextArea::getText).filter(texte -> !texte.isEmpty()).collect(Collectors.joining(" | ")).replace('\u00A0', ' ');
    }

    /** Les joueurs et leurs scores, de haut en bas. */
    public List<String> scores() {
        return composant(PanneauJoueurs.class, 0).etat.joueurs().stream().map(joueur -> joueur.pseudo() + " " + joueur.score()).toList();
    }

    public List<String> boutons() {
        return composants(JButton.class).filter(Component::isVisible).map(JButton::getText).toList();
    }

    /** La raison du dernier refus, vide s'il n'est plus affiché. */
    public String refus() {
        JLabel refus = composant(JLabel.class, 0);
        assertEquals(!refus.getText().isEmpty(), refus.isVisible());
        return refus.getText();
    }

    /** Les couleurs des piles de la main, de gauche à droite. */
    public List<Couleur> piles() {
        return composant(PanneauMain.class, 0).piles.stream().map(PanneauMain.Pile::couleur).toList();
    }

    /** Le message à la place de la main, puis sa précision ; null quand la main est visible. */
    public String annonce() {
        PanneauMain main = composant(PanneauMain.class, 0);
        return main.annonce == null ? null : main.annonce + (main.precision.isEmpty() ? "" : " | " + main.precision);
    }

    /** Vrai si l'écran ne montre ni main, ni tickets. */
    public boolean rienDePrive() {
        return annonce() != null && !composant(PanneauTickets.class, 0).isVisible() && estVide(composant(PanneauTickets.class, 1));
    }

    private static boolean estVide(Component c) {
        BufferedImage vue = new BufferedImage(c.getWidth(), c.getHeight(), BufferedImage.TYPE_INT_ARGB);
        c.printAll(vue.createGraphics());
        return Arrays.stream(vue.getRGB(0, 0, vue.getWidth(), vue.getHeight(), null, 0, vue.getWidth())).allMatch(pixel -> pixel == 0);
    }

    private <T> Stream<T> composants(Class<T> type) {
        return Arrays.stream(ecran.getComponents()).filter(type::isInstance).map(type::cast);
    }

    <T> T composant(Class<T> type, int rang) {
        return composants(type).skip(rang).findFirst().orElseThrow();
    }
}
