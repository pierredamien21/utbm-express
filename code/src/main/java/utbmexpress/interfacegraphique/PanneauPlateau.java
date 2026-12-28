package utbmexpress.interfacegraphique;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import utbmexpress.modele.Couleur;
import utbmexpress.modele.CouleurPion;
import utbmexpress.modele.EtatVisible;
import utbmexpress.modele.EtatVisible.JoueurVisible;
import utbmexpress.modele.EtatVisible.TicketVisible;
import utbmexpress.modele.Plateau;
import utbmexpress.modele.Route;

/**
 * Le plateau cliquable : l'image du réseau, les pions sur les routes prises, puis les noms par-dessus.
 * Tout y est placé en pixels de l'image.
 */
public class PanneauPlateau extends PanneauDessine<Route> {
    // En pixels de l'image : retrait au bord des lieux, demi-écart entre deux voies, largeur d'une voie
    static final double RETRAIT = 26, ECART = 12.3, LARGEUR = 21;
    /** La largeur de la piste des scores, tout autour de l'image, et l'arrondi des coins du réseau. */
    static final double PISTE = 66, COIN = 21;
    /** Autour d'un arrêt ou d'un bâtiment, là où la souris le désigne ; aucune voie n'y passe. */
    private static final double RAYON_LIEU = 26;
    /** En millisecondes : le trajet d'un véhicule jusqu'à sa case, et le temps entre deux départs. */
    private static final int DUREE_TRAJET = 480, ECART_DEPARTS = 130;
    /** De près, le temps où les pions arrivés restent seuls à l'écran, puis celui que met la vue pour revenir : autant que pour venir. */
    static final int PAUSE = 650, DUREE_PLONGEE = 750;

    private final BufferedImage fond = Dessins.image("plateau.jpg");
    private final BufferedImage noms = Dessins.image("noms.png");
    private final Plateau plateau;
    private final Map<String, Point2D> positions;
    private final Map<Integer, Integer> cotes;
    private final Map<Route, Shape> zones = new LinkedHashMap<>();
    /** Les positions par nom de lieu : c'est ainsi qu'un ticket désigne les siens. */
    private final Map<String, Point2D> parNom = new HashMap<>();
    // À la résolution de l'écran : le réseau, le même avec la partie en cours, et les noms. Les dessiner est long, les recopier presque immédiat.
    private BufferedImage reseau;
    private BufferedImage dessous;
    private BufferedImage dessus;
    /** Tout ce que montre le panneau, en une seule image : elle s'étire pendant que la vue plonge vers une route ou en revient. */
    private BufferedImage ensemble;
    private EtatVisible etat, precedent;
    private Route choisie;
    /** La route que l'on voit de près, encore la même quand la vue en revient. L'approche va de 0, tout le plateau, à 1, cette route seule. */
    private Route visee;
    private double approche;
    private Runnable renonce = () -> { };
    /** La route qui vient d'être prise, null s'il n'y en a pas : ses pions se dessinent à part, car ils arrivent un par un. */
    private Route nouvelle;
    private double prise;
    /** Vrai si c'est la route que le joueur payait : il y voit arriver ses pions de près. */
    private boolean priseDePres;
    private String lieuSurvole;
    /** Le joueur dont on fait ressortir le réseau, null d'ordinaire, et ce que devient alors le dessous. */
    CouleurPion eclaire;
    private BufferedImage dessousEclaire;
    /** Le ticket dont les deux lieux sont entourés, null s'il n'y en a pas. */
    TicketVisible ticket;
    /** Le score où est chaque jeton en ce moment ; entre deux cases, il est en train d'avancer. */
    final Map<CouleurPion, Double> jetons = new EnumMap<>(CouleurPion.class);

    /** Les positions des lieux et les côtés des voies viennent des fichiers de données ; le modèle les ignore. */
    public PanneauPlateau(Plateau plateau, Map<String, Point2D> positions, Map<Integer, Integer> cotes) {
        this.plateau = plateau;
        this.positions = positions;
        this.cotes = cotes;
        for (Route route : plateau.getRoutes()) {
            zones.put(route, zone(depart(route), arrivee(route), cotes.get(route.getIdRoute())));
            parNom.put(route.getDepart().getNom(), depart(route));
            parNom.put(route.getArrivee().getNom(), arrivee(route));
        }
    }

