package utbmexpress.interfacegraphique;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;
import utbmexpress.interfacegraphique.Decompte.Ligne;
import utbmexpress.modele.EtatVisible.JoueurVisible;

/** Le tableau des scores : un titre de transport par joueur, du premier au dernier, avec le calcul de son total sur le talon. */
class PanneauClassement extends PanneauDessine<JoueurVisible> {
    static final double LARGEUR = 572;
    private static final double TETE = 128, RANGS = 36, TALON = 100;
    private static final double[] COLONNES = {252, 315, 378, 441};
    private static final String[][] NOMS = {{"", "Routes"}, {"Tickets", "réussis"}, {"Tickets", "manqués"}, {"Plus long", "trajet"}};

    private final Decompte decompte;
    /** Les gagnants, une fois annoncés : leurs bus viennent s'arrêter à côté du titre. */
    private List<JoueurVisible> gagnants = List.of();
    String titre, precision;
    // Pendant une étape, les nombres et les joueurs passent d'un classement au suivant.
    private List<Ligne> avant, apres;
    private double compte, montee, arrivee;
    private JoueurVisible choisi;

    PanneauClassement(Decompte decompte) {
        this.decompte = decompte;
        placer(0, 0, 0);
    }

    double hauteur() {
        return TETE + apres.size() * pas();
    }

    void annoncer(List<JoueurVisible> gagnants, String titre, String precision) {
        this.gagnants = gagnants;
        this.titre = titre;
        this.precision = precision;
        repaint();
    }

    /** Le classement pendant cette étape : compte et montee, de 0 à 1, sont l'avancement des nombres, puis des changements de place. */
    void placer(int etape, double compte, double montee) {
        avant = decompte.apres(etape);
        apres = decompte.apres(Math.min(etape + 1, decompte.etapes.size()));
        this.compte = compte;
        this.montee = montee;
        redessiner();
    }

    /** Où en sont les bus des gagnants, de leur ligne du tableau (0) jusqu'au titre (1). */
    void arriver(double avancement) {
        arrivee = Animation.part(avancement, 0, 1);
        repaint();
    }

    /** Le joueur dont l'écran montre les tickets et le réseau ; null : aucun. */
    void choisir(JoueurVisible joueur) {
        choisi = joueur;
        repaint();
    }

    /** De haut en bas, les scores que l'on lit en ce moment. */
    List<Ligne> lignes() {
        return compte < 1 ? avant : apres;
    }

    // ------------------------------------------------------------------ les places

    private double pas() {
        return Math.min(104, 460. / apres.size());
    }

    Rectangle2D place(double rang) {
        return new Rectangle2D.Double(RANGS, TETE + rang * pas(), LARGEUR - RANGS, pas() - 12);
    }

    /** On choisit un joueur une fois le décompte terminé. */
    @Override JoueurVisible sous(Point2D p) {
        if (gagnants.isEmpty()) return null;
        for (int i = 0; i < apres.size(); i++)
            if (place(i).contains(p)) return apres.get(i).joueur();
        return null;
    }

    // ------------------------------------------------------------------ dessin

