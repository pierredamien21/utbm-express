package utbmexpress.interfacegraphique;

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import javax.swing.JComponent;
import utbmexpress.modele.Couleur;

/** La carte qui vient d'être prise, pendant qu'elle glisse jusqu'à celui qui l'a prise. Elle n'écoute pas la souris : les clics passent au travers. */
class CarteEnVol extends JComponent {
    private final double[] depart = new double[6], arrivee = new double[6];
    private Couleur couleur;
    /** Tirée de la pioche, la carte est d'abord vue de dos ; elle le reste quand c'est un autre joueur qui la prend. */
    private boolean cachee, secrete;
    private double avancement;

    /** Chaque place est le repère de la carte dans la fenêtre : l'origine est au centre de la carte, qui y a sa taille normale. */
    void partir(Couleur couleur, boolean cachee, boolean secrete, AffineTransform depart, AffineTransform arrivee) {
        this.couleur = couleur;
        this.cachee = cachee;
        this.secrete = secrete;
        depart.getMatrix(this.depart);
        arrivee.getMatrix(this.arrivee);
    }

    void avancer(double avancement) {
        this.avancement = avancement;
        setBounds(repere().createTransformedShape(new Rectangle2D.Double(-Dessins.CARTE_L / 2 - 2, -Dessins.CARTE_H / 2 - 4, Dessins.CARTE_L + 4, Dessins.CARTE_H + 8)).getBounds());
        repaint();
    }

    private AffineTransform repere() {
        double part = Animation.part(avancement, 0, 1);
        double[] repere = new double[6];
        for (int i = 0; i < 6; i++) repere[i] = Animation.entre(depart[i], arrivee[i], part);
        return new AffineTransform(repere);
    }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        Dessins.lisser(g);
        g.translate(-getX(), -getY());
        g.transform(repere());
        double retournee = secrete ? 0 : cachee ? Animation.part(avancement, .1, .6) : 1;
        g.scale(Math.max(.02, Math.abs(2 * retournee - 1)), 1);
        if (retournee < .5) Dessins.dosDeCarte(g, -Dessins.CARTE_L / 2, -Dessins.CARTE_H / 2);
        else Dessins.carte(g, -Dessins.CARTE_L / 2, -Dessins.CARTE_H / 2, Dessins.CARTE_L, couleur);
        g.dispose();
    }
}
