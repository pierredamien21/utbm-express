package utbmexpress.interfacegraphique;

import java.util.function.DoubleConsumer;
import javax.swing.Timer;

/** Un mouvement à l'écran, environ soixante images par seconde. Une seule animation à la fois : la suivante termine celle qui est en cours. */
class Animation {
    /** Windows compte le temps par pas de 15,6 millisecondes : une attente de 10 y donne une image à chaque pas, une attente de 16 une image sur deux. */
    private final Timer horloge = new Timer(10, e -> avancer());
    private long debut;
    private int duree;
    private DoubleConsumer dessin;
    /** Ce qui suit le mouvement ; null quand rien ne bouge. */
    private Runnable suite;

    /** Appelle dessin avec un avancement qui va de 0 à 1 pendant cette durée, puis la suite. Une durée nulle va tout de suite à la fin. */
    void jouer(int millisecondes, DoubleConsumer dessin, Runnable suite) {
        finir();
        this.dessin = dessin;
        this.suite = suite;
        duree = millisecondes;
        debut = 0;
        if (duree == 0) {
            finir();
        } else {
            dessin.accept(0);
            horloge.start();
        }
    }

    private void avancer() {
        if (debut == 0) debut = System.nanoTime();   // la première image est à l'écran : si elle a été longue à dessiner, le mouvement n'y perd rien
        double avancement = (System.nanoTime() - debut) / 1e6 / duree;
        if (avancement < 1) dessin.accept(avancement);
        else finir();
    }

    /** Montre tout de suite la fin du mouvement. */
    void finir() {
        if (suite == null) return;
        horloge.stop();
        Runnable apres = suite;
        suite = null;
        dessin.accept(1);
        apres.run();
    }

    // ------------------------------------------------------------------ de quoi décrire un mouvement

    /** La part de l'avancement comprise entre ces deux bornes, de 0 à 1 : un départ doux, une arrivée douce. */
    static double part(double avancement, double debut, double fin) {
        double t = Math.max(0, Math.min(1, (avancement - debut) / (fin - debut)));
        return t * t * (3 - 2 * t);
    }

    static double entre(double depart, double arrivee, double part) {
        return depart + (arrivee - depart) * part;
    }
}
