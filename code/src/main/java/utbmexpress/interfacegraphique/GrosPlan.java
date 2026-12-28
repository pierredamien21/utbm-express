package utbmexpress.interfacegraphique;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.font.FontRenderContext;
import java.awt.geom.AffineTransform;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import utbmexpress.modele.Lieu;
import utbmexpress.modele.Plateau;
import utbmexpress.modele.Route;

/**
 * Une route vue de près, à un moment de la plongée : à la fin, on ne voit plus qu'elle, ses deux lieux et leurs noms en grand.
 * Sauf mention contraire, les longueurs sont en pixels de l'image du plateau.
 */
class GrosPlan {
    /** Au plus près, tout est 5,2 fois plus grand : une route d'une seule case ne remplit pas le cadre. */
    private static final double MAXIMUM = 5.2;
    /** Le rayon d'un arrêt ou d'un bâtiment, et celui d'un arrêt de l'UTBM. */
    private static final double RAYON = 19, RAYON_UTBM = 29;

    private final Route route;
    private final int cote;
    private final Plateau plateau;
    /** La place du réseau dans la fenêtre, et le chemin de l'image à la fenêtre avant de s'approcher. */
    private final Rectangle2D cadre;
    private final AffineTransform versFenetre;
    /** La part du chemin déjà faite : 0, tout le plateau ; 1, la route seule. */
    private final double part;
    /** Les deux lieux et leurs places sur l'image, le plus haut d'abord. */
    private final List<Lieu> lieux;
    private final List<Point2D> places;
    private final Font police;
    /** Dans la fenêtre, de ce que montre le plateau entier à ce que montre la vue. */
    private final AffineTransform zoom;

    GrosPlan(Route route, int cote, Plateau plateau, Map<String, Point2D> positions, AffineTransform versFenetre, Rectangle2D cadre, double approche) {
        this.route = route;
        this.cote = cote;
        this.plateau = plateau;
        this.versFenetre = versFenetre;
        this.cadre = cadre;
        part = Animation.part(approche, 0, 1);
        Lieu depart = route.getDepart(), arrivee = route.getArrivee();
        lieux = positions.get(depart.getId()).getY() <= positions.get(arrivee.getId()).getY() ? List.of(depart, arrivee) : List.of(arrivee, depart);
        places = lieux.stream().map(lieu -> positions.get(lieu.getId())).toList();
        police = Theme.TITRE.deriveFont((float) (63 * versFenetre.getScaleX()));
        zoom = zoomer();
    }

    /** Aussi près que possible, à condition que les deux lieux et leurs noms tiennent dans le cadre. */
    private AffineTransform zoomer() {
        double pixel = versFenetre.getScaleX(), demiA = largeur(lieux.get(0)) / 2, demiB = largeur(lieux.get(1)) / 2;
        Point2D a = versFenetre.transform(places.get(0), null), b = versFenetre.transform(places.get(1), null);
        double enLargeur = (cadre.getWidth() - demiA - demiB - 140 * pixel) / Math.max(1, Math.abs(b.getX() - a.getX()));
        double enHauteur = (cadre.getHeight() - 252 * pixel) / (b.getY() - a.getY() + (rayon(lieux.get(0)) + rayon(lieux.get(1))) * pixel);
        double maximum = Math.min(MAXIMUM, Math.min(enLargeur, enHauteur)), echelle = Math.pow(maximum, part);

        // À l'arrivée, le milieu de la route est au milieu du cadre, ou un peu à côté si un nom est plus long que l'autre. D'ici là, un seul point ne bouge pas.
        double x = cadre.getCenterX() + (demiA - demiB) / 2 * Math.signum(b.getX() - a.getX()), y = cadre.getCenterY();
        double fixeX = (maximum * (a.getX() + b.getX()) / 2 - x) / (maximum - 1), fixeY = (maximum * (a.getY() + b.getY()) / 2 - y) / (maximum - 1);
        return new AffineTransform(echelle, 0, 0, echelle, (1 - echelle) * fixeX, (1 - echelle) * fixeY);
    }

    private double largeur(Lieu lieu) {
        return police.getStringBounds(lieu.getNom(), new FontRenderContext(null, true, true)).getWidth();
    }