    public void afficher(EtatVisible etat) {
        precedent = this.etat == null ? etat : this.etat;
        this.etat = etat;
        nouvelle = zones.keySet().stream().filter(route -> occupant(route) != null && !precedent.routesPrises().containsKey(route.getIdRoute())).findFirst().orElse(null);
        prise = 1;
        priseDePres = nouvelle != null && nouvelle == choisie;
        choisie = null;
        dessous = null;
        etat.joueurs().forEach(joueur -> jetons.put(joueur.couleur(), (double) joueur.score()));
        redessiner();
    }

    Route nouvelleRoute() {
        return nouvelle;
    }

    boolean priseDePres() {
        return priseDePres;
    }

    /** Le temps d'une prise de route, en millisecondes : l'arrivée des véhicules, puis la course du jeton. De près, la vue revient pendant cette course. */
    int dureePrise() {
        return departDuJeton() + (priseDePres ? DUREE_PLONGEE : Math.max(250, Math.min(700, 60 * nouvelle.points())));
    }

    private int departDuJeton() {
        return dureeVehicules() + (priseDePres ? PAUSE : 0);
    }

    private int dureeVehicules() {
        int duree = DUREE_TRAJET + ECART_DEPARTS * (nouvelle.getLongueur() - 1);
        return priseDePres ? duree * 5 / 3 : duree;   // de près, ils ont plus de chemin à faire à l'écran
    }

    /** La prise de la dernière route, à cet avancement de 0 à 1. */
    void poser(double avancement) {
        prise = avancement;
        CouleurPion joueur = occupant(nouvelle);
        double depart = (double) departDuJeton() / dureePrise(), course = Animation.part(avancement, depart, 1);
        jetons.put(joueur, Animation.entre(precedent.joueur(joueur).score(), etat.joueur(joueur).score(), course));
        if (priseDePres && avancement > depart) approche = (1 - avancement) / (1 - depart);
        repaint();
    }

    /** Pose le jeton de chaque joueur sur ce score ; entre deux cases, il est en train d'avancer. */
    void avancerJetons(Map<CouleurPion, Double> scores) {
        jetons.putAll(scores);
        repaint();
    }

    /** Fait ressortir le réseau de ce joueur ; null : tous les réseaux se valent. */
    void eclairer(CouleurPion joueur) {
        if (joueur == eclaire) return;
        eclaire = joueur;
        dessousEclaire = null;
        ensemble = null;
        repaint();
    }

    /** Entoure les deux lieux de ce ticket ; null : aucun. */
    void montrer(TicketVisible ticket) {
        if (ticket == this.ticket) return;
        this.ticket = ticket;
        ensemble = null;
        repaint();
    }

    /** La route que le joueur est en train de payer, null s'il n'y en a pas. */
    void choisir(Route route) {
        choisie = route;
        if (route != null) visee = route;
        ensemble = null;
        redessiner();
    }

    double approche() {
        return approche;
    }

    /** Place la vue entre tout le plateau, 0, et la dernière route choisie, 1. */
    void approcher(double approche) {
        this.approche = approche;
        redessiner();
    }

    /** De près, un clic à côté de la route choisie. */
    void quandRenonce(Runnable ecouteur) {
        renonce = ecouteur;
    }

    // ------------------------------------------------------------------ du plateau à la fenêtre

    /** Le plateau garde ses proportions, au milieu du panneau. */
    @Override AffineTransform versFenetre() {
        double l = fond.getWidth(), h = fond.getHeight();
        double e = Math.min(getWidth() / l, getHeight() / h);
        AffineTransform t = new AffineTransform();
        t.translate((getWidth() - l * e) / 2, (getHeight() - h * e) / 2);
        t.scale(e, e);
        return t;
    }

