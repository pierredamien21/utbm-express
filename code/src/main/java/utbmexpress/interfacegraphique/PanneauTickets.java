package utbmexpress.interfacegraphique;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.Collection;
import java.util.List;
import utbmexpress.modele.EtatVisible.TicketVisible;

/** Les tickets mission du joueur, les uns sous les autres ; ou ceux entre lesquels il doit choisir, posés en grand sur un plateau sombre. */
class PanneauTickets extends PanneauDessine<TicketVisible> {
    static final double MARGE = 8, LARGEUR = 300, HAUTEUR = 122.2, CHOIX_L = 164, CHOIX_H = 92;

    private final boolean aChoisir;
    List<TicketVisible> tickets = List.of();
    private Collection<Integer> gardes = List.of();

    PanneauTickets(boolean aChoisir) {
        this.aChoisir = aChoisir;
    }

    void afficher(List<TicketVisible> tickets) {
        this.tickets = tickets;
        gardes = List.of();
        redessiner();
    }

    /** Les identifiants des tickets que le joueur garde ou, parmi les siens, de celui qu'il a épinglé. */
    void cocher(Collection<Integer> gardes) {
        this.gardes = List.copyOf(gardes);
        repaint();
    }

    /** Jusqu'à trois tickets ont leur taille normale ; ensuite ils se resserrent, puis se recouvrent. */
    Rectangle2D place(int i) {
        if (aChoisir) return new Rectangle2D.Double(MARGE, MARGE + i * (CHOIX_H + MARGE), CHOIX_L, CHOIX_H);
        int n = tickets.size();
        double h = Math.max(15.5, .84 * Math.min(43, HAUTEUR / (n - .16))), pas = Math.min(43, (HAUTEUR - h) / (n - 1));
        return new Rectangle2D.Double(MARGE, MARGE + i * pas, LARGEUR, h);
    }

    @Override TicketVisible sous(Point2D p) {
        for (int i = tickets.size() - 1; i >= 0; i--)   // le dernier recouvre les autres
            if (place(i).contains(p)) return tickets.get(i);
        return null;
    }

    @Override void dessiner(Graphics2D g) {
        if (aChoisir) {
            g.setColor(Theme.TABLE_CLAIRE);
            g.fill(Dessins.arrondi(0, 0, CHOIX_L + 2 * MARGE, tickets.size() * (CHOIX_H + MARGE) + MARGE, 12));
        }
        for (int i = 0; i < tickets.size(); i++) dessiner(g, i);
        for (int i = 0; i < tickets.size(); i++) if (gardes.contains(tickets.get(i).idCarte())) dessiner(g, i);   // au premier plan, donc lisible en entier
        if (survole() != null) dessiner(g, tickets.indexOf(survole()));
    }

    void dessiner(Graphics2D g, int i) {
        Rectangle2D place = place(i);
        TicketVisible ticket = tickets.get(i);
        if (aChoisir) Dessins.ticketAChoisir(g, place, ticket, gardes.contains(ticket.idCarte()));
        else Dessins.ticket(g, place, ticket, ticket.reussi() ? true : null);
        if (!aChoisir && gardes.contains(ticket.idCarte())) {
            g.setColor(Theme.CLAIR);
            g.setStroke(new BasicStroke(2.5f));
            g.draw(Dessins.arrondi(place.getX() - 4, place.getY() - 4, place.getWidth() + 8, place.getHeight() + 8, 11));
        }
    }
}
