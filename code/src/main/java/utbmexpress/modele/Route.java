package utbmexpress.modele;

/** Une voie entre deux lieux. Une route double est faite de deux objets Route, entre les mêmes lieux. */
public class Route {
    /** Les points d'une route, selon sa longueur de 1 à 6 cases. */
    private static final int[] POINTS = {1, 2, 4, 7, 10, 15};

    private final int idRoute;
    private final Lieu depart;
    private final Lieu arrivee;
    private final Couleur couleur;
    private final int longueur;
    private final boolean aPied;
    private Joueur proprietaire;

    public Route(int idRoute, Lieu depart, Lieu arrivee, Couleur couleur, int longueur, boolean aPied) {
        this.idRoute = idRoute;
        this.depart = depart;
        this.arrivee = arrivee;
        this.couleur = couleur;
        this.longueur = longueur;
        this.aPied = aPied;
    }

    public int getIdRoute() {
        return idRoute;
    }

    public Lieu getDepart() {
        return depart;
    }

    public Lieu getArrivee() {
        return arrivee;
    }

    public Couleur getCouleur() {
        return couleur;
    }

    public int getLongueur() {
        return longueur;
    }

    /** Le joueur qui a pris la route, null tant qu'elle est libre. */
    public Joueur getProprietaire() {
        return proprietaire;
    }

    /** Vrai si ce lieu est l'une des deux extrémités. */
    public boolean touche(Lieu lieu) {
        return lieu.equals(depart) || lieu.equals(arrivee);
    }

    public Lieu autreExtremite(Lieu lieu) {
        return lieu.equals(depart) ? arrivee : depart;
    }

    public int points() {
        return POINTS[longueur - 1];
    }

    public boolean estLibre() {
        return proprietaire == null;
    }

    public boolean estAPied() {
        return aPied;
    }

    public void attribuer(Joueur joueur) {
        proprietaire = joueur;
    }
}
