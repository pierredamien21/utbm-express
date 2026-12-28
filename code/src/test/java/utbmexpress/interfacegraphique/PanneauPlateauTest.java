package utbmexpress.interfacegraphique;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Shape;
import java.awt.event.InputEvent;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import javax.swing.JPanel;
import org.junit.jupiter.api.Test;
import utbmexpress.donnees.ChargeurDonnees;
import utbmexpress.modele.Couleur;
import utbmexpress.modele.CouleurPion;
import utbmexpress.modele.EtatPartie;
import utbmexpress.modele.EtatVisible;
import utbmexpress.modele.EtatVisible.CarteVisible;
import utbmexpress.modele.EtatVisible.JoueurVisible;
import utbmexpress.modele.EtatVisible.TicketVisible;
import utbmexpress.modele.Lieu;
import utbmexpress.modele.Route;
import utbmexpress.modele.Site;
import utbmexpress.modele.TypeSeance;

/** Le plateau cliquable, sans ouvrir de fenêtre : où l'on clique, et ce qui est dessiné. */
class PanneauPlateauTest {
    private static final int LARGEUR = 1978, HAUTEUR = 1319;   // l'image du plateau

    private final ChargeurDonnees donnees = new ChargeurDonnees();
    private final List<Route> routes = donnees.getPlateau().getRoutes();
    private final PanneauPlateau panneau = new PanneauPlateau(donnees.getPlateau(), donnees.getPositions(), donnees.getCotes()) {
        @Override public void repaint() {
            dessinsDemandes++;
        }
    };
    private int dessinsDemandes;

    @Test void unClicAuMilieuDeChaqueVoieDesigneLaBonneRoute() throws Exception {
        for (Dimension taille : List.of(new Dimension(700, 520), new Dimension(1900, 900), new Dimension(800, 1200))) {
            panneau.setSize(taille);
            for (Route route : routes) assertSame(route, panneau.elementSous(milieu(route)), "voie " + route.getIdRoute() + ", " + taille);
        }
    }

    /** Dans une fenêtre de 1280 × 720, une voie fait 9 pixels de large : un clic juste à côté compte aussi. */
    @Test void unClicAuBordDUneVoieLaDesigneAussi() {
        panneau.setSize(848, 565);
        Route route = routes.stream().filter(r -> r.getDepart().getNom().equals("Château") && r.getArrivee().getNom().equals("Plateforme TITAN")).findFirst().orElseThrow();
        Point milieu = milieu(route);
        for (int ecart : new int[]{-7, 7}) assertSame(route, panneau.elementSous(new Point(milieu.x + ecart, milieu.y)), "à " + ecart + " pixels");
    }

    @Test void unClicDansLeVideNeDesigneAucuneRoute() throws Exception {
        panneau.setSize(LARGEUR, HAUTEUR);
        assertNull(panneau.elementSous(new Point(3, 3)));
        assertNull(panneau.elementSous(new Point(1650, 1000)), "entre deux routes");
        assertNull(panneau.elementSous(new Point(434, 121)), "sur un arrêt");
    }

    @Test void cliquerUneRouteLaDonneAuControleur() {
        List<Route> choisies = new ArrayList<>();
        panneau.setSize(1100, 800);
        panneau.quandChoisi(choisies::add);

        cliquer(milieu(routes.get(40)), MouseEvent.BUTTON1);
        cliquer(new Point(3, 3), MouseEvent.BUTTON1);
        cliquer(milieu(routes.get(12)), MouseEvent.BUTTON3);

        assertEquals(List.of(routes.get(40)), choisies);
    }

    /** Dans un autre panneau et sur un écran agrandi : une erreur de repère déplacerait les pions, pas la zone cliquable. */
    @Test void lesPionsSontDessinesLaOuLOnClique() {
        panneau.setBounds(50, 40, 900, 600);
        JPanel parent = new JPanel(null);
        parent.setSize(1000, 700);
        parent.add(panneau);
        for (Route route : List.of(routes.get(0), routes.get(24), routes.get(98))) {
            Point milieu = milieu(route);
            BufferedImage sans = dessiner(parent, 2, Map.of()), avec = dessiner(parent, 2, Map.of(route.getIdRoute(), CouleurPion.ROUGE));

            assertTrue(changements(sans, avec, 2 * (50 + milieu.x), 2 * (40 + milieu.y), 8) > 100, "voie " + route.getIdRoute());
            assertEquals(0, changements(sans, avec, 2 * (50 + 890), 2 * (40 + 300), 8), "loin de la voie " + route.getIdRoute());
        }
    }

