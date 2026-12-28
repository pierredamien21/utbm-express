package utbmexpress.interfacegraphique;

import utbmexpress.modele.Couleur;
import utbmexpress.modele.EtatVisible.TicketVisible;
import utbmexpress.modele.Route;

/** Reçoit les gestes du joueur sur l'écran de partie. */
public interface EcouteurEcran {
    void routeChoisie(Route route);

    void carteVisibleChoisie(int indice);

    void carteCacheeChoisie();

    void ticketsDemandes();

    /** Une pile de sa main ; null : ses Pass. */
    void pileChoisie(Couleur couleur);

    /** L'un des tickets entre lesquels il doit choisir. */
    void ticketChoisi(TicketVisible ticket);

    /** Le bouton principal, dont le texte change avec ce que le joueur est en train de faire. */
    void validationDemandee();

    /** Le second bouton : renoncer à ce qui est commencé, ou quitter la partie. Un clic à côté de la route vue de près fait la même chose. */
    void annulationDemandee();
}