    @Override void dessiner(Graphics2D g) {
        double x = gagnants.isEmpty() ? RANGS : RANGS + 70 * gagnants.size();
        Dessins.ecrire(g, titre, x, 34, Dessins.ajuster(g, titre, Theme.TITRE.deriveFont(33f), LARGEUR - x), Theme.CLAIR);
        Dessins.ecrire(g, precision, x, 60, Dessins.ajuster(g, precision, Theme.TEXTE.deriveFont(16f), LARGEUR - x), Theme.CLAIR_DOUX);

        Font petit = Theme.TEXTE.deriveFont(12.5f);
        for (int i = 0; i < COLONNES.length; i++)
            for (int j = 0; j < 2; j++) Dessins.centrer(g, NOMS[i][j], COLONNES[i], TETE - 27 + 15 * j, petit, Theme.CLAIR_DOUX);
        Dessins.centrer(g, "Total", LARGEUR - TALON / 2, TETE - 12, petit, Theme.CLAIR_DOUX);

        for (int i = 0; i < apres.size(); i++) {
            int rang = gagnants.isEmpty() ? i + 1 : decompte.rang(apres.get(i).joueur());
            if (rang > 0) Dessins.centrer(g, String.valueOf(rang), RANGS / 2 - 4, place(i).getCenterY() + 8, Theme.TITRE.deriveFont(22f), Theme.CLAIR_DOUX);
        }
        for (Ligne ligne : apres)   // le joueur choisi en dernier : il passe par-dessus les autres
            if (ligne.joueur() != choisi) dessiner(g, ligne);
        for (Ligne ligne : apres)
            if (ligne.joueur() == choisi) dessiner(g, ligne);
        for (int i = 0; i < gagnants.size(); i++)   // par-dessus les lignes : ils en partent
            Dessins.busDuJoueur(g, Animation.entre(RANGS + 35, RANGS + 29 + 70 * i, arrivee), Animation.entre(place(i).getCenterY(), 34, arrivee),
                    Animation.entre(22, 29, arrivee), gagnants.get(i).couleur());
    }

    private void dessiner(Graphics2D g, Ligne b) {
        JoueurVisible joueur = b.joueur();
        Ligne a = avant.stream().filter(ligne -> ligne.joueur() == joueur).findFirst().orElseThrow();
        Rectangle2D place = place(Animation.entre(avant.indexOf(a), apres.indexOf(b), montee));
        boolean clair = joueur == choisi;
        double y = place.getY(), h = place.getHeight(), milieu = place.getCenterY(), pli = LARGEUR - TALON;
        Area ticket = Dessins.titreDeTransport(RANGS, y, place.getWidth(), h, pli - RANGS, 7);
        if (clair) {
            g.setColor(new Color(0, 0, 0, 90));
            g.fill(ticket.createTransformedArea(AffineTransform.getTranslateInstance(0, 5)));
        }
        g.setColor(clair ? Color.WHITE : joueur == survole() ? Theme.FILET : new Color(0x2A394E));
        g.fill(ticket);
        Dessins.plier(g, pli, y + 13, y + h - 13, clair ? new Color(0xB4BEC9) : new Color(0x5E6C7B));

        Color encre = clair ? Theme.ENCRE : Theme.CLAIR, doux = clair ? Theme.ENCRE_DOUCE : Theme.CLAIR_DOUX;
        Dessins.busDuJoueur(g, RANGS + 35, milieu, 22, joueur.couleur());
        Font gras = Dessins.ajuster(g, joueur.pseudo(), Theme.GRAS.deriveFont(18f), COLONNES[0] - 34 - RANGS - 67);
        Dessins.ecrire(g, joueur.pseudo(), RANGS + 67, milieu + (joueur.aQuitte() ? -2 : 6), gras, encre);
        if (joueur.aQuitte()) Dessins.ecrire(g, "a quitté", RANGS + 67, milieu + 16, Theme.TEXTE.deriveFont(13f), doux);

        int[] debut = {a.routes(), a.reussis(), -a.manques(), a.trajet()}, fin = {b.routes(), b.reussis(), -b.manques(), b.trajet()};
        for (int i = 0; i < COLONNES.length; i++) {
            int nombre = (int) Math.round(Animation.entre(debut[i], fin[i], compte));
            boolean compte = i == 0 || !joueur.aQuitte() && !decompte.etapes.isEmpty();
            Dessins.centrer(g, !compte ? "–" : i > 0 && nombre != 0 ? signe(nombre) : String.valueOf(nombre), COLONNES[i], milieu + 6,
                    Theme.GRAS.deriveFont(17f), nombre == 0 || !compte ? doux : encre);
        }
        int total = (int) Math.round(Animation.entre(a.total(), b.total(), compte));
        Dessins.centrer(g, Theme.nombre(total), LARGEUR - TALON / 2, milieu + 11, Theme.TITRE.deriveFont(31f), encre);
    }

    private static String signe(int nombre) {
        return (nombre > 0 ? "+" : "") + Theme.nombre(nombre);
    }
}
