package utbmexpress.interfacegraphique;

import java.util.ArrayList;
import java.util.List;
import utbmexpress.modele.Couleur;
import utbmexpress.modele.EtatVisible;
import utbmexpress.modele.EtatVisible.CarteVisible;
import utbmexpress.modele.Plateau;
import utbmexpress.modele.Route;

/** La route que le joueur veut prendre et les cartes qu'il y met, tant qu'il n'a pas validé. */
class Paiement {
    private final Route route;
    private final EtatVisible etat;
    /** Les piles de sa main qui conviennent ; null : ses Pass, s'ils suffisent seuls. */
    private final List<Couleur> couleurs;
    private boolean complet;
    private Couleur couleur;
    private int pass;

    /** S'il n'y a qu'une couleur possible, elle est déjà choisie. */
    Paiement(Route route, EtatVisible etat, Plateau plateau) {
        this.route = route;
        this.etat = etat;
        couleurs = etat.couleursPour(route, plateau);
        if (couleurs.size() == 1 || couleurs.size() == 2 && couleurs.contains(null)) choisir(couleurs.get(0));
    }

    Route getRoute() {
        return route;
    }

    boolean estPossible() {
        return !couleurs.isEmpty();
    }

    /** Vrai quand les cartes à jouer sont choisies. */
    boolean estComplet() {
        return complet;
    }

    /** Vrai si un clic sur cette pile change le paiement. */
    boolean accepte(Couleur pile) {
        return couleurs.contains(pile) || pile == null && complet && etat.compterCartes(null) > 0;
    }

    /** Une couleur est complétée par le moins de Pass possible ; chaque clic sur les Pass en met ensuite un de plus à la place d'une carte. */
    void choisir(Couleur pile) {
        if (!accepte(pile)) return;
        int cases = route.getLongueur();
        if (pile == null && complet && pass < Math.min(cases, etat.compterCartes(null))) {
            pass++;
            return;
        }
        if (!complet || pile != null) couleur = pile;
        pass = couleur == null ? cases : Math.max(0, cases - etat.compterCartes(couleur));
        complet = true;
    }

    /** Le nombre de cartes prises dans cette pile. */
    int cartesDe(Couleur pile) {
        if (!complet) return 0;
        return pile == null ? pass : pile == couleur ? route.getLongueur() - pass : 0;
    }

    /** Les cartes à jouer, telles que l'action les attend. */
    List<Integer> idCartes() {
        List<Integer> cartes = new ArrayList<>(etat.main().stream().filter(carte -> carte.couleur() == null).limit(pass).map(CarteVisible::idCarte).toList());
        if (couleur != null) etat.main().stream().filter(carte -> carte.couleur() == couleur).limit(cartesDe(couleur)).map(CarteVisible::idCarte).forEach(cartes::add);
        return cartes;
    }

    /** « 3 cartes Ligne X et 1 Pass pour 7 points ». */
    @Override public String toString() {
        int cartes = couleur == null ? 0 : cartesDe(couleur);
        String texte = cartes == 0 ? "" : Theme.compter(cartes, "carte") + " " + Theme.nom(couleur);
        if (pass > 0) texte += (cartes == 0 ? "" : " et ") + pass + " Pass";
        return texte + " pour " + Theme.compter(route.points(), "point");
    }
}
