package utbmexpress.modele;

/** Reçoit les nouvelles de la partie, toujours dans le thread de l'interface. */
public interface EcouteurPartie {
    void etatRecu(EtatVisible etat);

    void actionRefusee(String raison);
}