    private double rayon(Lieu lieu) {
        return lieu.getSite() == null || estUnBatiment(lieu) ? RAYON : RAYON_UTBM;
    }

    /** Sur un site de l'UTBM, on ne va à un bâtiment qu'à pied ; un arrêt a au moins une ligne. */
    private boolean estUnBatiment(Lieu lieu) {
        return lieu.getSite() != null && plateau.getRoutes().stream().filter(voisine -> voisine.touche(lieu)).allMatch(Route::estAPied);
    }

    private AffineTransform vue() {
        AffineTransform vue = new AffineTransform(zoom);
        vue.concatenate(versFenetre);
        return vue;
    }

    /** Vrai si ce point de la fenêtre touche la route ou l'un de ses deux lieux. */
    boolean touche(Point2D p) {
        AffineTransform vue = vue();
        Point2D a = vue.transform(places.get(0), null), b = vue.transform(places.get(1), null);
        return Line2D.ptSegDist(a.getX(), a.getY(), b.getX(), b.getY(), p.getX(), p.getY()) < RAYON_UTBM * vue.getScaleX();
    }

    // ------------------------------------------------------------------ dessin

    /**
     * Le plateau s'étire et s'efface pendant que la route devient nette ; les noms arrivent à la fin.
     *
     * @param ensemble tout le plateau, à la résolution de l'écran ; tout près, on ne le voit plus et il peut manquer
     * @param pions    dessine ceux qui sont sur la route, dans les pixels de l'image
     */
    void dessiner(Graphics2D graphics, BufferedImage ensemble, Consumer<Graphics2D> pions) {
        double ecran = graphics.getTransform().getScaleX(), reste = 1 - Animation.part(part, .15, .8), nettete = Animation.part(part, 0, .3);
        Graphics2D g = (Graphics2D) graphics.create();
        g.clip(Dessins.arrondi(cadre.getX(), cadre.getY(), cadre.getWidth(), cadre.getHeight(), PanneauPlateau.COIN * versFenetre.getScaleX()));
        g.setColor(fond());
        g.fill(cadre);

        Graphics2D q = (Graphics2D) g.create();
        q.transform(zoom);
        if (reste > 0) {
            Graphics2D reseau = (Graphics2D) q.create();
            reseau.clip(cadre);   // la piste des scores, tout autour, ne vient pas avec lui
            reseau.setComposite(AlphaComposite.SrcOver.derive((float) reste));
            reseau.drawImage(ensemble, AffineTransform.getScaleInstance(1 / ecran, 1 / ecran), null);
            reseau.dispose();
        }
        q.transform(versFenetre);
        q.setComposite(AlphaComposite.SrcOver.derive((float) nettete));
        Graphics2D voie = (Graphics2D) q.create();
        recentrer(voie);
        dessinerCases(voie);
        pions.accept(voie);
        voie.dispose();
        for (int i = 0; i < 2; i++) dessinerLieu(q, lieux.get(i), places.get(i).getX(), places.get(i).getY());
        q.dispose();

        g.setComposite(AlphaComposite.SrcOver.derive((float) Animation.part(part, .72, 1)));
        nommer(g);
        g.dispose();
    }

    /** Un fond uni, que la couleur de la ligne teinte à peine. */
    private Color fond() {
        Color ligne = Theme.couleur(route.getCouleur());
        double teinte = .1 * part;
        return new Color((int) Animation.entre(255, ligne.getRed(), teinte), (int) Animation.entre(255, ligne.getGreen(), teinte), (int) Animation.entre(255, ligne.getBlue(), teinte));
    }

    private AffineTransform repere() {
        boolean versLeBas = lieux.get(0) == route.getDepart();
        return PanneauPlateau.repere(places.get(versLeBas ? 0 : 1), places.get(versLeBas ? 1 : 0));
    }

    /** Une fois seule, une voie d'une route double vient se placer entre ses deux lieux. */
    private void recentrer(Graphics2D g) {
        AffineTransform repere = repere();
        double glisse = -cote * PanneauPlateau.ECART * Animation.part(part, .5, 1);
        g.translate(glisse * repere.getShearX(), glisse * repere.getScaleY());
    }

