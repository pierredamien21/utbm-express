package utbmexpress.interfacegraphique;

import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;
import utbmexpress.modele.EtatVisible.JoueurVisible;
import utbmexpress.modele.EtatVisible.TicketVisible;

/** Les tickets d'un joueur à la fin de la partie, sur deux colonnes : de dos, puis retournés l'un après l'autre. */
class PanneauTicketsReveles extends PanneauTickets {
    static final double LARGEUR_TOTALE = 2 * LARGEUR + 20 + 2 * MARGE, HAUTEUR_TOTALE = 236;
    private static final double TETE = 30, PLACE = 190;

    private final boolean comptes;
    String titre = "";
    /** Les tickets déjà retournés ; à 2,4, le troisième est en train de tourner. */
    private double retournes;

    /** Un ticket compté porte sur son talon ce qu'il est devenu. */
    PanneauTicketsReveles(boolean comptes) {
        super(false);
        this.comptes = comptes;
    }

    /** Les tickets de ce joueur, dont les premiers sont retournés ; null : aucun joueur. */
    void afficher(JoueurVisible joueur, double retournes) {
        titre = joueur == null ? "" : "Tickets de " + joueur.pseudo() + (comptes ? "" : ", non comptés");
        this.retournes = retournes;
        afficher(joueur == null ? List.of() : joueur.tickets());
    }

    /** Jusqu'à quatre tickets, ils sont grands ; ensuite ils tiennent sur une ligne, se resserrent, puis se recouvrent. */
    @Override Rectangle2D place(int i) {
        int lignes = (tickets.size() + 1) / 2;
        double h = lignes <= 2 ? 88 : Math.max(15.5, .84 * Math.min(44, PLACE / (lignes - .16)));
        double pas = lignes <= 2 ? 100 : Math.min(44, (PLACE - h) / (lignes - 1));
        return new Rectangle2D.Double(MARGE + i % 2 * (LARGEUR + 20), TETE + i / 2 * pas, LARGEUR, h);
    }

    @Override TicketVisible sous(Point2D p) {
        TicketVisible ticket = super.sous(p);
        return ticket != null && tickets.indexOf(ticket) + 1 <= retournes ? ticket : null;
    }

    @Override void dessiner(Graphics2D g) {
        Dessins.ecrire(g, titre, MARGE, 15, Theme.TITRE.deriveFont(17f), Theme.CLAIR);
        super.dessiner(g);
    }

    /** Un ticket qui tourne se rétrécit jusqu'à la tranche, puis s'élargit sur son autre face. */
    @Override void dessiner(Graphics2D g, int i) {
        double tour = Math.max(0, Math.min(1, retournes - i));
        Rectangle2D place = place(i);
        Graphics2D q = (Graphics2D) g.create();
        q.translate(place.getCenterX(), 0);
        q.scale(Math.max(.001, Math.abs(Math.cos(Math.PI * tour))), 1);
        q.translate(-place.getCenterX(), 0);
        if (tour < .5) Dessins.dosDeTicket(q, place);
        else Dessins.ticket(q, place, tickets.get(i), comptes ? tickets.get(i).reussi() : null);
        q.dispose();
    }
}
