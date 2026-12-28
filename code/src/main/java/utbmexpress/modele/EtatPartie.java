package utbmexpress.modele;

/** Les étapes d'une partie, dans l'ordre. */
public enum EtatPartie {
    /** La salle est ouverte ; il manque encore des joueurs. */
    CREEE,
    /** Les cartes sont distribuées ; chacun choisit ses tickets de départ. */
    MISE_EN_PLACE,
    EN_COURS,
    /** Un joueur n'a presque plus de pions : chacun joue une dernière fois. */
    DERNIER_TOUR,
    TERMINEE
}
