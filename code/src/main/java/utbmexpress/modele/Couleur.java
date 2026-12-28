package utbmexpress.modele;

/** Les huit lignes du réseau, puis le gris des routes qui se prennent avec n'importe quelle ligne. */
public enum Couleur {
    OPTYMO_1, OPTYMO_2, OPTYMO_3, LIGNE_X, THNS_1, THNS_2, LIGNE_D, TER, GRIS;

    public boolean estUneLigne() {
        return this != GRIS;
    }
}