    @Test void lesNomsLesArretsEtLesBatimentsRestentAuDessusDesPions() {
        panneau.setSize(LARGEUR, HAUTEUR);
        Map<Integer, CouleurPion> toutes = new HashMap<>();
        for (Route route : routes) toutes.put(route.getIdRoute(), CouleurPion.VERT);
        BufferedImage vue = dessiner(panneau, 1, toutes), noms = Dessins.image("noms.png");

        int opaques = 0;
        for (int y = 0; y < HAUTEUR; y++)
            for (int x = 0; x < LARGEUR; x++)
                if (noms.getRGB(x, y) >>> 24 == 255) {
                    opaques++;
                    assertEquals(noms.getRGB(x, y), vue.getRGB(x, y), "en " + x + ", " + y);
                }
        assertTrue(opaques > 100_000, "noms.png est presque vide : " + opaques);
    }

    @Test void laBulleResteSurLePlateauSansCacherLaRouteSurvolee() {
        int marge = 100, encre = Theme.ENCRE.getRGB();
        panneau.setSize(848 + 2 * marge, 565);
        int[] sans = pixels(dessiner(panneau, 1, Map.of()));
        AffineTransform versFenetre = new AffineTransform(848. / LARGEUR, 0, 0, 848. / LARGEUR, marge, 0);
        for (Route route : routes) {
            Point milieu = milieu(route);
            panneau.dispatchEvent(new MouseEvent(panneau, MouseEvent.MOUSE_MOVED, 0, 0, milieu.x, milieu.y, 0, false));
            int[] avec = pixels(peindre(panneau, 1));
            Shape voie = versFenetre.createTransformedShape(PanneauPlateau.zone(donnees.getPositions().get(route.getDepart().getId()),
                    donnees.getPositions().get(route.getArrivee().getId()), donnees.getCotes().get(route.getIdRoute())));

            int bulle = 0, cachee = 0, dehors = 0;
            for (int i = 0; i < avec.length; i++) {
                if (avec[i] == sans[i]) continue;
                int x = i % panneau.getWidth(), y = i / panneau.getWidth();
                if (x < marge || x >= marge + 848) dehors++;
                if (avec[i] != encre) continue;
                bulle++;
                if (voie.contains(x + .5, y + .5)) cachee++;
            }
            assertTrue(bulle > 3000, "pas de bulle pour la voie " + route.getIdRoute());
            assertEquals(0, dehors, "hors du plateau, voie " + route.getIdRoute());
            assertEquals(0, cachee, "bulle sur la voie " + route.getIdRoute());
        }
    }

    @Test void aSonTourLesRoutesQueLeJoueurNePeutPasPrendreSEstompent() {
        panneau.setSize(LARGEUR, HAUTEUR);
        Route grise = route(Couleur.GRIS, 1), ligneX = route(Couleur.LIGNE_X, 6);
        List<CarteVisible> main = List.of(new CarteVisible(1, Couleur.LIGNE_X));
        List<JoueurVisible> moi = List.of(joueur(CouleurPion.ROUGE, 0));
        BufferedImage autreTour = dessiner(etat(moi, CouleurPion.BLEU, false, main)), sonTour = dessiner(etat(moi, CouleurPion.ROUGE, false, main)),
                deuxiemeCarte = dessiner(etat(moi, CouleurPion.ROUGE, true, main));

        Point possible = milieu(grise), impossible = milieu(ligneX);
        assertEquals(0, changements(autreTour, sonTour, possible.x, possible.y, 8));
        assertTrue(changements(autreTour, sonTour, impossible.x, impossible.y, 8) > 200);
        assertTrue(new Color(sonTour.getRGB(impossible.x, impossible.y)).getGreen() > new Color(autreTour.getRGB(impossible.x, impossible.y)).getGreen(), "plus claire");
        assertTrue(changements(autreTour, deuxiemeCarte, possible.x, possible.y, 8) > 200, "en deuxième carte, plus aucune route");
    }

    /** Sous le même voile que les autres, le TER presque noir prendrait le gris exact d'une route grise. */
    @Test void uneRouteEstompeeNAJamaisLaCouleurDUneRouteQueLOnPeutPrendre() {
        panneau.setSize(LARGEUR, HAUTEUR);
        List<JoueurVisible> moi = List.of(joueur(CouleurPion.ROUGE, 0));
        List<int[]> normales = teintes(dessiner(etat(moi, CouleurPion.BLEU, false, List.of()))), estompees = teintes(dessiner(etat(moi, CouleurPion.ROUGE, false, List.of())));
        for (Couleur ligne : Couleur.values()) {
            for (Couleur autre : Couleur.values()) {
                int[] a = estompees.get(ligne.ordinal()), b = normales.get(autre.ordinal());
                double ecart = Math.sqrt(IntStream.range(0, 3).map(i -> (a[i] - b[i]) * (a[i] - b[i])).sum());
                assertTrue(ecart > 40, ligne + " estompée, " + autre + " : " + ecart);
            }
        }
    }

