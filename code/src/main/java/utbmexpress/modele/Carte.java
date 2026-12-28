package utbmexpress.modele;

/** Ce que toutes les cartes du jeu ont en commun. */
public abstract class Carte {
    private final int idCarte;

    protected Carte(int idCarte) {
        this.idCarte = idCarte;
    }

    public int getIdCarte() {
        return idCarte;
    }
}
