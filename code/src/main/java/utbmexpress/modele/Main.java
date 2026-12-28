package utbmexpress.modele;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Les cartes Ligne et les tickets mission d'un joueur, que lui seul peut voir. */
public class Main {
    private final List<CarteLigne> cartesLigne = new ArrayList<>();
    private final List<TicketMission> tickets = new ArrayList<>();

    public Main() { }

    public void ajouterCarteLigne(CarteLigne carte) {
        cartesLigne.add(carte);
    }

    public void retirerCartesLigne(List<CarteLigne> cartes) {
        cartesLigne.removeAll(cartes);
    }

    public void ajouterTicket(TicketMission ticket) {
        tickets.add(ticket);
    }

    public List<CarteLigne> getCartesLigne() {
        return Collections.unmodifiableList(cartesLigne);
    }

    public List<TicketMission> getTickets() {
        return Collections.unmodifiableList(tickets);
    }

    /** Le nombre de cartes de cette couleur ; null compte les Pass. */
    public int compterCartes(Couleur couleur) {
        return (int) cartesLigne.stream().filter(carte -> carte.getCouleur() == couleur).count();
    }
}
