package utbmexpress.interfacegraphique;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.ConvolveOp;
import java.awt.image.Kernel;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import utbmexpress.modele.Couleur;
import utbmexpress.modele.CouleurPion;
import utbmexpress.modele.EtatVisible.TicketVisible;

/** Les dessins communs aux écrans. */
public final class Dessins {
    static final int MARGE_OMBRE = 30;
    /** Les mesures d'une carte Ligne à l'échelle 1. */
    static final double CARTE_L = 88, CARTE_H = 125;

    private static final Color OMBRE = new Color(0, 0, 0, 90), POINTILLES = new Color(0xB4BEC9), VOILE = new Color(26, 37, 53, 170);

    private Dessins() { }

    static void lisser(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
    }

    /** Fait commencer un panneau juste sur un pixel : sur un écran réglé à 125 ou 150 %, il peut tomber entre deux, et ses calques deviendraient flous. */
    static void caler(Graphics2D g) {
        AffineTransform place = g.getTransform();
        g.translate((Math.round(place.getTranslateX()) - place.getTranslateX()) / place.getScaleX(), (Math.round(place.getTranslateY()) - place.getTranslateY()) / place.getScaleY());
    }

    static Shape arrondi(double x, double y, double largeur, double hauteur, double rayon) {
        return new RoundRectangle2D.Double(x, y, largeur, hauteur, 2 * rayon, 2 * rayon);
    }

    static Shape rond(double cx, double cy, double rayon) {
        return new Ellipse2D.Double(cx - rayon, cy - rayon, 2 * rayon, 2 * rayon);
    }

