package utbmexpress.interfacegraphique;

import com.formdev.flatlaf.FlatClientProperties;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.TexturePaint;
import java.awt.geom.Area;
import java.awt.geom.Line2D;
import java.awt.image.BufferedImage;
import javax.swing.AbstractButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Une page en forme de titre de transport, commune à l'accueil et à la salle d'attente : le plateau à gauche, le talon à droite. */
abstract class EcranBillet extends JPanel {
    /** Taille du billet quand la fenêtre est assez grande, et largeur du talon. */
    private static final int LARGEUR = 1192, HAUTEUR = 644, TALON = 486;
    private static final BufferedImage ILLUSTRATION = Dessins.image("accueil.jpg"), OMBRE = Dessins.ombre(LARGEUR, HAUTEUR);

    private final Entete entete = new Entete();
    /** Le contenu de l'écran se range ici, sous le nom du jeu. */
    final JPanel talon = new JPanel(new GridBagLayout());

    EcranBillet() {
        super(null);
        setPreferredSize(new Dimension(1280, 720));
        ligne(talon, entete, 0, 0);
        add(talon);
    }

    // ------------------------------------------------------------------ de quoi remplir le talon

    /** Ajoute un composant sous les précédents, sur toute la largeur ; poids 1 : il prend la hauteur restante. */
    static void ligne(JPanel panneau, Component composant, int espaceAvant, int poids) {
        GridBagConstraints place = new GridBagConstraints();
        place.gridx = 0;
        place.weightx = 1;
        place.weighty = poids;
        place.fill = GridBagConstraints.BOTH;
        place.insets = new Insets(espaceAvant, 0, 0, 0);
        panneau.add(composant, place);
    }

    /** Un champ ou une valeur, sous son nom. */
    static JPanel etiqueter(String nom, JComponent composant) {
        JLabel etiquette = etiquette(nom);
        etiquette.setLabelFor(composant);
        JPanel panneau = new JPanel(new BorderLayout(0, 6));
        panneau.add(etiquette, BorderLayout.PAGE_START);
        panneau.add(composant);
        return panneau;
    }

    static JLabel etiquette(String texte) {
        JLabel etiquette = new JLabel(texte);
        etiquette.setFont(Theme.GRAS.deriveFont(14f));   // à 13, les espaces disparaissent sur un écran réglé à 100 %
        return etiquette;
    }

    /** Un bouton plein, pour l'action principale de l'écran. */
    static <B extends AbstractButton> B principal(B bouton) {
        bouton.setFont(Theme.GRAS.deriveFont(17f));
        bouton.setMargin(new Insets(12, 14, 12, 14));
        bouton.putClientProperty(FlatClientProperties.STYLE, "background: #1D2732; foreground: #FFFFFF; borderWidth: 0;"
                + "hoverBackground: #2F3E50; pressedBackground: #0D141D; focusedBackground: #1D2732;"
                + "focusWidth: 0; innerFocusWidth: 2.5; focusColor: #8CC0FF;"
                + "disabledBackground: #E3E8ED; disabledText: #5E6C7B");
        return bouton;
    }

    // ------------------------------------------------------------------ mise en page et dessin

    /** Le billet reste centré ; il ne se resserre que si la fenêtre est petite. */
    private Rectangle billet() {
        int largeur = Math.min(LARGEUR, getWidth() - 48), hauteur = Math.min(HAUTEUR, getHeight() - 40);
        return new Rectangle((getWidth() - largeur) / 2, (getHeight() - hauteur) / 2, largeur, hauteur);
    }

    @Override public void doLayout() {
        Rectangle b = billet();
        entete.ajuster(b.height);
        talon.setBounds(b.x + b.width - TALON + 46, b.y + 1, TALON - 92, b.height - 2);   // son fond blanc ne touche pas le bord du billet
    }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        Dessins.lisser(g);
        Dessins.table(g, getWidth(), getHeight());

        Rectangle b = billet();
        int marge = 2 * Dessins.MARGE_OMBRE, pli = b.x + b.width - TALON;
        g.drawImage(OMBRE, b.x - marge, b.y - marge + 14, b.width + 2 * marge, b.height + 2 * marge, null);

        Area billet = new Area(Dessins.arrondi(b.x, b.y, b.width, b.height, 20));
        billet.subtract(new Area(Dessins.rond(pli, b.y, 17)));
        billet.subtract(new Area(Dessins.rond(pli, b.y + b.height, 17)));
        g.setColor(Color.WHITE);
        g.fill(billet);

        billet.intersect(new Area(new Rectangle(b.x, b.y, pli - b.x, b.height)));
        g.setPaint(new TexturePaint(ILLUSTRATION, new Rectangle(b.x, b.y, LARGEUR - TALON, HAUTEUR)));
        g.fill(billet);

        g.setColor(new Color(0xB4BEC9));
        g.setStroke(new BasicStroke(2, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1, new float[] {7, 7}, 0));
        g.draw(new Line2D.Double(pli, b.y + 27, pli, b.y + b.height - 27));
        g.dispose();
    }

    /** Le nom du jeu, en haut du talon ; il se réduit en premier quand la fenêtre est petite. */
    private static class Entete extends JComponent {
        private double echelle = 1;

        void ajuster(int hauteurBillet) {
            echelle = Math.max(.7, Math.min(1, (hauteurBillet - 400) / 240.));
            setPreferredSize(new Dimension(10, (int) (200 * echelle)));
        }

        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            Dessins.lisser(g);
            g.scale(echelle, echelle);
            Dessins.ecrire(g, "UTBM", -2, 88, Theme.TITRE.deriveFont(58f), Theme.ENCRE);
            Dessins.ecrire(g, "EXPRESS", -2, 141, Theme.TITRE.deriveFont(58f), Theme.ENCRE);
            Dessins.ecrire(g, "Le vrai réseau qui relie les trois sites de l’UTBM", 0, 172, Theme.TEXTE.deriveFont(15.5f), Theme.ENCRE_DOUCE);
            Color[] sites = {Theme.BELFORT, Theme.SEVENANS, Theme.MONTBELIARD};
            for (int i = 0; i < sites.length; i++) {
                g.setColor(sites[i]);
                g.fill(Dessins.arrondi(i * 71, 190, 62, 6, 3));
            }
            g.dispose();
        }
    }
}