    /** Dans la fenêtre, la place du réseau, entourée par la piste des scores ; à cette distance de la piste, en pixels de l'image. */
    private Rectangle2D interieur(double retrait) {
        double bord = PISTE + retrait;
        return versFenetre().createTransformedShape(new Rectangle2D.Double(bord, bord, fond.getWidth() - 2 * bord, fond.getHeight() - 2 * bord)).getBounds2D();
    }

    private GrosPlan grosPlan() {
        return new GrosPlan(visee, cotes.get(visee.getIdRoute()), plateau, positions, versFenetre(), interieur(0), approche);
    }

    /** Le repère d'une voie de a vers b : l'origine est en a et l'axe des x suit la voie. */
    static AffineTransform repere(Point2D a, Point2D b) {
        AffineTransform t = AffineTransform.getTranslateInstance(a.getX(), a.getY());
        t.rotate(b.getX() - a.getX(), b.getY() - a.getY());
        return t;
    }

    /** Zone cliquable d'une voie de a vers b ; cote : 0, ou -1 et 1 pour une route double. */
    static Shape zone(Point2D a, Point2D b, int cote) {
        return repere(a, b).createTransformedShape(new Rectangle2D.Double(
                RETRAIT, cote * ECART - LARGEUR / 2, a.distance(b) - 2 * RETRAIT, LARGEUR));
    }

    /** Vrai dès qu'une route est choisie, et jusqu'à ce que la vue en soit revenue : on ne désigne pas ce que l'on ne voit pas. */
    private boolean estDePres() {
        return choisie != null || approche > 0;
    }

    @Override void cliquerAilleurs(Point p) {
        if (choisie != null && !grosPlan().touche(p)) renonce.run();
    }

    /** La voie touchée ou, à défaut, celle qui est juste à côté : à l'écran, elles sont fines. */
    @Override Route sous(Point2D p) {
        if (estDePres()) return null;
        for (double marge : new double[]{.1, 9}) {
            for (Map.Entry<Route, Shape> z : zones.entrySet())
                if (z.getValue().intersects(p.getX() - marge, p.getY() - marge, 2 * marge, 2 * marge)) return z.getKey();
            if (lieuSous(p) != null) return null;
        }
        return null;
    }

    private String lieuSous(Point2D p) {
        return parNom.keySet().stream().filter(nom -> parNom.get(nom).distance(p) < RAYON_LIEU).findFirst().orElse(null);
    }

    @Override void sourisDeplacee() {
        String lieu = souris() == null || estDePres() || sous(souris()) != null ? null : lieuSous(souris());
        if (Objects.equals(lieu, lieuSurvole)) return;
        lieuSurvole = lieu;
        repaint();
    }

    /** Le lieu dont le nom est affiché en grand, null s'il n'y en a pas. */
    String lieuSurvole() {
        return lieuSurvole;
    }

    private Point2D depart(Route route) {
        return positions.get(route.getDepart().getId());
    }

    private Point2D arrivee(Route route) {
        return positions.get(route.getArrivee().getId());
    }

    /** La couleur du joueur qui occupe cette route, null si elle est libre. */
    private CouleurPion occupant(Route route) {
        return etat == null ? null : etat.routesPrises().get(route.getIdRoute());
    }

    /** À son tour, vrai si le joueur peut prendre cette route maintenant. */
    private boolean estPrenable(Route route) {
        return etat != null && etat.aMonTour() && !etat.deuxiemeCarte() && !etat.couleursPour(route, plateau).isEmpty();
    }

