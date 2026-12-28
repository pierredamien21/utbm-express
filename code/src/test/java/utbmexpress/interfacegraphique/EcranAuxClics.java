package utbmexpress.interfacegraphique;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.stream.Collectors;
import utbmexpress.JeuSansFenetre;
import utbmexpress.donnees.ChargeurDonnees;
import utbmexpress.modele.ActionRefuseeException;
import utbmexpress.modele.ActionsLocales;
import utbmexpress.modele.CarteLigne;
import utbmexpress.modele.Couleur;
import utbmexpress.modele.EtatVisible;
import utbmexpress.modele.Joueur;
import utbmexpress.modele.Main;
import utbmexpress.modele.Partie;
import utbmexpress.modele.Plateau;

/** L'écran d'une partie, partagé par tous les joueurs ou réservé à l'un d'eux. Avant de l'ouvrir, un test prépare la partie comme il veut. */
class EcranAuxClics extends EcranSansFenetre {
    final Plateau plateau = donnees.getPlateau();
    final Partie partie;
    ControleurPartie controleur;
    /** Le seul joueur de ce poste ; null quand ils le partagent. */
    private Joueur moi;
    /** Le jeu autour de l'écran de partie : ce qu'il montre une fois la partie finie. */
    final JeuSansFenetre fenetre = new JeuSansFenetre();

    EcranAuxClics(long graine, String... pseudos) throws ActionRefuseeException {
        this(new ChargeurDonnees(), graine, pseudos);
    }

    private EcranAuxClics(ChargeurDonnees donnees, long graine, String... pseudos) throws ActionRefuseeException {
        super(new EcranPartie(donnees.getPlateau(), donnees.getPositions(), donnees.getCotes()), donnees);
        partie = new Partie(plateau, donnees.getCartesLigne(), donnees.getTickets(), graine);
        partie.initialiserPartie(pseudos.length);
        for (String pseudo : pseudos) partie.ajouterJoueur(pseudo);
    }

    /** Chacun garde ses trois tickets de départ : le premier tour commence. */
    EcranAuxClics choisirLesTickets() throws ActionRefuseeException {
        for (Joueur joueur : partie.getJoueurs()) partie.choisirTicketsDeDepart(joueur, joueur.getTicketsProposes());
        return this;
    }

    /** Remplace la main d'un joueur ; null est un Pass. */
    EcranAuxClics donner(int joueur, Couleur... couleurs) {
        Main main = partie.getJoueurs().get(joueur).getMain();
        main.retirerCartesLigne(List.copyOf(main.getCartesLigne()));
        for (int i = 0; i < couleurs.length; i++) main.ajouterCarteLigne(new CarteLigne(1000 + 100 * joueur + i, couleurs[i]));
        return this;
    }

    /** L'écran annonce le joueur attendu, qui n'a pas encore demandé sa main. La pause est le temps laissé à chacun pour voir ce qu'il a pris. */
    EcranAuxClics ouvrir(int pause) {
        controleur = new ControleurPartie(ecran, plateau, pause, fenetre);
        ActionsLocales actions = new ActionsLocales(partie, controleur);
        controleur.agirPar(actions);
        fenetre.montrer(ecran, () -> null, controleur::arreter);
        actions.commencer();
        return this;
    }

    /** L'écran d'un seul joueur, comme en ligne, ou de l'hôte qui ne joue pas (-1). Ce que font les autres se joue directement sur la partie, puis s'annonce par informer(). */
    EcranAuxClics ouvrirPour(int joueur, int pause) {
        moi = joueur < 0 ? null : partie.getJoueurs().get(joueur);
        partie.genererNumeroSalle();
        controleur = new ControleurPartie(ecran, plateau, pause, fenetre);
        controleur.agirPar(new ActionsLocales(partie, moi, controleur));
        fenetre.montrer(ecran, () -> null, controleur::arreter);
        informer();
        return this;
    }

    /** Ce poste reçoit l'état de la partie, comme tous les autres après chaque action. */
    void informer() {
        controleur.etatRecu(EtatVisible.pour(moi, partie));
    }

    // ------------------------------------------------------------------ la partie derrière l'écran

    Joueur courant() {
        return partie.getJoueurCourant();
    }

    /** Tout ce que les joueurs peuvent voir de la partie, mains comprises. */
    String photo() {
        return partie.getJoueurs().stream().map(joueur -> EtatVisible.pour(joueur, partie).toString()).collect(Collectors.joining("\n"));
    }

    /** Le geste est refusé pour cette raison, et rien n'a changé dans la partie. */
    void assertRefus(String raison, Runnable geste) {
        String avant = photo();
        geste.run();
        assertEquals(raison, refus());
        assertEquals(avant, photo());
    }
}
