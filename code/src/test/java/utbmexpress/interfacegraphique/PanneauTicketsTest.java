package utbmexpress.interfacegraphique;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import utbmexpress.modele.EtatVisible.TicketVisible;
import utbmexpress.modele.Site;
import utbmexpress.modele.TypeSeance;

class PanneauTicketsTest {
    @Test void lesTicketsTiennentDansLeurCadreEtSeDesignentTous() {
        PanneauTickets panneau = new PanneauTickets(false);
        for (int n = 1; n <= 15; n++) {
            List<TicketVisible> tickets = IntStream.range(0, n).mapToObj(i -> new TicketVisible(i, TypeSeance.TD, "Départ", "Arrivée", Site.BELFORT, "Salle", 5, false)).toList();
            panneau.afficher(tickets);
            for (int i = 0; i < n; i++) {
                Rectangle2D place = panneau.place(i);
                assertTrue(place.getMaxY() <= PanneauTickets.MARGE + 122.3, i + " sur " + n);   // la fenêtre finit 7 plus bas
                assertEquals(tickets.get(i), panneau.sous(new Point2D.Double(place.getCenterX(), place.getY() + 3)), i + " sur " + n);
            }
        }
    }
}