    // ------------------------------------------------------------------ dessin

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        Dessins.lisser(g);
        Dessins.caler(g);
        double ecran = g.getTransform().getScaleX();   // 2 sur un écran réglé à 200 %
        AffineTransform pixelPourPixel = AffineTransform.getScaleInstance(1 / ecran, 1 / ecran);
        if (dessus == null || dessus.getWidth() != (int) Math.ceil(getWidth() * ecran) || dessus.getHeight() != (int) Math.ceil(getHeight() * ecran)) {
            reseau = Dessins.calque(getWidth(), getHeight(), ecran, this::dessinerReseau);
            dessus = Dessins.calque(getWidth(), getHeight(), ecran, q -> {
                q.transform(versFenetre());
                dessinerImage(q, noms);
            });
            dessous = null;
        }
        if (dessous == null) {
            dessous = Dessins.calque(getWidth(), getHeight(), ecran, q -> {
                q.drawImage(reseau, pixelPourPixel, null);
                q.transform(versFenetre());
                dessiner(q);
            });
            dessousEclaire = null;
            ensemble = null;
        }
        if (eclaire != null && dessousEclaire == null) {
            dessousEclaire = Dessins.calque(getWidth(), getHeight(), ecran, q -> {
                q.drawImage(dessous, pixelPourPixel, null);
                q.transform(versFenetre());
                dessinerReseauEclaire(q);
            });
        }

