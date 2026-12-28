package utbmexpress.interfacegraphique;

import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import utbmexpress.modele.Couleur;
import utbmexpress.modele.EtatVisible;
import utbmexpress.modele.EtatVisible.CarteVisible;

/**
 * Ce que le joueur peut prendre à droite du plateau : les cinq cartes visibles, la pioche des cartes Ligne, celle des tickets.
 * Une carte visible se désigne par sa place, de 0 à 4.
 */
class PanneauPioches extends PanneauDessine<Integer> {
    static final int PIOCHE = 5, TICKETS = 6;
    /** L'épaisseur des paquets et leur ombre dépassent un peu des places. */
    static final double MARGE = 10;

    private EtatVisible etat;

    void afficher(EtatVisible etat) {
        this.etat = etat;
        redessiner();
    }

    /** Deux colonnes de cartes, puis les tickets sur toute la largeur. */
    static Rectangle2D place(int element) {
        double pasX = Dessins.CARTE_L + 8, pasY = Dessins.CARTE_H + 8;
        if (element == TICKETS) return new Rectangle2D.Double(MARGE, MARGE + 3 * pasY + 8, 178, 74);
        return new Rectangle2D.Double(MARGE + element % 2 * pasX, MARGE + element / 2 * pasY, Dessins.CARTE_L, Dessins.CARTE_H);
    }

    /** D'où vient une carte qui va être prise : sa place parmi les cartes visibles, ou la pioche. */
    int placeDe(CarteVisible carte) {
        int place = etat.cartesVisibles().indexOf(carte);
        return place < 0 ? PIOCHE : place;
    }

    /** La couleur d'une carte visible, null pour un Pass. */
    Couleur couleur(int place) {
        return etat.cartesVisibles().get(place).couleur();
    }

    /** Quand il manque une carte visible, c'est que la pioche est vide : sa place se vide aussi. */
    private boolean estVide(int element) {
        return element != TICKETS && etat.cartesVisibles().size() <= Math.min(element, PIOCHE - 1);
    }

    /** Ce que le joueur ne peut pas prendre maintenant s'estompe ; en 2e carte, les Pass visibles et les tickets. */
    private boolean estEstompe(int element) {
        return etat.aMonTour() && etat.deuxiemeCarte()
                && (element == TICKETS || element < PIOCHE && couleur(element) == null);
    }

    @Override Integer sous(Point2D p) {
        if (etat == null || !etat.estAttendu()) return null;
        for (int element = 0; element <= TICKETS; element++)
            if (place(element).contains(p) && !estVide(element)) return element;
        return null;
    }

    @Override void dessiner(Graphics2D g) {
        if (etat == null) return;
        for (int element = 0; element <= TICKETS; element++) {
            Rectangle2D place = place(element);
            boolean vide = estVide(element), estompe = !vide && estEstompe(element);
            double x = place.getX(), y = place.getY() - (survole() != null && survole() == element && !estompe ? 4 : 0);
            if (vide) Dessins.placeVide(g, x, y, place.getWidth(), place.getHeight());
            else if (element == TICKETS) Dessins.piocheDeTickets(g, x, y, place.getWidth(), place.getHeight());
            else if (element == PIOCHE) Dessins.pioche(g, x, y);
            else Dessins.carte(g, x, y, Dessins.CARTE_L, couleur(element));
            if (estompe) Dessins.estomper(g, new Rectangle2D.Double(x - 2, y - 7, place.getWidth() + 10, place.getHeight() + 14));
        }
    }
}
