package utbmexpress.interfacegraphique;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.NoninvertibleTransformException;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;
import utbmexpress.modele.Couleur;
import utbmexpress.modele.CouleurPion;
import utbmexpress.modele.EtatVisible;
import utbmexpress.modele.EtatVisible.CarteVisible;

/** La main du joueur : une pile par ligne, en éventail, puis ses Pass. Quand elle est cachée, un bandeau dit à qui est le tour. */
class PanneauMain extends PanneauDessine<PanneauMain.Pile> {
    static final double LARGEUR = 740, HAUTEUR = 160;
    /** Le haut des cartes ; une pile choisie monte un peu sur le bord du plateau. */
    private static final double HAUT = 32.5;

    /** Les cartes d'une même couleur, null pour les Pass. */
    record Pile(Couleur couleur, int cartes) { }

    final List<Pile> piles = new ArrayList<>();
    private EtatVisible etat;
    private List<CarteVisible> recues = List.of();
    /** La carte reçue est encore en chemin : sa pile ne la compte pas. */
    private boolean enChemin;
    private Paiement paiement;
    /** Le message à la place de la main, null quand elle est visible. */
    String annonce, precision;
    private CouleurPion joueurAnnonce;

    /** Les cartes que le joueur vient de recevoir font ressortir leur pile. */
    void afficher(EtatVisible etat, List<CarteVisible> recues) {
        this.etat = etat;
        this.recues = recues;
        annonce = null;
        piles.clear();
        for (Couleur couleur : Couleur.values())
            if (etat.compterCartes(couleur) > 0) piles.add(new Pile(couleur, etat.compterCartes(couleur)));
        if (etat.compterCartes(null) > 0) piles.add(new Pile(null, etat.compterCartes(null)));
        payer(null);
    }

    /** Vrai tant que la carte reçue n'est pas arrivée. */
    void attendre(boolean enChemin) {
        this.enChemin = enChemin;
        repaint();
    }

    /** La route en cours de paiement, null s'il n'y en a pas. */
    void payer(Paiement paiement) {
        this.paiement = paiement;
        redessiner();
    }

    /** Un message à la place de la main, avec le bus de ce joueur ; null : aucun en particulier. */
    void annoncer(CouleurPion joueur, String annonce, String precision) {
        joueurAnnonce = joueur;
        this.annonce = annonce;
        this.precision = precision;
        redessiner();
    }

    // ------------------------------------------------------------------ l'éventail

    private double largeurCarte() {
        return Math.min(80, (LARGEUR - 28) / piles.size() - 4);
    }

    /** Le repère d'une pile : l'origine est au milieu du haut de la carte. */
    AffineTransform repere(int i) {
        boolean serre = piles.size() > 6;
        double rang = i - (piles.size() - 1) / 2., pas = Math.min(largeurCarte() + 14, (LARGEUR - 28) / piles.size());
        AffineTransform t = AffineTransform.getTranslateInstance(LARGEUR / 2 + rang * pas,
                HAUT + rang * rang * (serre ? .45 : 1.3) - (ressort(piles.get(i)) ? 12 : 0));
        t.rotate(Math.toRadians(rang * (serre ? .8 : 1.6)));
        return t;
    }

    /** Le repère de la première carte d'une pile : l'origine est au centre de la carte, qui y a sa taille normale. */
    AffineTransform repereDeCarte(Couleur couleur) {
        int i = 0;
        while (piles.get(i).couleur() != couleur) i++;
        AffineTransform t = repere(i);
        t.scale(largeurCarte() / Dessins.CARTE_L, largeurCarte() / Dessins.CARTE_L);
        t.translate(0, Dessins.CARTE_H / 2);
        return t;
    }

    private int cartesArrivees(Pile pile) {
        return enChemin && ressort(pile) ? pile.cartes() - 1 : pile.cartes();
    }

    /** Une pile dont le joueur prend des cartes, ou qui vient d'en recevoir. */
    private boolean ressort(Pile pile) {
        return paiement != null ? paiement.cartesDe(pile.couleur()) > 0 : recues.stream().anyMatch(carte -> carte.couleur() == pile.couleur());
    }