    /** Sur un écran réglé à 125 ou 150 %, le plateau peut commencer au milieu d'un pixel : il doit rester aussi net. */
    @Test void lePlateauResteNetEntreDeuxPixels() {
        panneau.setSize(848, 565);
        assertArrayEquals(pixels(peindreA(1)), pixels(peindreA(.5)));
    }

    private BufferedImage peindreA(double pixel) {
        BufferedImage image = new BufferedImage(1280, 860, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setClip(0, 0, image.getWidth(), image.getHeight());
        g.translate(pixel, pixel);
        g.scale(1.5, 1.5);
        panneau.paint(g);
        g.dispose();
        return image;
    }

    /** Sur l'image, les cases 0, 10, 20… de la piste sont noires et les autres blanches : elles disent si un jeton est sur la bonne case. */
    @Test void leJetonDUnJoueurEstSurLaCaseDeSonScore() {
        panneau.setSize(LARGEUR, HAUTEUR);
        BufferedImage sans = dessiner(etat(List.of(), CouleurPion.BLEU, false, List.of()));
        for (int score = -10; score <= 110; score += 5) {
            BufferedImage avec = dessiner(etat(List.of(joueur(CouleurPion.BLEU, score)), CouleurPion.BLEU, false, List.of()));
            int bleu = Theme.couleur(CouleurPion.BLEU).getRGB(), nombre = 0, x = 0, y = 0;
            for (int i = 0; i < LARGEUR * HAUTEUR; i++) {
                if (avec.getRGB(i % LARGEUR, i / LARGEUR) != bleu || sans.getRGB(i % LARGEUR, i / LARGEUR) == bleu) continue;
                nombre++;
                x += i % LARGEUR;
                y += i / LARGEUR;
            }
            assertTrue(nombre > 500, "pas de jeton pour " + score);
            int sombres = 0, ecartX = 0, ecartY = 0;
            for (int dy = -33; dy <= 33; dy++) {
                for (int dx = -33; dx <= 33; dx++) {
                    if (new Color(sans.getRGB(x / nombre + dx, y / nombre + dy)).getGreen() >= 100) continue;
                    sombres++;
                    ecartX += dx;
                    ecartY += dy;
                }
            }
            assertEquals(score % 10 == 0, sombres > 1200, "score " + score + " : " + sombres + " points sombres");
            if (score % 10 == 0) assertTrue(Math.hypot(ecartX, ecartY) / sombres < 5, "score " + score + " : jeton mal centré");
        }
    }

    @Test void aEgaliteChaqueJetonResteVisible() {
        panneau.setSize(LARGEUR, HAUTEUR);
        for (int score : new int[]{0, 37, 62, 95}) {
            List<JoueurVisible> joueurs = Arrays.stream(CouleurPion.values()).map(couleur -> joueur(couleur, score)).toList();
            int[] sans = pixels(dessiner(etat(List.of(), CouleurPion.BLEU, false, List.of()))), avec = pixels(dessiner(etat(joueurs, CouleurPion.BLEU, false, List.of())));
            for (CouleurPion couleur : CouleurPion.values()) {
                int rgb = Theme.couleur(couleur).getRGB();
                assertTrue(IntStream.range(0, avec.length).filter(i -> avec[i] == rgb && sans[i] != rgb).count() > 200, couleur + " à " + score);
            }
        }
    }

    // ------------------------------------------------------------------ les aides

    @Test void survolerUnLieuDonneSonNom() {
        panneau.setSize(848, 565);
        BufferedImage sans = dessiner(etat(List.of(), CouleurPion.BLEU, false, List.of()));
        for (Lieu lieu : routes.stream().flatMap(route -> Stream.of(route.getDepart(), route.getArrivee())).distinct().toList()) {
            survoler(new Point(3, 3));
            dessinsDemandes = 0;
            survoler(versPanneau(donnees.getPositions().get(lieu.getId())));
            assertEquals(1, dessinsDemandes, "le nom apparaît tout de suite");
            assertEquals(lieu.getNom(), panneau.lieuSurvole());
            assertNull(panneau.survole(), "pas de route sous " + lieu.getNom());
        }
        survoler(versPanneau(new Point2D.Double(434, 121)));
        assertTrue(changements(sans, peindre(panneau, 1), 186, 97, 15) > 700, "la bulle de Clémenceau");
        survoler(new Point(3, 3));
        assertNull(panneau.lieuSurvole());
        assertEquals(0, changements(sans, peindre(panneau, 1), 424, 282, 280));
    }

    /** De l'écran de partie, le plateau passe à celui du classement : la souris n'y est plus là où il l'a vue. */
    @Test void enChangeantDEcranLePlateauOublieLaSouris() {
        panneau.setSize(848, 565);
        survoler(milieu(routes.get(40)));
        assertSame(routes.get(40), panneau.survole());
        panneau.addNotify();
        assertNull(panneau.survole());
        assertNull(panneau.souris());
    }

    /** Une bulle à la fois : sous la souris, il y a une route ou un lieu, jamais les deux. */
    @Test void leNomDUnLieuNeCacheJamaisLaBulleDUneRoute() {
        panneau.setSize(848, 565);
        int deux = 0, proches = 0;
        for (int i = 0; i < 848 * 565; i += 7) {
            Point p = new Point(i % 848, i / 848);
            survoler(p);
            if (panneau.survole() != null && panneau.lieuSurvole() != null) deux++;
            if (panneau.survole() != null && donnees.getPositions().values().stream().anyMatch(lieu -> versPanneau(lieu).distance(p) < 10)) proches++;
        }
        assertEquals(0, deux);
        assertTrue(proches > 0, "des routes passent tout près d'un lieu : " + proches);
    }

    @Test void lesDeuxLieuxDUnTicketSontEntoures() {
        panneau.setSize(LARGEUR, HAUTEUR);
        BufferedImage sans = dessiner(etat(List.of(), CouleurPion.BLEU, false, List.of()));
        panneau.montrer(new TicketVisible(1, TypeSeance.TD, "Clémenceau", "Recouvrance", Site.BELFORT, "Salle", 9, false));
        BufferedImage avec = peindre(panneau, 1);
        assertTrue(changements(sans, avec, 434, 121, 60) > 1500, "Clémenceau");
        assertTrue(changements(sans, avec, 1856, 1114, 60) > 1500, "Recouvrance");
        assertEquals(0, changements(sans, avec, 1000, 600, 300), "rien au milieu du plateau");
        panneau.montrer(null);
        assertEquals(0, changements(sans, peindre(panneau, 1), 434, 121, 60));
    }

    @Test void leReseauDUnJoueurRessort() {
        panneau.setSize(LARGEUR, HAUTEUR);
        Route sienne = route(Couleur.LIGNE_D, 5), autre = route(Couleur.LIGNE_X, 6);
        dessiner(panneau, 1, Map.of(sienne.getIdRoute(), CouleurPion.ROUGE, autre.getIdRoute(), CouleurPion.BLEU));
        BufferedImage avant = peindre(panneau, 1);
        panneau.eclairer(CouleurPion.ROUGE);
        BufferedImage eclaire = peindre(panneau, 1);
        Point a = milieu(sienne), b = milieu(autre);
        assertTrue(changements(avant, eclaire, a.x, a.y, 6) < 20, "ses pions gardent leur couleur");
        assertTrue(changements(avant, eclaire, b.x, b.y, 6) > 100, "ceux des autres pâlissent");
        panneau.eclairer(null);
        assertEquals(0, changements(avant, peindre(panneau, 1), b.x, b.y, 6));
    }

    /** Les pions de la dernière route prise se dessinent à part. */
    @Test void laDerniereRoutePriseEstEclaireeCommeLesAutres() {
        panneau.setSize(LARGEUR, HAUTEUR);
        Map<Integer, CouleurPion> prise = Map.of(route(Couleur.LIGNE_X, 6).getIdRoute(), CouleurPion.BLEU);
        for (CouleurPion eclaire : new CouleurPion[]{CouleurPion.ROUGE, CouleurPion.BLEU}) {
            panneau.eclairer(eclaire);
            dessiner(panneau, 1, Map.of());
            int[] nouvelle = pixels(dessiner(panneau, 1, prise)), ancienne = pixels(dessiner(panneau, 1, prise));
            assertArrayEquals(ancienne, nouvelle, "réseau éclairé : " + eclaire);
        }
    }

    // ------------------------------------------------------------------ la route vue de près

    /** À la place du réseau, plus rien d'autre : ni une autre ligne, ni un nom coupé par le bord. Tout autour, la piste des scores ne bouge pas. */
    @Test void laRouteChoisieSeVoitSeule() {
        panneau.setSize(848, 565);
        BufferedImage plateau = dessiner(panneau, 1, Map.of());
        Set<Integer> fonds = new HashSet<>();
        for (Route route : routes) {
            panneau.choisir(route);
            panneau.approcher(1);
            BufferedImage pres = peindre(panneau, 1);
            String voie = "voie " + route.getIdRoute();

            Map<Integer, Integer> bord = new HashMap<>(), dedans = new HashMap<>();
            for (int y = 0; y < 565; y++) {
                for (int x = 0; x < 848; x++) {
                    int rgb = pres.getRGB(x, y);
                    if (x < 28 || x > 820 || y < 28 || y > 537) assertEquals(plateau.getRGB(x, y), rgb, voie + ", la piste en " + x + ", " + y);
                    if (x < 45 || x > 803 || y < 45 || y > 520) {
                        if ((x == 31 || x == 816) && y >= 45 && y <= 520 || (y == 31 || y == 533) && x >= 45 && x <= 803) bord.merge(rgb, 1, Integer::sum);
                    } else {
                        dedans.merge(rgb, 1, Integer::sum);
                    }
                }
            }
            assertEquals(1, bord.size(), voie + " : un dessin touche le bord");
            fonds.addAll(bord.keySet());
            for (Couleur ligne : Couleur.values()) {
                int points = dedans.getOrDefault(Theme.couleur(ligne).getRGB(), 0);
                if (ligne == route.getCouleur()) assertTrue(points > 2500, voie + " : " + points + " points à sa couleur");
                else assertEquals(0, points, voie + " : on voit encore " + ligne);
            }
        }
        assertEquals(Couleur.values().length, fonds.size(), "le fond rappelle la couleur de la ligne");
        panneau.choisir(null);
        panneau.approcher(0);
        assertArrayEquals(pixels(plateau), pixels(peindre(panneau, 1)), "tout le plateau revient");
    }

    /** Vers une route du bord, seul le réseau s'approche : la piste des scores et ses jetons n'entrent pas dans la vue. */
    @Test void laPisteDesScoresResteAuBord() {
        panneau.setSize(LARGEUR, HAUTEUR);
        dessiner(tableRouge(90, Map.of()));
        panneau.choisir(routes.get(0));   // Valdoie Mairie – Méchelle, tout à gauche
        panneau.approcher(.2);
        int[] vue = pixels(peindre(panneau, 1)), rouges = IntStream.range(0, vue.length).filter(i -> vue[i] == Theme.couleur(CouleurPion.ROUGE).getRGB()).toArray();
        assertTrue(rouges.length > 500, "le jeton est toujours là");
        assertTrue(Arrays.stream(rouges).allMatch(i -> i % LARGEUR < 66), "un seul jeton, sur la piste");
    }

    /** Au départ de la plongée et au retour, l'image ne saute pas : c'est encore, ou déjà, celle de tout le plateau. */
    @Test void laVuePartDeToutLePlateauEtYRevient() {
        panneau.setSize(848, 565);
        Route route = route(Couleur.LIGNE_X, 6), voisine = route(Couleur.LIGNE_D, 5);
        dessiner(tableRouge(0, Map.of(voisine.getIdRoute(), CouleurPion.BLEU)));
        panneau.montrer(new TicketVisible(1, TypeSeance.TD, "Clémenceau", "Recouvrance", Site.BELFORT, "Salle", 9, false));
        panneau.choisir(route);
        assertEquals(0, saut(), "au départ");
        dessiner(tableRouge(15, Map.of(voisine.getIdRoute(), CouleurPion.BLEU, route.getIdRoute(), CouleurPion.ROUGE)));
        assertEquals(0, saut(), "au retour");
    }

    /** Le plateau qui s'étire est celui de maintenant : une autre route choisie, un réseau éclairé ou un ticket montré s'y voient aussitôt. */
    @Test void lePlateauQuiSEtireEstAJour() {
        panneau.setSize(848, 565);
        Route route = route(Couleur.LIGNE_X, 6), voisine = route(Couleur.LIGNE_D, 5);
        TicketVisible ticket = new TicketVisible(1, TypeSeance.TD, "Clémenceau", "Recouvrance", Site.BELFORT, "Salle", 9, false);
        for (Runnable geste : List.<Runnable>of(() -> panneau.choisir(voisine), () -> panneau.eclairer(CouleurPion.BLEU), () -> panneau.montrer(ticket))) {
            int[][] vues = Stream.of(false, true).map(dejaDessine -> {
                panneau.eclairer(null);
                panneau.montrer(null);
                panneau.afficher(tableRouge(0, Map.of(voisine.getIdRoute(), CouleurPion.BLEU)));   // tout sera à redessiner
                panneau.choisir(route);
                panneau.approcher(.2);
                if (dejaDessine) peindre(panneau, 1);
                geste.run();
                return pixels(peindre(panneau, 1));
            }).toArray(int[][]::new);
            assertArrayEquals(vues[0], vues[1]);
        }
    }

    /** Un autre joueur vient de prendre la voie d'à côté : ses pions ne sont pas sur la route choisie. */
    @Test void dePresLesPionsDUneAutreRouteNeSeVoientPas() {
        panneau.setSize(848, 565);
        Route prise = routes.get(19), choisie = routes.get(20);   // les deux voies de Clémenceau – République
        int[][] vues = Stream.of(Map.<Integer, CouleurPion>of(), Map.of(prise.getIdRoute(), CouleurPion.BLEU)).map(routesPrises -> {
            dessiner(tableRouge(0, routesPrises));
            panneau.choisir(choisie);
            panneau.approcher(1);
            return pixels(peindre(panneau, 1));
        }).toArray(int[][]::new);
        assertArrayEquals(vues[0], vues[1]);
    }

    /** On ne choisit pas une route que l'on ne voit pas, ni pendant la plongée, ni pendant le retour. */
    @Test void dePresLaSourisNeDesigneRien() {
        panneau.setSize(848, 565);
        Route route = routes.get(40), autre = routes.get(12);
        Point arret = versPanneau(donnees.getPositions().get(autre.getDepart().getId()));
        for (double approche : new double[]{0, .5, 1}) {
            panneau.choisir(route);
            panneau.approcher(approche);
            survoler(milieu(autre));
            assertNull(panneau.survole(), "à " + approche);
            survoler(arret);
            assertNull(panneau.lieuSurvole(), "à " + approche);
        }
        panneau.choisir(null);
        panneau.approcher(.5);
        survoler(milieu(autre));
        assertNull(panneau.survole(), "au retour");
        panneau.approcher(0);
        assertSame(autre, panneau.survole(), "revenue, la vue montre ce qui est sous la souris, même immobile");
    }

    /** Un clic à côté de la route y renonce ; ni celui qui vient de la choisir, ni un clic sur elle. */
    @Test void dePresUnClicACoteDeLaRouteYRenonce() {
        panneau.setSize(848, 565);
        Route route = routes.get(40);
        List<String> gestes = new ArrayList<>();
        panneau.quandChoisi(choisie -> {
            gestes.add("choisir");
            panneau.choisir(choisie);
            panneau.approcher(1);
        });
        panneau.quandRenonce(() -> gestes.add("renoncer"));

        cliquer(new Point(40, 300), MouseEvent.BUTTON1);
        cliquer(milieu(route), MouseEvent.BUTTON1);
        panneau.dispatchEvent(new MouseEvent(panneau, MouseEvent.MOUSE_PRESSED, 0, InputEvent.BUTTON1_DOWN_MASK, 40, 300, 2, false, MouseEvent.BUTTON1));
        cliquer(new Point(424, 282), MouseEvent.BUTTON1);   // au milieu du cadre : sur la route
        cliquer(new Point(40, 300), MouseEvent.BUTTON3);
        assertEquals(List.of("choisir"), gestes);

        cliquer(new Point(40, 300), MouseEvent.BUTTON1);
        assertEquals(List.of("choisir", "renoncer"), gestes);
        panneau.choisir(null);
        cliquer(new Point(40, 300), MouseEvent.BUTTON1);
        assertEquals(List.of("choisir", "renoncer"), gestes, "pendant le retour, il n'y a plus rien à quoi renoncer");
    }

    /** Le nombre de points qui changent nettement entre tout le plateau et le tout début de la plongée. */
    private long saut() {
        panneau.approcher(0);
        int[] avant = pixels(peindre(panneau, 1));
        panneau.approcher(.005);
        int[] apres = pixels(peindre(panneau, 1));
        return IntStream.range(0, avant.length).filter(i -> IntStream.of(16, 8, 0).anyMatch(d -> Math.abs((avant[i] >> d & 255) - (apres[i] >> d & 255)) > 60)).count();
    }

    // ------------------------------------------------------------------ la prise d'une route

    /** Du départ vers l'arrivée de la route, le premier véhicule va au plus loin ; à la fin, l'image est celle d'une route prise depuis longtemps. */
    @Test void lesVehiculesArriventUnParUn() {
        panneau.setSize(LARGEUR, HAUTEUR);
        Route route = route(Couleur.LIGNE_X, 6);
        BufferedImage libre = dessiner(tableRouge(0, Map.of())), finie = dessiner(tableRouge(15, Map.of(route.getIdRoute(), CouleurPion.ROUGE)));
        assertSame(route, panneau.nouvelleRoute());
        panneau.poser(0);
        assertEquals(List.of(), casesOccupees(libre, route));
        panneau.poser(.265);
        assertEquals(List.of(5), casesOccupees(libre, route).stream().filter(i -> i > 3).toList());
        panneau.poser(1);
        assertEquals(List.of(0, 1, 2, 3, 4, 5), casesOccupees(libre, route));
        assertArrayEquals(pixels(finie), pixels(peindre(panneau, 1)));

        BufferedImage ensuite = dessiner(tableRouge(15, Map.of(route.getIdRoute(), CouleurPion.ROUGE)));
        assertNull(panneau.nouvelleRoute(), "le joueur suivant voit une route déjà prise");
        assertArrayEquals(pixels(finie), pixels(ensuite));
    }

    /** Le jeton part quand tous les véhicules sont arrivés, et suit la piste jusqu'au nouveau score. */
    @Test void leJetonAvanceApresLesVehicules() {
        panneau.setSize(LARGEUR, HAUTEUR);
        Route route = route(Couleur.LIGNE_X, 6);
        dessiner(tableRouge(20, Map.of()));
        dessiner(tableRouge(35, Map.of(route.getIdRoute(), CouleurPion.ROUGE)));
        panneau.poser(.5);
        assertTrue(jetonRouge().distance(1332, 34) < 2);
        double[] avant = {1332};
        for (double avancement = .7; avancement < 1; avancement += .02) {
            panneau.poser(avancement);
            Point p = jetonRouge();
            assertTrue(p.y == 34 && p.x >= avant[0] || p.x > 1880, "au retour ou hors de la piste : " + p);
            avant[0] = p.x;
        }
        panneau.poser(1);
        assertTrue(jetonRouge().distance(1943, 360) < 2);
    }

    /** La route que le joueur payait : ses pions arrivent de près et y restent un instant, puis la vue revient pendant que le jeton avance. */
    @Test void laRoutePayeeSePrendDePres() {
        panneau.setSize(LARGEUR, HAUTEUR);
        Route route = route(Couleur.LIGNE_X, 6);
        EtatVisible avant = tableRouge(20, Map.of()), apres = tableRouge(35, Map.of(route.getIdRoute(), CouleurPion.ROUGE));
        dessiner(avant);
        BufferedImage finie = dessiner(apres);
        dessiner(avant);
        panneau.choisir(route);
        panneau.approcher(1);
        int[] vide = pixels(peindre(panneau, 1));

        panneau.afficher(apres);
        List<Long> pions = new ArrayList<>();
        double avancement = 0;
        for (; avancement < 1; avancement += .02) {
            panneau.poser(avancement);
            if (panneau.approche() < 1) break;
            int[] vue = pixels(peindre(panneau, 1));
            pions.add(IntStream.range(0, vue.length).filter(i -> vue[i] != vide[i]).count());
            assertTrue(jetonRouge().distance(1332, 34) < 2, "à " + avancement);
        }
        assertEquals(0, pions.get(0), "aucun pion au départ");
        for (int i = 1; i < pions.size(); i++) assertTrue(pions.get(i) >= .99 * pions.get(i - 1), "ils arrivent un par un : " + pions);
        assertTrue(pions.stream().filter(pions.get(pions.size() - 1)::equals).count() > 5, "tous là, on les voit un instant : " + pions);
        assertTrue(avancement > .5 && avancement < .85, "la vue revient à " + avancement);

        double approche = 1;
        for (; avancement < 1; avancement += .02) {
            panneau.poser(avancement);
            assertTrue(panneau.approche() < approche);
            approche = panneau.approche();
            peindre(panneau, 1);
        }
        panneau.poser(1);
        assertEquals(0, saut(), "les pions sont aussi sur le plateau qui revient");
        panneau.approcher(0);
        assertArrayEquals(pixels(finie), pixels(peindre(panneau, 1)));
    }

    // ------------------------------------------------------------------ outils

    /** La table quand le joueur rouge a ce score et ces routes. */
    private static EtatVisible tableRouge(int score, Map<Integer, CouleurPion> routesPrises) {
        return new EtatVisible("4821", 2, EtatPartie.EN_COURS, List.of(joueur(CouleurPion.ROUGE, score)), CouleurPion.BLEU, false, routesPrises, List.of(),
                CouleurPion.ROUGE, List.of(), List.of(), List.of());
    }

    /** Le centre du jeton rouge, seul point rouge de la piste. */
    private Point jetonRouge() {
        int[] vue = pixels(peindre(panneau, 1)), rouges = IntStream.range(0, vue.length).filter(i -> vue[i] == Theme.couleur(CouleurPion.ROUGE).getRGB())
                .filter(i -> i / LARGEUR < 66 || i % LARGEUR > LARGEUR - 66).toArray();
        return new Point((int) Math.round(Arrays.stream(rouges).map(i -> i % LARGEUR).average().orElseThrow()), (int) Math.round(Arrays.stream(rouges).map(i -> i / LARGEUR).average().orElseThrow()));
    }

    /** Les cases de la route où l'image a changé en leur milieu. */
    private List<Integer> casesOccupees(BufferedImage libre, Route route) {
        BufferedImage vue = peindre(panneau, 1);
        Point2D a = donnees.getPositions().get(route.getDepart().getId()), b = donnees.getPositions().get(route.getArrivee().getId());
        double longueur = a.distance(b), ecart = 12.3 * donnees.getCotes().get(route.getIdRoute());
        return IntStream.range(0, route.getLongueur()).filter(i -> {
            double x = (26 + (i + .5) * (longueur - 52) / route.getLongueur()) / longueur;
            return changements(libre, vue, (int) (a.getX() + x * (b.getX() - a.getX()) - ecart * (b.getY() - a.getY()) / longueur),
                    (int) (a.getY() + x * (b.getY() - a.getY()) + ecart * (b.getX() - a.getX()) / longueur), 3) > 40;
        }).boxed().toList();
    }

    private void survoler(Point p) {
        panneau.dispatchEvent(new MouseEvent(panneau, MouseEvent.MOUSE_MOVED, 0, 0, p.x, p.y, 0, false));
    }

    private Point versPanneau(Point2D p) {
        double echelle = Math.min(panneau.getWidth() / (double) LARGEUR, panneau.getHeight() / (double) HAUTEUR);
        return new Point((int) Math.round((panneau.getWidth() - LARGEUR * echelle) / 2 + p.getX() * echelle), (int) Math.round((panneau.getHeight() - HAUTEUR * echelle) / 2 + p.getY() * echelle));
    }

    private Route route(Couleur couleur, int longueur) {
        return routes.stream().filter(route -> route.getCouleur() == couleur && route.getLongueur() == longueur).findFirst().orElseThrow();
    }

    /** La couleur de chaque ligne sur cette image du plateau : la médiane, en rouge, vert et bleu, des points d'une de ses voies. */
    private List<int[]> teintes(BufferedImage vue) {
        return Arrays.stream(Couleur.values()).map(couleur -> {
            Route route = routes.stream().filter(r -> r.getCouleur() == couleur).findFirst().orElseThrow();
            Shape voie = PanneauPlateau.zone(donnees.getPositions().get(route.getDepart().getId()),
                    donnees.getPositions().get(route.getArrivee().getId()), donnees.getCotes().get(route.getIdRoute()));
            int[] points = IntStream.range(0, LARGEUR * HAUTEUR).filter(i -> voie.contains(i % LARGEUR, i / LARGEUR)).map(i -> vue.getRGB(i % LARGEUR, i / LARGEUR)).toArray();
            return IntStream.of(16, 8, 0).map(decalage -> Arrays.stream(points).map(point -> point >> decalage & 255).sorted().toArray()[points.length / 2]).toArray();
        }).toList();
    }

    private static JoueurVisible joueur(CouleurPion couleur, int score) {
        return new JoueurVisible("Joueur", couleur, 28, score, false, 0, false, List.of());
    }

    /** L'écran du joueur rouge, qui a encore tous ses pions. */
    private static EtatVisible etat(List<JoueurVisible> joueurs, CouleurPion courant, boolean deuxiemeCarte, List<CarteVisible> main) {
        return new EtatVisible("4821", 2, EtatPartie.EN_COURS, joueurs, courant, deuxiemeCarte, Map.of(), List.of(), CouleurPion.ROUGE, main, List.of(), List.of());
    }

    private BufferedImage dessiner(EtatVisible etat) {
        panneau.afficher(etat);
        return peindre(panneau, 1);
    }

    /** Le milieu d'une voie dans le panneau, calculé sans passer par lui. */
    private Point milieu(Route route) {
        Point2D a = donnees.getPositions().get(route.getDepart().getId()), b = donnees.getPositions().get(route.getArrivee().getId());
        double ecart = 12.3 * donnees.getCotes().get(route.getIdRoute()) / a.distance(b);
        double x = (a.getX() + b.getX()) / 2 - ecart * (b.getY() - a.getY()), y = (a.getY() + b.getY()) / 2 + ecart * (b.getX() - a.getX());
        double echelle = Math.min(panneau.getWidth() / (double) LARGEUR, panneau.getHeight() / (double) HAUTEUR);
        return new Point((int) Math.round((panneau.getWidth() - LARGEUR * echelle) / 2 + x * echelle),
                (int) Math.round((panneau.getHeight() - HAUTEUR * echelle) / 2 + y * echelle));
    }

    private void cliquer(Point p, int bouton) {
        panneau.dispatchEvent(new MouseEvent(panneau, MouseEvent.MOUSE_PRESSED, 0, InputEvent.getMaskForButton(bouton), p.x, p.y, 1, false, bouton));
    }

    private BufferedImage dessiner(JPanel composant, int echelle, Map<Integer, CouleurPion> routesPrises) {
        panneau.afficher(new EtatVisible("4821", 2, EtatPartie.EN_COURS, List.of(), CouleurPion.ROUGE, false, routesPrises, List.of(),
                CouleurPion.ROUGE, List.of(), List.of(), List.of()));
        return peindre(composant, echelle);
    }

    private static BufferedImage peindre(JPanel composant, int echelle) {
        BufferedImage vue = new BufferedImage(composant.getWidth() * echelle, composant.getHeight() * echelle, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = vue.createGraphics();
        g.scale(echelle, echelle);
        composant.printAll(g);
        g.dispose();
        return vue;
    }

    private static int[] pixels(BufferedImage image) {
        return ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
    }

    /** Le nombre de pixels différents dans un carré centré en (cx, cy). */
    private static int changements(BufferedImage avant, BufferedImage apres, int cx, int cy, int rayon) {
        int nombre = 0;
        for (int y = cy - rayon; y <= cy + rayon; y++)
            for (int x = cx - rayon; x <= cx + rayon; x++) if (avant.getRGB(x, y) != apres.getRGB(x, y)) nombre++;
        return nombre;
    }
}