    /** Les cases vides, comme sur l'image du plateau. */
    private void dessinerCases(Graphics2D g) {
        int cases = route.getLongueur();
        double jeu = 7, l = (places.get(0).distance(places.get(1)) - 2 * PanneauPlateau.RETRAIT - (cases - 1) * jeu) / cases, h = PanneauPlateau.LARGEUR;
        for (int i = 0; i < cases; i++) {
            AffineTransform repere = repere();
            repere.translate(PanneauPlateau.RETRAIT + l / 2 + i * (l + jeu), cote * PanneauPlateau.ECART);
            Shape contour = repere.createTransformedShape(Dessins.arrondi(-l / 2, -h / 2, l, h, 5));
            g.setColor(new Color(12, 20, 30, 40));
            g.fill(AffineTransform.getTranslateInstance(0, 2).createTransformedShape(contour));
            g.setColor(Theme.couleur(route.getCouleur()));
            g.fill(contour);
            if (repere.getScaleX() < 0) repere.rotate(Math.PI);   // le numéro de la ligne se lit de gauche à droite
            Graphics2D q = (Graphics2D) g.create();
            q.transform(repere);
            Dessins.centrer(q, Theme.numero(route.getCouleur()), 0, 4, Theme.GRAS.deriveFont(11.5f), Color.WHITE);
            q.dispose();
        }
    }

    /** Un lieu, tel qu'il est sur l'image du plateau. */
    private void dessinerLieu(Graphics2D g, Lieu lieu, double x, double y) {
        Color couleur = couleur(lieu);
        if (lieu.getSite() == null) {
            g.setColor(Color.WHITE);
            g.fill(Dessins.rond(x, y, 18.5));
            g.setColor(couleur);
            g.setStroke(new BasicStroke(4));
            g.draw(Dessins.rond(x, y, 16.5));
            g.fill(Dessins.rond(x, y, 5));
        } else if (estUnBatiment(lieu)) {
            Font gras = Theme.GRAS.deriveFont(16f);
            double l = Math.max(38, Dessins.largeur(g, sigle(lieu), gras) + 26);
            Shape plaque = Dessins.arrondi(x - l / 2, y - 18, l, 36, 9);
            g.setColor(Color.WHITE);
            g.fill(plaque);
            g.setColor(couleur);
            g.setStroke(new BasicStroke(3.4f));
            g.draw(plaque);
            Dessins.centrer(g, sigle(lieu), x, y + 5.7, gras, couleur);
        } else {
            g.setColor(couleur);
            g.fill(Dessins.rond(x, y, RAYON_UTBM));
            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(3));
            g.draw(Dessins.rond(x, y, 23.5));
            Dessins.centrer(g, "UTBM", x, y + 4.6, Theme.GRAS.deriveFont(12.5f), Color.WHITE);
        }
    }

    /** Le nom du lieu le plus haut est au-dessus de lui, l'autre au-dessous ; si la route est presque horizontale, les deux sont au-dessous. */
    private void nommer(Graphics2D g) {
        AffineTransform vue = vue();
        double pixel = versFenetre.getScaleX();
        boolean couchee = places.get(1).getY() - places.get(0).getY() < .3 * Math.abs(places.get(1).getX() - places.get(0).getX());
        for (int i = 0; i < 2; i++) {
            Lieu lieu = lieux.get(i);
            if (estUnBatiment(lieu) && sigle(lieu).equals(lieu.getNom())) continue;   // sa plaque porte déjà son nom entier
            Point2D place = vue.transform(places.get(i), null);
            double bord = rayon(lieu) * vue.getScaleX();
            Dessins.centrer(g, lieu.getNom(), place.getX(), i == 0 && !couchee ? place.getY() - bord - 35 * pixel : place.getY() + bord + 77 * pixel, police, couleur(lieu));
        }
    }

    private static Color couleur(Lieu lieu) {
        return lieu.getSite() == null ? Theme.ENCRE : Theme.couleur(lieu.getSite());
    }

    /** Ce que le plateau écrit sur la plaque d'un bâtiment : « A », « ME », « TITAN »… */
    private static String sigle(Lieu lieu) {
        String nom = lieu.getNom();
        return nom.contains("(") ? nom.substring(nom.indexOf('(') + 1, nom.indexOf(')')) : nom.replaceFirst("^(Bâtiment|Plateforme) ", "");
    }
}
