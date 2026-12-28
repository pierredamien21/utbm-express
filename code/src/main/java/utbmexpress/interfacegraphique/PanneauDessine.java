package utbmexpress.interfacegraphique;

import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.NoninvertibleTransformException;
import java.awt.geom.Point2D;
import java.util.Objects;
import java.util.function.Consumer;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/**
 * Un panneau dessiné à la main, dont les éléments se désignent à la souris.
 * Une seule transformation mène du dessin à la fenêtre : elle sert à peindre comme à comprendre les clics.
 *
 * @param <E> ce que l'on peut désigner dans ce panneau
 */
abstract class PanneauDessine<E> extends JPanel {
    private double echelle = 1;
    private Point souris;
    private E survole;
    private Consumer<E> choisi;
    private Consumer<E> designe = element -> { };

    PanneauDessine() {
        super(null);
        setOpaque(false);
        MouseAdapter ecouteur = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                survoler(e.getPoint());
            }

            @Override public void mouseExited(MouseEvent e) {
                survoler(null);
            }

            @Override public void mousePressed(MouseEvent e) {
                // Le second clic d'un double-clic prendrait une carte que le joueur n'a pas encore vue.
                if (!SwingUtilities.isLeftMouseButton(e) || e.getClickCount() != 1) return;
                E element = elementSous(e.getPoint());
                if (element == null) cliquerAilleurs(e.getPoint());
                else if (choisi != null) choisi.accept(element);
            }
        };
        addMouseListener(ecouteur);
        addMouseMotionListener(ecouteur);
    }

    /** Dessine le panneau dans ses propres mesures. */
    abstract void dessiner(Graphics2D g);

    /** L'élément que l'on peut désigner en ce point du dessin, ou null. */
    E sous(Point2D p) {
        return null;
    }

    void quandChoisi(Consumer<E> ecouteur) {
        choisi = ecouteur;
    }

    /** Prévient à chaque changement de l'élément sous la souris ; null : il n'y en a plus. */
    void quandSurvole(Consumer<E> ecouteur) {
        designe = ecouteur;
    }

    /** À l'échelle 1, un pixel du dessin vaut un pixel de la fenêtre. */
    void agrandir(double echelle) {
        this.echelle = echelle;
    }

    /** Du dessin à la fenêtre. */
    AffineTransform versFenetre() {
        return AffineTransform.getScaleInstance(echelle, echelle);
    }

    /** Où est la souris dans le dessin, null si elle est ailleurs. */
    Point2D souris() {
        return souris == null ? null : versDessin(souris);
    }

    /** L'élément sous la souris, ou null. */
    E survole() {
        return survole;
    }

    /** À appeler quand le dessin change : l'élément sous la souris n'est peut-être plus le même. */
    void redessiner() {
        survoler(souris);
        repaint();
    }

    /** Le panneau change d'écran : la souris n'est plus là où il l'a vue. */
    @Override public void addNotify() {
        super.addNotify();
        survoler(null);
    }

    /** La souris vient de bouger, ou le dessin de changer sous elle. */
    void sourisDeplacee() { }

    /** Un clic qui ne désigne rien, en ce point de la fenêtre. */
    void cliquerAilleurs(Point p) { }

    private void survoler(Point souris) {
        this.souris = souris;
        E element = souris == null ? null : elementSous(souris);
        sourisDeplacee();
        setCursor(Cursor.getPredefinedCursor(element == null || choisi == null ? Cursor.DEFAULT_CURSOR : Cursor.HAND_CURSOR));
        if (Objects.equals(element, survole)) return;
        survole = element;
        designe.accept(element);
        repaint();
    }

    /** L'élément touché en ce point de la fenêtre, ou null. */
    E elementSous(Point p) {
        return sous(versDessin(p));
    }

    private Point2D versDessin(Point p) {
        try {
            return versFenetre().inverseTransform(p, null);
        } catch (NoninvertibleTransformException impossible) {   // il faudrait un panneau de taille nulle
            throw new IllegalStateException(impossible);
        }
    }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        Dessins.lisser(g);
        g.transform(versFenetre());   // jamais setTransform, qui effacerait la place du panneau et l'échelle de l'écran
        dessiner(g);
        g.dispose();
    }
}
