package utbmexpress.modele;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Random;

/** Une pile de cartes face cachée et sa défausse. Les mélanges viennent tous du même générateur : une partie peut se rejouer. */
public class Pioche<T extends Carte> {
    private final Deque<T> cartes = new ArrayDeque<>();
    private final List<T> defausse = new ArrayList<>();
    private final Random hasard;

    public Pioche(List<T> cartesInitiales, Random hasard) {
        this.hasard = hasard;
        defausse.addAll(cartesInitiales);
        remelangerDefausse();
    }

    /** La carte du dessus ; quand la pile est vide, la défausse est d'abord mélangée pour en former une nouvelle. */
    public T piocher() {
        if (cartes.isEmpty()) remelangerDefausse();
        return cartes.removeFirst();
    }

    public void defausser(T carte) {
        defausse.add(carte);
    }

    public void remettreDessous(T carte) {
        cartes.addLast(carte);
    }

    /** Vrai s'il ne reste aucune carte, ni dans la pile ni dans la défausse. */
    public boolean estVide() {
        return cartes.isEmpty() && defausse.isEmpty();
    }

    private void remelangerDefausse() {
        Collections.shuffle(defausse, hasard);
        cartes.addAll(defausse);
        defausse.clear();
    }
}
