package utbmexpress.modele;

/** Une carte à la couleur d'une ligne, ou un Pass, qui remplace n'importe quelle couleur. */
public class CarteLigne extends Carte {
    private final Couleur couleur;

    /** La couleur est null pour un Pass ; ce n'est jamais le gris, réservé aux routes. */
    public CarteLigne(int idCarte, Couleur couleur) {
        super(idCarte);
        if (couleur == Couleur.GRIS) throw new IllegalArgumentException("Il n'existe pas de carte grise");
        this.couleur = couleur;
    }

    public boolean estUnPass() {
        return couleur == null;
    }

    public Couleur getCouleur() {
        return couleur;
    }
}