        if (approche == 0) dessinerToutLePlateau(g, pixelPourPixel);
        else dessinerDePres(g, ecran, pixelPourPixel);
        if (survole() != null) dessinerBulle(g, survole());
        if (lieuSurvole != null) dessinerNom(g, lieuSurvole);
        g.dispose();
    }

    /** La piste des scores ne bouge pas ; à l'intérieur, la vue s'approche de la route ou en revient. */
    private void dessinerDePres(Graphics2D g, double ecran, AffineTransform pixelPourPixel) {
        if (approche > .9 && visee == nouvelle && arriveeDesPions() < 1) ensemble = null;   // de si près, on ne la voit plus : elle sera refaite une fois les pions arrivés, quand rien ne bouge
        else if (ensemble == null) ensemble = Dessins.calque(getWidth(), getHeight(), ecran, q -> dessinerToutLePlateau(q, pixelPourPixel));
        Area piste = new Area(new Rectangle2D.Double(0, 0, getWidth(), getHeight()));
        piste.subtract(new Area(interieur(COIN)));   // sous les coins arrondis du gros plan, il faut encore le plateau
        Graphics2D q = (Graphics2D) g.create();
        q.clip(piste);
        dessinerToutLePlateau(q, pixelPourPixel);
        q.dispose();
        grosPlan().dessiner(g, ensemble, voie -> {
            if (visee == nouvelle) poserNouvelle(voie);
        });
    }

    private void dessinerToutLePlateau(Graphics2D g, AffineTransform pixelPourPixel) {
        g.drawImage(eclaire == null ? dessous : dessousEclaire, pixelPourPixel, null);
        Graphics2D q = (Graphics2D) g.create();
        q.transform(versFenetre());   // jamais setTransform, qui effacerait la place du panneau et l'échelle de l'écran
        if (etat != null) etat.joueurs().forEach(joueur -> poserJeton(q, joueur.couleur()));
        if (ticket != null) for (String lieu : List.of(ticket.depart(), ticket.arrivee())) cercler(q, Dessins.rond(parNom.get(lieu).getX(), parNom.get(lieu).getY(), 44), Theme.couleur(ticket.site()));
        if (nouvelle != null && eclaire == null) poserNouvelle(q);
        if (choisie != null) entourer(q, choisie);
        if (survole() != null && survole() != choisie) entourer(q, survole());
        q.dispose();
        g.drawImage(dessus, pixelPourPixel, null);
    }

    private void dessinerReseau(Graphics2D g) {
        int l = fond.getWidth(), h = fond.getHeight(), bord = 12;
        g.transform(versFenetre());
        g.setColor(Color.WHITE);
        g.fill(Dessins.arrondi(0, 0, l, h, 28));
        g.clip(new Rectangle2D.Double(bord, bord, l - 2 * bord, h - 2 * bord));   // le bord de l'image est blanc : les coins restent ronds
        dessinerImage(g, fond);
    }

    /** Un voile blanc à l'intérieur de la piste des scores, et par-dessus les seuls pions de ce joueur. */
    private void dessinerReseauEclaire(Graphics2D g) {
        if (nouvelle != null) poserPions(g, nouvelle, occupant(nouvelle), 1);
        g.setColor(new Color(255, 255, 255, 185));
        g.fill(new Rectangle2D.Double(PISTE, PISTE, fond.getWidth() - 2 * PISTE, fond.getHeight() - 2 * PISTE));
        for (Route route : zones.keySet())
            if (occupant(route) == eclaire) poserPions(g, route, eclaire, 1);
    }

    /** Ce qui change avec la partie : les pions et, à son tour, les routes que le joueur ne peut pas prendre, estompées. */
    @Override void dessiner(Graphics2D g) {
        if (etat == null) return;
        for (Route route : zones.keySet()) {
            if (!etat.aMonTour() || estPrenable(route)) continue;   // une route prise n'est pas à part : ses pions cachent le voile
            g.setColor(new Color(255, 255, 255, route.getCouleur() == Couleur.TER ? 210 : 165));   // à 165, le TER presque noir prend le gris des routes grises
            g.fill(zones.get(route));
        }
        for (Route route : zones.keySet())   // après les voiles : près d'une gare, des voies se recouvrent
            if (occupant(route) != null && route != nouvelle) poserPions(g, route, occupant(route), 1);
    }

    /** Le jeton d'un joueur, sur la case de son score ou entre deux cases. À égalité, les jetons se décalent le long de la piste. */
    private void poserJeton(Graphics2D g, CouleurPion joueur) {
        double score = jetons.get(joueur), suite = score - Math.floor(score);
        List<CouleurPion> memeCase = etat.joueurs().stream().map(JoueurVisible::couleur).filter(autre -> (jetons.get(autre) - score) % 100 == 0).toList();
        double decalage = 17 * (memeCase.indexOf(joueur) - (memeCase.size() - 1) / 2.);
        Point2D a = casePiste((int) Math.floor(score), decalage), b = casePiste((int) Math.floor(score) + 1, decalage);
        double x = Animation.entre(a.getX(), b.getX(), suite), y = Animation.entre(a.getY(), b.getY(), suite);
        g.setColor(new Color(12, 20, 30, 90));
        g.fill(Dessins.rond(x, y + 5, 19));
        g.setColor(Color.WHITE);
        g.fill(Dessins.rond(x, y, 20));
        g.setColor(Theme.couleur(joueur));
        g.fill(Dessins.rond(x, y, 15));
    }

    /** Le centre d'une case de la piste, décalé le long de son côté. Elle a cent cases : après 99, on repart de 0. */
    private static Point2D casePiste(int score, double decalage) {
        int s = Math.floorMod(score, 100);
        if (s < 30) return new Point2D.Double(84 + 62.41 * s + decalage, 34);
        if (s < 50) return new Point2D.Double(1943, 47 + 62.58 * (s - 30) + decalage);
        if (s < 80) return new Point2D.Double(1893 - 63.66 * (s - 50) + decalage, 1285);
        return new Point2D.Double(34, 1236 - 60.6 * (s - 80) + decalage);
    }

    /** Réduite de plus de moitié d'un seul coup, une image perd ses traits fins : elle est d'abord réduite de moitié. */
    private static void dessinerImage(Graphics2D g, BufferedImage image) {
        int l = image.getWidth(), h = image.getHeight();
        if (g.getTransform().getScaleX() < .5) {
            BufferedImage moitie = new BufferedImage(l / 2, h / 2, BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D q = moitie.createGraphics();
            Dessins.lisser(q);
            q.drawImage(image, 0, 0, l / 2, h / 2, null);
            q.dispose();
            image = moitie;
        }
        g.drawImage(image, 0, 0, l, h, null);
    }

    /** Les pions de la dernière route prise, là où ils en sont. */
    private void poserNouvelle(Graphics2D g) {
        poserPions(g, nouvelle, occupant(nouvelle), arriveeDesPions());
    }

    /** De 0, tous au départ de la route, à 1, chacun sur sa case. */
    private double arriveeDesPions() {
        return Math.min(1, prise * dureePrise() / dureeVehicules());
    }

    /** Un véhicule par case. À l'avancement 0, tous sont au départ de la route ; le premier à partir va au plus loin. */
    private void poserPions(Graphics2D graphics, Route route, CouleurPion couleur, double avancement) {
        int cases = route.getLongueur();
        double distance = depart(route).distance(arrivee(route)), jeu = 10, longueur = (distance - 2 * RETRAIT - 4 - (cases - 1) * jeu) / cases;
        AffineTransform repere = repere(depart(route), arrivee(route));
        double y = cotes.get(route.getIdRoute()) * ECART - 10.75, temps = avancement * (DUREE_TRAJET + ECART_DEPARTS * (cases - 1));
        Graphics2D g = (Graphics2D) graphics.create();
        if (avancement < 1) g.clip(repere.createTransformedShape(new Rectangle2D.Double(0, -60, distance, 120)));   // ils sortent de sous l'arrêt
        for (int i = 0; i < cases; i++) {
            double depart = ECART_DEPARTS * (cases - 1 - i), trajet = Animation.part(temps, depart, depart + DUREE_TRAJET);
            Dessins.vehicule(g, repere, Animation.entre(-longueur - 8, RETRAIT + 2 + i * (longueur + jeu), trajet), y, longueur, 21.5, couleur);
        }
        g.dispose();
    }

    /** La route survolée ou choisie ; si le joueur peut la prendre, il y voit déjà ses pions. */
    private void entourer(Graphics2D g, Route route) {
        boolean prenable = estPrenable(route);
        if (prenable) {
            Composite avant = g.getComposite();
            g.setComposite(AlphaComposite.SrcOver.derive(.5f));
            poserPions(g, route, etat.moi(), 1);
            g.setComposite(avant);
        }
        Shape contour = repere(depart(route), arrivee(route)).createTransformedShape(Dessins.arrondi(
                RETRAIT - 9, cotes.get(route.getIdRoute()) * ECART - 23, depart(route).distance(arrivee(route)) - 2 * RETRAIT + 18, 46, 23));
        cercler(g, contour, prenable ? Theme.couleur(etat.moi()) : Theme.ENCRE);
    }

    private static void cercler(Graphics2D g, Shape contour, Color couleur) {
        Color[] couleurs = {Color.WHITE, Theme.ENCRE, couleur};
        float[] epaisseurs = {13, 9, 6};   // le filet d'encre fait ressortir l'anneau jaune sur le blanc
        for (int i = 0; i < 3; i++) {
            g.setColor(couleurs[i]);
            g.setStroke(new BasicStroke(epaisseurs[i]));
            g.draw(contour);
        }
    }

    /** Les deux lieux, puis la couleur, la longueur et les points de la route, ou le joueur qui l'a prise. */
    private void dessinerBulle(Graphics2D g, Route route) {
        CouleurPion occupant = occupant(route);
        int cases = route.getLongueur();
        String titre = route.getDepart().getNom() + " – " + route.getArrivee().getNom();
        String detail = occupant != null ? "Prise par " + etat.joueur(occupant).pseudo()
                : Theme.nom(route.getCouleur()) + ", " + Theme.compter(cases, "case") + ", " + Theme.compter(route.points(), "point");
        Font gras = Theme.GRAS.deriveFont(15f), texte = Theme.TEXTE.deriveFont(14f);
        double dessin = occupant != null ? 40 : cases * 16 - 4;
        double l = 28 + Math.max(Dessins.largeur(g, titre, gras), dessin + 9 + Dessins.largeur(g, detail, texte)), h = 58;

        // La pointe touche l'anneau au milieu de la voie. La bulle est au-dessus, ou au-dessous si elle y sortirait du plateau ou cacherait la voie.
        AffineTransform versFenetre = versFenetre();
        Rectangle2D bords = versFenetre.createTransformedShape(new Rectangle2D.Double(0, 0, fond.getWidth(), fond.getHeight())).getBounds2D();
        Shape voie = versFenetre.createTransformedShape(zones.get(route));
        Rectangle2D cadre = voie.getBounds2D();
        Point2D a = depart(route), b = arrivee(route);
        double loin = 30 * versFenetre.getScaleX() / a.distance(b) * (a.getX() > b.getX() ? -1 : 1);
        double dx = loin * (b.getY() - a.getY()), dy = loin * (a.getX() - b.getX());   // perpendiculaire à la voie, vers le haut
        double debord = Math.min(18, 9 * Math.abs(dy / dx) - 4);   // plus la voie est verticale, plus la bulle se décale sur le côté
        double px = 0, py = 0, x = 0, y = 0;
        for (int cote : new int[]{1, -1}) {
            px = cadre.getCenterX() + cote * dx;
            py = cadre.getCenterY() + cote * dy;
            x = cote * dx >= 0 ? px - debord : px + debord - l;
            x = Math.max(bords.getMinX() + 6, Math.min(bords.getMaxX() - 6 - l, x));
            y = cote > 0 ? py - 9 - h : py + 9;
            if (y > bords.getMinY() + 6 && y + h < bords.getMaxY() - 6 && !voie.intersects(x, y, l, h)) break;
        }

        dessinerFond(g, x, y, l, h, px, py);
        Dessins.ecrire(g, titre, x + 14, y + 24, gras, Color.WHITE);
        Dessins.ecrire(g, detail, x + 14 + dessin + 9, y + 44, texte, Color.WHITE);
        if (occupant != null) {
            Dessins.vehicule(g, new AffineTransform(.6, 0, 0, .6, x + 15, y + 32.5), 0, 0, 62, 21.5, occupant);
            return;
        }
        g.setStroke(new BasicStroke(1));
        for (int i = 0; i < cases; i++) {
            Shape dessinCase = Dessins.arrondi(x + 14 + i * 16, y + 35, 12, 8, 2.5);
            g.setColor(Theme.couleur(route.getCouleur()));
            g.fill(dessinCase);
            g.setColor(new Color(255, 255, 255, 150));   // le TER est aussi sombre que la bulle
            g.draw(dessinCase);
        }
    }

    /** Le nom d'un lieu en grand, au-dessus de lui ou, tout en haut du plateau, au-dessous. */
    private void dessinerNom(Graphics2D g, String lieu) {
        AffineTransform versFenetre = versFenetre();
        Rectangle2D bords = versFenetre.createTransformedShape(new Rectangle2D.Double(0, 0, fond.getWidth(), fond.getHeight())).getBounds2D();
        Point2D p = versFenetre.transform(parNom.get(lieu), null);
        Font police = Theme.TITRE.deriveFont(21f);
        double l = Dessins.largeur(g, lieu, police) + 32, h = 42, rayon = 34 * versFenetre.getScaleX();
        double x = Math.max(bords.getMinX() + 6, Math.min(bords.getMaxX() - 6 - l, p.getX() - l / 2));
        boolean dessous = p.getY() - rayon - 9 - h < bords.getMinY() + 6;
        double py = p.getY() + (dessous ? rayon : -rayon), y = dessous ? py + 9 : py - 9 - h;
        dessinerFond(g, x, y, l, h, p.getX(), py);
        Dessins.ecrire(g, lieu, x + 16, y + 28.5, police, Color.WHITE);
    }

    /** Une bulle sombre, dont la pointe est en (px, py). */
    private static void dessinerFond(Graphics2D g, double x, double y, double l, double h, double px, double py) {
        Path2D pointe = new Path2D.Double();
        double pied = Math.max(x + 17, Math.min(x + l - 17, px)), bord = py > y ? y + h - 1 : y + 1;
        pointe.moveTo(pied - 8, bord);
        pointe.lineTo(px, py);
        pointe.lineTo(pied + 8, bord);
        pointe.closePath();
        Area bulle = new Area(Dessins.arrondi(x, y, l, h, 9));
        bulle.add(new Area(pointe));
        g.setColor(new Color(12, 20, 30, 70));
        g.fill(AffineTransform.getTranslateInstance(0, 3).createTransformedShape(bulle));
        g.setColor(Theme.ENCRE);
        g.fill(bulle);
    }
}
