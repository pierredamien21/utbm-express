package utbmexpress.modele;

import java.util.List;

/**
 * Ce qu'un joueur peut faire une fois la partie lancée. Une action ne donne que des identifiants.
 * La réponse arrive par EcouteurPartie : un nouvel état, ou la raison du refus.
 */
public interface ActionsJoueur {
    void choisirTicketsDeDepart(List<Integer> idTickets);

    void prendreCarteVisible(int indice);

    void prendreCarteCachee();

    void prendreRoute(int idRoute, List<Integer> idCartes);

    void piocherTickets();

    void validerTickets(List<Integer> idTickets);

    void quitter();
}
