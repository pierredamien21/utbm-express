package utbmexpress.modele;

import java.util.List;

/**
 * Les actions faites sur le poste où se trouve la partie : les identifiants y redeviennent des objets, et tout va directement à Partie.
 * À plusieurs sur ce poste, on agit toujours pour celui qui doit jouer.
 */
public class ActionsLocales implements ActionsJoueur {
    private interface Action {
        void executer() throws ActionRefuseeException;
    }

    private final Partie partie;
    private final EcouteurPartie ecran;
    /** Vrai quand tous les joueurs se passent le même écran. */
    private final boolean ecranPartage;
    /** Celui dont l'écran montre la main. */
    private Joueur joueur;

    /** Pour tous les joueurs, réunis sur ce poste. */
    public ActionsLocales(Partie partie, EcouteurPartie ecran) {
        this(partie, null, ecran, true);
    }

    /** Pour ce joueur seulement : chacun a son poste. */
    public ActionsLocales(Partie partie, Joueur joueur, EcouteurPartie ecran) {
        this(partie, joueur, ecran, false);
    }

    private ActionsLocales(Partie partie, Joueur joueur, EcouteurPartie ecran, boolean ecranPartage) {
        this.partie = partie;
        this.joueur = joueur;
        this.ecran = ecran;
        this.ecranPartage = ecranPartage;
    }

    /** Sur un écran partagé : la table, que tous peuvent voir, puis la main du premier joueur. */
    public void commencer() {
        envoyer();
        joueur = joueurAttendu();
        envoyer();
    }

    @Override public void choisirTicketsDeDepart(List<Integer> idTickets) {
        jouer(() -> partie.choisirTicketsDeDepart(joueur, parmi(joueur.getTicketsProposes(), idTickets)));
    }

    @Override public void prendreCarteVisible(int indice) {
        jouer(() -> partie.prendreCarteVisible(indice));
    }

    @Override public void prendreCarteCachee() {
        jouer(partie::prendreCarteCachee);
    }

    @Override public void prendreRoute(int idRoute, List<Integer> idCartes) {
        jouer(() -> partie.prendreRoute(route(idRoute), parmi(joueur.getMain().getCartesLigne(), idCartes)));
    }

    @Override public void piocherTickets() {
        jouer(partie::piocherTickets);
    }

    @Override public void validerTickets(List<Integer> idTickets) {
        jouer(() -> partie.validerTickets(parmi(joueur.getTicketsProposes(), idTickets)));
    }

    @Override public void quitter() {
        jouer(() -> partie.retirerJoueur(joueur));
    }

    /** Le joueur voit d'abord ce que son action a donné ; si son tour est fini, l'écran partagé reçoit ensuite la main du suivant. */
    private void jouer(Action action) {
        try {
            if (estLeTourDUnAutre()) throw new ActionRefuseeException("Ce n'est pas votre tour");
            action.executer();
        } catch (ActionRefuseeException refus) {
            ecran.actionRefusee(refus.getMessage());
            return;
        }
        envoyer();
        Joueur suivant = joueurAttendu();
        if (suivant == joueur) return;
        joueur = suivant;
        envoyer();
    }

    /** Avant le premier tour, tous choisissent leurs tickets en même temps. */
    private boolean estLeTourDUnAutre() {
        return (partie.getEtat() == EtatPartie.EN_COURS || partie.getEtat() == EtatPartie.DERNIER_TOUR) && partie.getJoueurCourant() != joueur;
    }

    private void envoyer() {
        ecran.etatRecu(EtatVisible.pour(joueur, partie));
    }

    /** Celui qui a des tickets à choisir, sinon le joueur courant ; la partie finie, plus personne n'est attendu. */
    private Joueur joueurAttendu() {
        if (!ecranPartage || partie.getEtat() == EtatPartie.TERMINEE) return joueur;
        return partie.getJoueurs().stream().filter(j -> !j.getTicketsProposes().isEmpty()).findFirst().orElseGet(partie::getJoueurCourant);
    }

    private Route route(int idRoute) throws ActionRefuseeException {
        for (Route route : partie.getPlateau().getRoutes())
            if (route.getIdRoute() == idRoute) return route;
        throw new ActionRefuseeException("Cette route n'existe pas");
    }

    /** Un identifiant inconnu est laissé de côté : Partie refusera s'il manque une carte. */
    private static <T extends Carte> List<T> parmi(List<T> cartes, List<Integer> identifiants) {
        return cartes.stream().filter(carte -> identifiants.contains(carte.getIdCarte())).toList();
    }
}
