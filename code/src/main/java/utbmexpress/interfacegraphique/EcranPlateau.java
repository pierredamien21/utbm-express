package utbmexpress.interfacegraphique;

import com.formdev.flatlaf.FlatClientProperties;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import javax.swing.JButton;
import javax.swing.JPanel;

/** Un écran où le plateau est posé sur la table : tout est mesuré dans une fenêtre de 1280 × 720, puis agrandi ou réduit à la même échelle. */
abstract class EcranPlateau extends JPanel {
    private static final double LARGEUR = 1280, HAUTEUR = 720;

    final PanneauPlateau plateau;
    private BufferedImage table;

    EcranPlateau(PanneauPlateau plateau) {
        super(null);
        this.plateau = plateau;
        setPreferredSize(new Dimension((int) LARGEUR, (int) HAUTEUR));
    }

    /** Un bouton blanc sur la table, pour l'action principale. */
    static JButton boutonClair() {
        JButton bouton = new JButton();
        bouton.putClientProperty(FlatClientProperties.STYLE, "background: #FFFFFF; foreground: #1D2732; hoverBackground: #DDE4EC; pressedBackground: #C3CBD4;"
                + "borderWidth: 0; focusWidth: 0; arc: 16");
        bouton.setMargin(new Insets(0, 4, 0, 4));
        bouton.setMultiClickThreshhold(500);   // le second clic d'un double-clic tomberait sur l'action suivante
        return bouton;
    }

    double echelle() {
        return Math.min(getWidth() / LARGEUR, getHeight() / HAUTEUR);
    }

    /** Place un composant d'après ses mesures. Les deux parts, de 0 à 1, disent combien d'espace libre reste à sa gauche et au-dessus de lui. */
    void placer(Component c, double x, double y, double l, double h, double partX, double partY) {
        double e = echelle(), gauche = (getWidth() - LARGEUR * e) * partX, haut = (getHeight() - HAUTEUR * e) * partY;
        int x1 = (int) Math.round(gauche + x * e), y1 = (int) Math.round(haut + y * e);
        c.setBounds(x1, y1, (int) Math.round(gauche + (x + l) * e) - x1, (int) Math.round(haut + (y + h) * e) - y1);
        if (c instanceof PanneauDessine<?> panneau) panneau.agrandir(e);
    }

    /** Des panneaux se recouvrent : quand l'un change, Swing redessine aussi ceux qui sont posés sur lui. */
    @Override public boolean isOptimizedDrawingEnabled() {
        return false;
    }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics;
        double ecran = g.getTransform().getScaleX();
        if (table == null || table.getWidth() != (int) Math.ceil(getWidth() * ecran) || table.getHeight() != (int) Math.ceil(getHeight() * ecran)) {
            table = Dessins.calque(getWidth(), getHeight(), ecran, this::dessinerTable);
        }
        g.drawImage(table, AffineTransform.getScaleInstance(1 / ecran, 1 / ecran), null);
    }

    /** La table, le réseau qui s'y prolonge presque ton sur ton, et l'ombre du plateau. */
    private void dessinerTable(Graphics2D g) {
        Dessins.table(g, getWidth(), getHeight());
        double e = echelle(), l = getWidth(), h = getHeight();
        g.setColor(new Color(51, 67, 90, 51));
        g.setStroke(new BasicStroke((float) (26 * e), BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        Path2D lignes = new Path2D.Double();
        lignes.moveTo(-20, h - 192 * e);
        lignes.lineTo(120 * e, h - 192 * e);
        lignes.lineTo(360 * e, h + 48 * e);
        lignes.moveTo(l + 20 * e, h - 282 * e);
        lignes.lineTo(l - 100 * e, h - 162 * e);
        lignes.lineTo(l - 100 * e, h + 20);
        g.draw(lignes);

        Rectangle b = plateau.getBounds();
        int marge = 2 * Dessins.MARGE_OMBRE;
        g.drawImage(Dessins.ombre(b.width, b.height), b.x - marge, b.y - marge + 14, b.width + 2 * marge, b.height + 2 * marge, null);
    }
}
