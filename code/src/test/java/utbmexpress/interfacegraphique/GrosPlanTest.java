package utbmexpress.interfacegraphique;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import utbmexpress.donnees.ChargeurDonnees;
import utbmexpress.modele.Couleur;
import utbmexpress.modele.Lieu;
import utbmexpress.modele.Route;

/** Une route vue de près : tout s'y lit et rien ne s'y recouvre. */
class GrosPlanTest {
    /** Le plateau est dessiné à la moitié de la taille de son image ; le cadre du gros plan est la place du réseau. */
    private static final AffineTransform VERS_FENETRE = new AffineTransform(.5, 0, 0, .5, -33, -33);
    private static final Rectangle CADRE = new Rectangle(0, 0, 923, 593);
    /** Ces bâtiments ont une plaque qui porte déjà leur nom entier. */
    private static final Set<String> NOMMES_PAR_LEUR_PLAQUE = Set.of("Pont", "Tour", "Château", "Rotonde", "Pavillon S", "RU-ME", "Bibliothèque", "RU");

    private final ChargeurDonnees donnees = new ChargeurDonnees();
    private final List<Route> routes = donnees.getPlateau().getRoutes();
    /** De l'image du plateau au dernier gros plan dessiné. */
    private AffineTransform vue;

    /** Une fois effacés la route et ses deux lieux, il ne reste que leurs noms, entiers : aucun n'est coupé, caché ou écrit deux fois. */
    @Test void lesNomsSeLisentEnEntier() {
        for (Route route : routes) {
            BufferedImage image = dessiner(route), nomsSeuls = new BufferedImage(CADRE.width, CADRE.height, BufferedImage.TYPE_INT_RGB);
            int fond = image.getRGB(CADRE.width / 2, 5);
            Graphics2D g = nomsSeuls.createGraphics();
            Dessins.lisser(g);
            g.setColor(new Color(fond));
            g.fill(CADRE);
            Deque<Point> aEffacer = points(image, Theme.couleur(route.getCouleur()), CADRE);
            for (Lieu lieu : List.of(route.getDepart(), route.getArrivee())) {
                Point2D place = vue.transform(donnees.getPositions().get(lieu.getId()), null);
                aEffacer.add(new Point((int) place.getX(), (int) place.getY()));
                Color couleur = lieu.getSite() == null ? Theme.ENCRE : Theme.couleur(lieu.getSite());
                if (!NOMMES_PAR_LEUR_PLAQUE.contains(lieu.getNom()))
                    Dessins.centrer(g, lieu.getNom(), CADRE.getCenterX(), lieu == route.getDepart() ? 100 : 200, Theme.TITRE.deriveFont(31.5f), couleur);
            }
            g.dispose();

            effacer(image, aEffacer, fond);
            long attendue = encre(nomsSeuls, fond);
            assertEquals(attendue, encre(image, fond), .01 * attendue, "voie " + route.getIdRoute());
        }
    }

    /** Sur le plateau, les deux voies d'une route double sont côte à côte. De près, celle que l'on voit est entre ses deux lieux. */
    @Test void uneVoieDUneRouteDoubleVientEntreSesDeuxLieux() {
        for (Route route : routes) {
            if (donnees.getCotes().get(route.getIdRoute()) == 0) continue;
            Rectangle voie = boite(points(dessiner(route), Theme.couleur(route.getCouleur()), CADRE));
            assertEquals(CADRE.getCenterY(), voie.getCenterY(), 10, "voie " + route.getIdRoute());
        }
    }

    /** Que la route aille vers la droite ou vers la gauche, le numéro de sa ligne est à l'endroit : la barre du T de « T1 » est en haut. */
    @Test void leNumeroDeLaLigneSeLitALEndroit() {
        for (String depart : List.of("Arbletiers", "Acropole")) {
            Route route = routes.stream().filter(r -> r.getCouleur() == Couleur.THNS_1 && r.getDepart().getNom().equals(depart)).findFirst().orElseThrow();
            BufferedImage image = dessiner(route);
            Rectangle numero = boite(points(image, Color.WHITE, boite(points(image, Theme.couleur(Couleur.THNS_1), CADRE))));
            int moitie = numero.width / 2, quart = numero.height / 4;
            int haut = points(image, Color.WHITE, new Rectangle(numero.x, numero.y, moitie, quart)).size();
            int bas = points(image, Color.WHITE, new Rectangle(numero.x, numero.y + numero.height - quart, moitie, quart)).size();
            assertTrue(haut > 2 * bas, "depuis " + depart + " : " + haut + " points blancs en haut, " + bas + " en bas");
        }
    }

    private BufferedImage dessiner(Route route) {
        BufferedImage image = new BufferedImage(CADRE.width, CADRE.height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        Dessins.lisser(g);
        new GrosPlan(route, donnees.getCotes().get(route.getIdRoute()), donnees.getPlateau(), donnees.getPositions(), VERS_FENETRE, CADRE, 1)
                .dessiner(g, null, voie -> vue = voie.getTransform());
        g.dispose();
        return image;
    }

    private static Deque<Point> points(BufferedImage image, Color couleur, Rectangle zone) {
        Deque<Point> points = new ArrayDeque<>();
        for (int y = zone.y; y < zone.y + zone.height; y++)
            for (int x = zone.x; x < zone.x + zone.width; x++)
                if (image.getRGB(x, y) == couleur.getRGB()) points.add(new Point(x, y));
        return points;
    }

    private static Rectangle boite(Deque<Point> points) {
        Rectangle boite = new Rectangle(points.getFirst());
        points.forEach(boite::add);
        return boite;
    }

    /** Efface ces points et, de proche en proche, tout ce qui les touche. */
    private static void effacer(BufferedImage image, Deque<Point> points, int fond) {
        while (!points.isEmpty()) {
            Point p = points.pop();
            if (!CADRE.contains(p) || image.getRGB(p.x, p.y) == fond) continue;
            image.setRGB(p.x, p.y, fond);
            for (int dx = -1; dx <= 1; dx++)
                for (int dy = -1; dy <= 1; dy++) points.push(new Point(p.x + dx, p.y + dy));
        }
    }

    /** Ce qui est écrit sur ce fond ; un dessin déplacé d'une fraction de pixel en a autant. Les coins arrondis du cadre ne comptent pas. */
    private static long encre(BufferedImage image, int fond) {
        long encre = 0;
        for (int y = 5; y < CADRE.height - 5; y++)
            for (int x = 5; x < CADRE.width - 5; x++) encre += Math.abs(new Color(image.getRGB(x, y)).getGreen() - new Color(fond).getGreen());
        return encre;
    }
}