    /** Les piles ne servent qu'à payer une route. */
    @Override Pile sous(Point2D p) {
        if (paiement == null || annonce != null) return null;
        double l = largeurCarte();
        for (int i = 0; i < piles.size(); i++) {
            try {
                if (new Rectangle2D.Double(-l / 2, 0, l, l * Dessins.CARTE_H / Dessins.CARTE_L).contains(repere(i).inverseTransform(p, null))) return piles.get(i);
            } catch (NoninvertibleTransformException impossible) {   // une rotation s'inverse toujours
                throw new IllegalStateException(impossible);
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ dessin

    @Override void dessiner(Graphics2D g) {
        if (annonce != null) {
            dessinerAnnonce(g);
            return;
        }
        for (boolean nombres : new boolean[]{false, true}) {   // les nombres en dernier : une pile cacherait celui de sa voisine
            for (int i = 0; i < piles.size(); i++) {
                if (cartesArrivees(piles.get(i)) == 0) continue;
                Graphics2D q = (Graphics2D) g.create();
                q.transform(repere(i));
                if (nombres) dessinerNombre(q, piles.get(i));
                else dessinerCartes(q, piles.get(i));
                q.dispose();
            }
        }
    }

    /** Une carte, et derrière elle jusqu'à trois autres : l'épaisseur de la pile se voit avant son nombre. */
    private void dessinerCartes(Graphics2D g, Pile pile) {
        double l = largeurCarte(), h = l * Dessins.CARTE_H / Dessins.CARTE_L;
        int derriere = Math.min(cartesArrivees(pile), 4) - 1;
        for (int i = derriere; i > 0; i--) {
            int gris = 233 - 21 * i;
            g.setColor(new Color(gris, gris, gris + 2));
            g.fill(Dessins.arrondi(-l / 2 + 3.6 * i, -3.2 * i, l, h, 9 * l / Dessins.CARTE_L));
            g.setColor(new Color(29, 39, 50, 90));
            g.setStroke(new BasicStroke(.8f));
            g.draw(Dessins.arrondi(-l / 2 + 3.6 * i, -3.2 * i, l, h, 9 * l / Dessins.CARTE_L));
        }
        Dessins.carte(g, -l / 2, 0, l, pile.couleur());
        if (paiement != null && !paiement.accepte(pile.couleur())) {
            Dessins.estomper(g, new Rectangle2D.Double(-l / 2 - 1, -3.2 * derriere - 1, l + 3.6 * derriere + 2, h + 3.2 * derriere + 6));
        }
    }

    /** Le nombre de cartes de la pile, à la couleur du joueur s'il y prend des cartes ou vient d'en recevoir. */
    private void dessinerNombre(Graphics2D g, Pile pile) {
        int prises = paiement == null ? 0 : paiement.cartesDe(pile.couleur()), cartes = cartesArrivees(pile);
        boolean ressort = ressort(pile);
        Dessins.compteur(g, largeurCarte() / 2 - 6, 6, prises > 0 ? prises + "/" + cartes : String.valueOf(cartes),
                ressort ? Theme.couleur(etat.moi()) : Color.WHITE, ressort ? Theme.surPion(etat.moi()) : Theme.ENCRE);
    }

    private void dessinerAnnonce(Graphics2D g) {
        Font grand = Dessins.ajuster(g, annonce, Theme.TITRE.deriveFont(36f), LARGEUR - 130), petit = Dessins.ajuster(g, precision, Theme.TEXTE.deriveFont(16f), LARGEUR - 130);
        double textes = Math.max(Dessins.largeur(g, annonce, grand), Dessins.largeur(g, precision, petit)), bus = joueurAnnonce == null ? 0 : 94;
        double x = (LARGEUR - bus - textes) / 2, y = 90;
        if (joueurAnnonce != null) Dessins.busDuJoueur(g, x + 36, y, 36, joueurAnnonce);
        boolean seule = precision.isEmpty();
        Dessins.ecrire(g, annonce, x + bus, seule ? y + 13 : y + 3, grand, Theme.CLAIR);
        Dessins.ecrire(g, precision, x + bus, y + 29, petit, Theme.CLAIR_DOUX);
    }
}