    /** Une image de la taille d'un panneau, à la résolution de l'écran : la dessiner peut être long, la recopier est presque immédiat. */
    static BufferedImage calque(int largeur, int hauteur, double ecran, Consumer<Graphics2D> dessin) {
        BufferedImage calque = new BufferedImage((int) Math.ceil(largeur * ecran), (int) Math.ceil(hauteur * ecran), BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = calque.createGraphics();
        lisser(g);
        g.scale(ecran, ecran);
        dessin.accept(g);
        g.dispose();
        return calque;
    }

    // ------------------------------------------------------------------ textes

    static double largeur(Graphics2D g, String texte, Font police) {
        return police.getStringBounds(texte, g.getFontRenderContext()).getWidth();
    }

    /**
     * Écrit à partir de x, et rend la largeur du texte. Les lettres sont remplies comme des formes : drawString les pose
     * au pixel entier et, sur un écran réglé à 100 %, les espaces entre les mots disparaissent.
     */
    static double ecrire(Graphics2D g, String texte, double x, double y, Font police, Color couleur) {
        g.setColor(couleur);
        g.fill(police.createGlyphVector(g.getFontRenderContext(), texte).getOutline((float) x, (float) y));
        return largeur(g, texte, police);
    }

    static void centrer(Graphics2D g, String texte, double cx, double y, Font police, Color couleur) {
        ecrire(g, texte, cx - largeur(g, texte, police) / 2, y, police, couleur);
    }

    /** Cette police, réduite s'il le faut pour que le texte tienne dans la place. */
    static Font ajuster(Graphics2D g, String texte, Font police, double place) {
        double l = largeur(g, texte, police);
        return l <= place ? police : police.deriveFont((float) (police.getSize2D() * place / l));
    }

    // ------------------------------------------------------------------ table, pions et véhicules

    /** Une image du dossier images. */
    static BufferedImage image(String fichier) {
        try (InputStream flux = Dessins.class.getResourceAsStream("images/" + fichier)) {
            return ImageIO.read(flux);
        } catch (IOException e) {
            throw new IllegalStateException("Image illisible dans le .jar : " + fichier, e);
        }
    }

    /** La table sombre sur laquelle tous les écrans sont posés. */
    static void table(Graphics2D g, int largeur, int hauteur) {
        g.setPaint(new RadialGradientPaint(new Point(largeur / 2, hauteur / 2), .64f * largeur,
                new float[] {0, 1}, new Color[] {Theme.TABLE_CLAIRE, Theme.TABLE}));
        g.fillRect(0, 0, largeur, hauteur);
    }

    /** Un pion : un véhicule vu de dessus, dans le repère d'une voie. Les fenêtres changent avec le joueur, qu'on reconnaît donc aussi sans la couleur. */
    static void vehicule(Graphics2D g, AffineTransform repere, double x, double y, double l, double h, CouleurPion couleur) {
        Shape caisse = repere.createTransformedShape(arrondi(x, y, l, h, 7.5));
        Shape ombre = AffineTransform.getTranslateInstance(0, 5).createTransformedShape(caisse);
        g.setColor(new Color(12, 20, 30, 95));
        g.fill(new BasicStroke(6).createStrokedShape(ombre));
        g.fill(ombre);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(6.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(caisse);
        g.setColor(Theme.couleur(couleur));
        g.fill(caisse);

        g.setColor(Theme.surPion(couleur));
        g.fill(repere.createTransformedShape(arrondi(x + l - 14.5, y + 4, 8, h - 8, 3)));   // pare-brise
        double place = l - 26, pas = switch (couleur) {
            case BLEU -> 34;
            case NOIR -> 9;
            default -> 15.5;
        };
        int fenetres = (int) Math.max(1, Math.round(place / pas));
        pas = place / fenetres;
        for (int i = 0; i < fenetres; i++) {
            double gauche = x + 7 + i * pas;
            g.fill(repere.createTransformedShape(couleur == CouleurPion.VERT ? rond(gauche + pas / 2 - 2.3, y + h / 2, 5.1)
                    : arrondi(gauche, y + 5.6, pas - 4.6, h - 11.2, 2.4)));
        }
    }

    /** Un bus vu de face, centré en (cx, cy) ; t est sa hauteur. */
    static void bus(Graphics2D g, double cx, double cy, double t, Color corps, Color vitres) {
        g.setColor(corps);
        g.fill(arrondi(cx - .33 * t, cy + .30 * t, .15 * t, .19 * t, .04 * t));   // roues
        g.fill(arrondi(cx + .18 * t, cy + .30 * t, .15 * t, .19 * t, .04 * t));
        g.fill(arrondi(cx - .49 * t, cy - .24 * t, .07 * t, .24 * t, .035 * t));  // rétroviseurs
        g.fill(arrondi(cx + .42 * t, cy - .24 * t, .07 * t, .24 * t, .035 * t));
        g.fill(arrondi(cx - .39 * t, cy - .48 * t, .78 * t, .86 * t, .15 * t));   // caisse
        g.setColor(vitres);
        g.fill(arrondi(cx - .20 * t, cy - .405 * t, .40 * t, .075 * t, .03 * t)); // girouette
        g.fill(arrondi(cx - .30 * t, cy - .27 * t, .60 * t, .33 * t, .06 * t));   // pare-brise
        g.fill(rond(cx - .235 * t, cy + .215 * t, .055 * t));                     // phares
        g.fill(rond(cx + .235 * t, cy + .215 * t, .055 * t));
        g.fill(arrondi(cx - .11 * t, cy + .195 * t, .22 * t, .04 * t, .02 * t));  // calandre
    }

    /** Le bus d'un joueur, dans un disque à sa couleur. */
    static void busDuJoueur(Graphics2D g, double cx, double cy, double rayon, CouleurPion joueur) {
        g.setColor(OMBRE);
        g.fill(rond(cx, cy + 3, rayon + 1));
        g.setColor(Color.WHITE);
        g.fill(rond(cx, cy, rayon));
        g.setColor(Theme.couleur(joueur));
        g.fill(rond(cx, cy, .87 * rayon));
        bus(g, cx, cy, 1.04 * rayon, Theme.surPion(joueur), Theme.couleur(joueur));
    }

    /** Un train vu de face, centré en (cx, cy) ; t est sa hauteur. */
    static void train(Graphics2D g, double cx, double cy, double t, Color corps, Color vitres) {
        g.setColor(corps);
        g.setStroke(new BasicStroke((float) (.06 * t), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(cx - .17 * t, cy + .34 * t, cx - .33 * t, cy + .52 * t));   // rails
        g.draw(new Line2D.Double(cx + .17 * t, cy + .34 * t, cx + .33 * t, cy + .52 * t));
        g.draw(new Line2D.Double(cx - .24 * t, cy + .43 * t, cx + .24 * t, cy + .43 * t));
        Area caisse = new Area(arrondi(cx - .34 * t, cy - .48 * t, .68 * t, .82 * t, .25 * t));
        caisse.add(new Area(arrondi(cx - .34 * t, cy - .05 * t, .68 * t, .39 * t, .11 * t)));
        g.fill(caisse);
        g.setColor(vitres);
        g.fill(arrondi(cx - .23 * t, cy - .33 * t, .46 * t, .31 * t, .09 * t));   // pare-brise
        g.fill(rond(cx - .19 * t, cy + .17 * t, .055 * t));                       // phares
        g.fill(rond(cx + .19 * t, cy + .17 * t, .055 * t));
        g.fill(arrondi(cx - .10 * t, cy + .15 * t, .20 * t, .04 * t, .02 * t));   // calandre
    }

    // ------------------------------------------------------------------ cartes Ligne

    /** Une carte Ligne de largeur l, à partir de (x, y) ; ligne null : un Pass. */
    static void carte(Graphics2D g, double x, double y, double l, Couleur ligne) {
        Graphics2D q = (Graphics2D) g.create();
        q.translate(x, y);
        q.scale(l / CARTE_L, l / CARTE_L);
        q.setColor(OMBRE);
        q.fill(arrondi(0, 3.5, CARTE_L, CARTE_H, 9));
        q.setColor(Color.WHITE);
        q.fill(arrondi(0, 0, CARTE_L, CARTE_H, 9));
        Area fond = new Area(arrondi(3.5, 3.5, CARTE_L - 7, CARTE_H - 7, 6));
        if (ligne == null) dessinerPass(q, fond);
        else dessinerLigne(q, fond, ligne);
        q.dispose();
    }

    private static void dessinerLigne(Graphics2D g, Area fond, Couleur ligne) {
        Color couleur = Theme.couleur(ligne);
        boolean ter = ligne == Couleur.TER;
        g.setColor(couleur);
        g.fill(fond);
        Path2D trace = new Path2D.Double();   // le tracé de la ligne, comme sur le plateau
        trace.moveTo(-6, 100);
        trace.lineTo(26, 100);
        trace.lineTo(69, 57);
        trace.lineTo(69, -8);
        Area ruban = new Area(new BasicStroke(15, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND).createStrokedShape(trace));
        ruban.intersect(fond);
        g.setColor(new Color(255, 255, 255, ter ? 41 : 61));
        g.fill(ruban);
        if (ter) train(g, 44, 61, 47, Color.WHITE, couleur);
        else bus(g, 44, 61, 47, Color.WHITE, couleur);

        g.setColor(Color.WHITE);
        g.fill(arrondi(9, 9, ter ? 31 : 23, 18, 4.5));
        centrer(g, Theme.numero(ligne), ter ? 24.5 : 20.5, 22.6, Theme.TITRE.deriveFont(12.5f), Theme.ENCRE);
        boolean sombre = ter || ligne == Couleur.OPTYMO_1 || ligne == Couleur.LIGNE_X;
        centrer(g, Theme.nom(ligne), 44, 113.5, Theme.GRAS.deriveFont(12.2f), sombre ? Color.WHITE : Theme.ENCRE);
    }

    /** Le Pass vaut pour toutes les lignes : il en porte les huit couleurs. */
    private static void dessinerPass(Graphics2D g, Area fond) {
        double pente = 77, pas = (CARTE_L + pente) / 8;
        for (int i = 0; i < 8; i++) {
            double x = i * pas;
            Path2D bande = new Path2D.Double();
            bande.moveTo(x, 0);
            bande.lineTo(x + pas + .5, 0);   // un peu de recouvrement : sans lui, un filet clair sépare les bandes
            bande.lineTo(x + pas + .5 - pente, CARTE_H);
            bande.lineTo(x - pente, CARTE_H);
            Area visible = new Area(bande);
            visible.intersect(fond);
            g.setColor(Theme.couleur(Couleur.values()[i]));
            g.fill(visible);
        }
        g.setColor(Color.WHITE);
        g.fill(arrondi(13, 47.5, CARTE_L - 26, 30, 8));
        centrer(g, "PASS", 44, 68.9, Theme.TITRE.deriveFont(17.5f), Theme.ENCRE);
    }

    /** La pioche des cartes Ligne : leur dos, et l'épaisseur du paquet. */
    static void pioche(Graphics2D g, double x, double y) {
        g.setColor(OMBRE);
        g.fill(arrondi(x + 4, y + 1, CARTE_L, CARTE_H, 9));
        g.setColor(new Color(0xB6BABE));
        g.fill(arrondi(x + 4.4, y - 4.4, CARTE_L, CARTE_H, 9));
        g.setColor(new Color(0xDBDCDE));
        g.fill(arrondi(x + 2.2, y - 2.2, CARTE_L, CARTE_H, 9));
        dosDeCarte(g, x, y);
    }

    static void dosDeCarte(Graphics2D g, double x, double y) {
        g.setColor(Color.WHITE);
        g.fill(arrondi(x, y, CARTE_L, CARTE_H, 9));
        g.setColor(Theme.ENCRE);
        g.fill(arrondi(x + 3.5, y + 3.5, CARTE_L - 7, CARTE_H - 7, 6));
        centrer(g, "UTBM", x + 44, y + 53, Theme.TITRE.deriveFont(17f), Color.WHITE);
        centrer(g, "EXPRESS", x + 44, y + 68.5, Theme.TITRE.deriveFont(13f), Color.WHITE);
        sites(g, x + 19, y + 78, 14, 3.4, 4);
    }

    /** Une place où il n'y a plus de carte. */
    static void placeVide(Graphics2D g, double x, double y, double l, double h) {
        g.setColor(Theme.FILET);
        g.setStroke(pointilles(2, 6));
        g.draw(arrondi(x + 1, y + 1, l - 2, h - 2, 8));
    }

    /** Le nombre de cartes d'une pile, dans une pastille. */
    static void compteur(Graphics2D g, double cx, double cy, String texte, Color fond, Color encre) {
        Font police = Theme.TITRE.deriveFont(13f);
        double l = Math.max(24, largeur(g, texte, police) + 13);
        g.setColor(OMBRE);
        g.fill(arrondi(cx - l / 2, cy - 10.5, l, 24, 12));
        g.setColor(fond);
        g.fill(arrondi(cx - l / 2, cy - 12, l, 24, 12));
        centrer(g, texte, cx, cy + 4.7, police, encre);
    }

    /** Trois traits aux couleurs des trois sites de l'UTBM. */
    static void sites(Graphics2D g, double x, double y, double l, double h, double ecart) {
        Color[] couleurs = {Theme.BELFORT, Theme.SEVENANS, Theme.MONTBELIARD};
        for (int i = 0; i < 3; i++) {
            g.setColor(couleurs[i]);
            g.fill(arrondi(x + i * (l + ecart), y, l, h, h / 2));
        }
    }

    private static BasicStroke pointilles(double epaisseur, float trait) {
        return new BasicStroke((float) epaisseur, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1, new float[] {trait, trait}, 0);
    }

    // ------------------------------------------------------------------ tickets mission

    /** Un titre de transport : des coins ronds, et deux encoches au pli du talon. */
    static Area titreDeTransport(double x, double y, double l, double h, double pli, double encoche) {
        Area forme = new Area(arrondi(x, y, l, h, Math.min(8, h * .22)));
        forme.subtract(new Area(rond(x + pli, y, encoche)));
        forme.subtract(new Area(rond(x + pli, y + h, encoche)));
        return forme;
    }

    /** Le pli d'un titre de transport, en pointillés. */
    static void plier(Graphics2D g, double x, double y1, double y2, Color couleur) {
        g.setColor(couleur);
        g.setStroke(pointilles(1.3, 3));
        g.draw(new Line2D.Double(x, y1, x, y2));
    }

    /**
     * Un ticket mission : le type de séance à la couleur du site, les deux lieux et, sur le talon, les points.
     * Sur une ligne d'ordinaire ; s'il a la place, il montre aussi la salle de cours.
     *
     * @param reussi vrai : le talon est vert ; faux : il est rouge ; null : on ne le sait pas encore, il reste blanc
     */
    static void ticket(Graphics2D g, Rectangle2D place, TicketVisible ticket, Boolean reussi) {
        double x = place.getX(), y = place.getY(), l = place.getWidth(), h = place.getHeight(), milieu = y + h / 2;
        boolean grand = h > 60;
        double tete = grand ? 64 : 44, pli = l - (grand ? 60 : 42), corps = grand ? 16.5 : Math.min(12.6, h * .66);
        Color site = Theme.couleur(ticket.site());
        Area forme = titreDeTransport(x, y, l, h, pli, Math.min(grand ? 6 : 4.5, h * .13));
        g.setColor(OMBRE);
        g.fill(forme.createTransformedArea(AffineTransform.getTranslateInstance(0, 2.5)));
        g.setColor(Color.WHITE);
        g.fill(forme);
        remplir(g, forme, new Rectangle2D.Double(x, y, tete, h), site);
        centrer(g, ticket.type().name(), x + tete / 2, milieu + corps * .35, ajuster(g, ticket.type().name(), Theme.TITRE.deriveFont((float) corps), tete - 7), Color.WHITE);

        if (grand) {
            lieuxEmpiles(g, ticket, x + tete + 17, y + 25, 21, pli - tete - 40, 15.5);
        } else {
            double x1 = x + tete + 10, traitEtMarges = 38;
            Font gras = ajuster(g, ticket.depart() + ticket.arrivee(), Theme.GRAS.deriveFont((float) corps), pli - tete - 18 - traitEtMarges);
            double base = milieu + gras.getSize2D() * .34;
            x1 += ecrire(g, ticket.depart(), x1, base, gras, Theme.ENCRE) + 10;
            trajet(g, x1, milieu, x1 + 18, milieu, Math.min(4.4, h * .16), site);
            ecrire(g, ticket.arrivee(), x1 + 28, base, gras, Theme.ENCRE);
        }

        double talon = x + (pli + l) / 2, t = grand ? 26 : Math.min(17, h * .7), base = milieu + .35 * t;
        if (reussi == null) {
            plier(g, x + pli, y + .2 * h, y + .8 * h, POINTILLES);
        } else {
            remplir(g, forme, new Rectangle2D.Double(x + pli, y, l - pli, h), reussi ? Theme.SEVENANS : Theme.ERREUR);
            double cx = grand ? talon : talon + 10, cy = grand ? milieu + 20 : milieu;   // la marque est sous les points, ou à leur droite
            if (reussi) coche(g, cx, cy, grand ? 16 : .55 * t, Color.WHITE);
            else croix(g, cx, cy, grand ? 12 : .42 * t, Color.WHITE);
            if (grand) base -= 11;
            else talon -= .36 * t;
        }
        centrer(g, String.valueOf(ticket.points()), talon, base, Theme.TITRE.deriveFont((float) t), reussi == null ? Theme.ENCRE : Color.WHITE);
    }

    /** Les deux lieux d'un ticket l'un sous l'autre, reliés par un trait, puis sa salle de cours ; y est le milieu du premier lieu. */
    private static void lieuxEmpiles(Graphics2D g, TicketVisible ticket, double x, double y, double ecart, double largeur, double corps) {
        trajet(g, x, y, x, y + ecart, 4.4, Theme.couleur(ticket.site()));
        Font gras = Theme.GRAS.deriveFont((float) corps);
        ecrire(g, ticket.depart(), x + 13, y + corps * .35, ajuster(g, ticket.depart(), gras, largeur), Theme.ENCRE);
        ecrire(g, ticket.arrivee(), x + 13, y + ecart + corps * .35, ajuster(g, ticket.arrivee(), gras, largeur), Theme.ENCRE);
        ecrire(g, ticket.salleDeCours(), x + 13, y + 2 * ecart + 3, ajuster(g, ticket.salleDeCours(), Theme.TEXTE.deriveFont((float) (corps - 1)), largeur), Theme.ENCRE_DOUCE);
    }

    /** Un ticket mission vu de dos : les couleurs des trois sites, sur l'encre du dos des cartes. */
    static void dosDeTicket(Graphics2D g, Rectangle2D place) {
        double x = place.getX(), y = place.getY(), l = place.getWidth(), h = place.getHeight(), e = h > 60 ? 1.5 : 1, pli = l - 42 * e;
        g.setColor(Theme.FILET);
        g.fill(titreDeTransport(x, y, l, h, pli, Math.min(4.5 * e, h * .13)));
        plier(g, x + pli, y + .2 * h, y + .8 * h, new Color(0x5E6C7B));
        sites(g, x + 14 * e, y + h / 2 - 2 * e, 22 * e, 4 * e, 5 * e);
    }

    /** Un ticket proposé, assez grand pour montrer aussi la salle de cours ; il est coché quand le joueur le garde. */
    static void ticketAChoisir(Graphics2D g, Rectangle2D place, TicketVisible ticket, boolean garde) {
        double x = place.getX(), y = place.getY(), l = place.getWidth(), h = place.getHeight(), tete = 25;
        Color site = Theme.couleur(ticket.site());
        Shape forme = arrondi(x, y, l, h, 8);
        if (garde) {
            g.setColor(Theme.CLAIR);
            g.setStroke(new BasicStroke(3));
            g.draw(arrondi(x - 3.5, y - 3.5, l + 7, h + 7, 11));
        }
        g.setColor(Color.WHITE);
        g.fill(forme);
        remplir(g, new Area(forme), new Rectangle2D.Double(x, y, l, tete), site);
        Font titre = Theme.TITRE.deriveFont(12.5f);
        double fin = x + 10 + ecrire(g, ticket.type().name(), x + 10, y + 17, titre, Color.WHITE);
        ecrire(g, ticket.points() + " points", fin + 8, y + 17, Theme.GRAS.deriveFont(12.5f), Color.WHITE);

        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(1.8f));
        g.draw(rond(x + l - 15, y + tete / 2, 7.5));
        if (garde) {
            g.fill(rond(x + l - 15, y + tete / 2, 7.5));
            coche(g, x + l - 15, y + tete / 2, 8, site);
        }

        lieuxEmpiles(g, ticket, x + 15, y + 40, 19, l - 36, 13);
    }

    /** Les deux lieux d'un ticket, reliés par un trait. */
    private static void trajet(Graphics2D g, double x1, double y1, double x2, double y2, double r, Color couleur) {
        g.setColor(couleur);
        g.setStroke(new BasicStroke((float) (.6 * r)));
        g.draw(new Line2D.Double(x1, y1, x2, y2));
        g.fill(rond(x1, y1, r));
        g.fill(rond(x2, y2, r));
        g.setColor(Color.WHITE);
        g.fill(rond(x1, y1, .45 * r));
        g.fill(rond(x2, y2, .45 * r));
    }

    private static void remplir(Graphics2D g, Area forme, Shape partie, Color couleur) {
        Area zone = new Area(partie);
        zone.intersect(forme);
        g.setColor(couleur);
        g.fill(zone);
    }

    /** Une coche centrée en (cx, cy). */
    private static void coche(Graphics2D g, double cx, double cy, double t, Color couleur) {
        Path2D coche = new Path2D.Double();
        coche.moveTo(cx - .5 * t, cy);
        coche.lineTo(cx - .15 * t, cy + .38 * t);
        coche.lineTo(cx + .5 * t, cy - .4 * t);
        g.setColor(couleur);
        g.setStroke(new BasicStroke((float) (.26 * t), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(coche);
    }

    /** Une croix centrée en (cx, cy). */
    private static void croix(Graphics2D g, double cx, double cy, double t, Color couleur) {
        g.setColor(couleur);
        g.setStroke(new BasicStroke((float) (.32 * t), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(cx - t / 2, cy - t / 2, cx + t / 2, cy + t / 2));
        g.draw(new Line2D.Double(cx - t / 2, cy + t / 2, cx + t / 2, cy - t / 2));
    }

    /** La pioche des tickets mission. */
    static void piocheDeTickets(Graphics2D g, double x, double y, double l, double h) {
        double pli = l - 46;
        for (int i = 2; i >= 0; i--) {
            Area forme = titreDeTransport(x + i * 2.5, y - i * 2.5, l, h, pli, 6);
            if (i == 2) {
                g.setColor(OMBRE);
                g.fill(forme.createTransformedArea(AffineTransform.getTranslateInstance(0, 6)));
            }
            g.setColor(new Color[] {Color.WHITE, new Color(0xDBDCDE), new Color(0xB6BABE)}[i]);
            g.fill(forme);
        }
        plier(g, x + pli, y + 10, y + h - 10, POINTILLES);
        Font titre = Theme.TITRE.deriveFont(16f);
        ecrire(g, "Tickets", x + 14, y + 29, titre, Theme.ENCRE);
        ecrire(g, "mission", x + 14, y + 46, titre, Theme.ENCRE);
        sites(g, x + 14, y + 56, 22, 4, 5);
        trajet(g, x + pli + 23, y + 23, x + pli + 23, y + 51, 5.4, Theme.ENCRE);
    }

    /** Un voile de la couleur de la table, sur ce que le joueur ne peut pas prendre maintenant. */
    static void estomper(Graphics2D g, Shape forme) {
        g.setColor(VOILE);
        g.fill(forme);
    }

    // ------------------------------------------------------------------ icône et ombre

    /** L'icône du jeu, dans toutes les tailles dont un système peut avoir besoin. */
    public static List<Image> icones() {
        return Stream.of(16, 20, 24, 32, 40, 48, 64, 128, 256).map(Dessins::icone).toList();
    }

    private static Image icone(int taille) {
        BufferedImage image = new BufferedImage(taille, taille, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        lisser(g);
        g.setColor(Theme.BELFORT);
        g.fill(arrondi(0, 0, taille, taille, .22 * taille));
        bus(g, taille / 2., taille / 2., .74 * taille, Color.WHITE, Theme.BELFORT);
        g.dispose();
        return image;
    }

    /** L'ombre floue d'un rectangle, deux fois plus petite que lui et entourée de MARGE_OMBRE pixels. */
    static BufferedImage ombre(int largeur, int hauteur) {
        BufferedImage image = new BufferedImage(largeur / 2 + 2 * MARGE_OMBRE, hauteur / 2 + 2 * MARGE_OMBRE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setColor(new Color(0, 0, 0, 200));
        g.fillRoundRect(MARGE_OMBRE, MARGE_OMBRE, largeur / 2, hauteur / 2, 20, 20);
        g.dispose();
        float[] moyenne = new float[15];
        Arrays.fill(moyenne, 1f / moyenne.length);
        for (int passage = 0; passage < 3; passage++) {   // trois moyennes de suite donnent un flou régulier
            image = new ConvolveOp(new Kernel(moyenne.length, 1, moyenne), ConvolveOp.EDGE_NO_OP, null).filter(image, null);
            image = new ConvolveOp(new Kernel(1, moyenne.length, moyenne), ConvolveOp.EDGE_NO_OP, null).filter(image, null);
        }
        return image;
    }
}
