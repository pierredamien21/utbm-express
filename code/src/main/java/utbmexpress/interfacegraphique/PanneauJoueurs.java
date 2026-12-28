package utbmexpress.interfacegraphique;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import utbmexpress.modele.CouleurPion;
import utbmexpress.modele.EtatVisible;
import utbmexpress.modele.EtatVisible.JoueurVisible;

/** Les joueurs, le long d'une ligne de transport : un arrêt par joueur, dans l'ordre des tours, et un bus à l'arrêt de celui qui joue. */
class PanneauJoueurs extends PanneauDessine<JoueurVisible> {
    private static final double LIGNE = 40, PREMIER = 40, PAS = 105, TEXTES = 74, SCORES = 200;

    EtatVisible etat;
    /** Les scores tels que les jetons du plateau les montrent : quand l'un d'eux avance, le nombre affiché ici le suit. */
    private final Map<CouleurPion, Double> scores;
    /** Ce que chacun a pris à son dernier tour : entre deux de ses tours, un joueur peut ne pas avoir tout suivi. */
    final Map<CouleurPion, String> prises = new EnumMap<>(CouleurPion.class);

    PanneauJoueurs(Map<CouleurPion, Double> scores) {
        this.scores = scores;
    }

    void afficher(EtatVisible etat, DerniereAction action) {
        this.etat = etat;
        if (action != null && action.seRaconte() && !action.auteur().aQuitte()) prises.put(action.auteur().couleur(), action.resume());
        redessiner();
    }

    /** Où finit une carte prise par ce joueur : l'origine est au centre de la carte, devenue toute petite. */
    AffineTransform repereDeCarte(CouleurPion joueur) {
        AffineTransform t = AffineTransform.getTranslateInstance(LIGNE, PREMIER + etat.joueurs().indexOf(etat.joueur(joueur)) * PAS);
        t.scale(.25, .25);
        return t;
    }

    /** « 0 point », puis « 15 points » : le mot aussi suit le jeton. */
    String score(JoueurVisible joueur) {
        return Theme.compter((int) Math.round(scores.get(joueur.couleur())), "point");
    }

    private static Rectangle2D place(int i) {
        return new Rectangle2D.Double(8, PREMIER + i * PAS - 34, 204, 97);
    }

    @Override JoueurVisible sous(Point2D p) {
        for (int i = 0; etat != null && i < etat.joueurs().size(); i++)
            if (place(i).contains(p)) return etat.joueurs().get(i);
        return null;
    }

    @Override void dessiner(Graphics2D g) {
        if (etat == null) return;
        List<JoueurVisible> joueurs = etat.joueurs();
        if (survole() != null) {
            Rectangle2D place = place(joueurs.indexOf(survole()));
            g.setColor(Theme.FILET);
            g.fill(Dessins.arrondi(place.getX(), place.getY(), place.getWidth(), place.getHeight(), 14));
        }
        g.setColor(Theme.FILET);
        g.setStroke(new BasicStroke(7, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(LIGNE, PREMIER, LIGNE, PREMIER + (joueurs.size() - 1) * PAS));
        for (int i = 0; i < joueurs.size(); i++) dessiner(g, joueurs.get(i), PREMIER + i * PAS);
    }

    private void dessiner(Graphics2D g, JoueurVisible joueur, double y) {
        boolean joue = joueur.couleur() == etat.joueurCourant();
        Color texte = joueur.aQuitte() ? Theme.CLAIR_DOUX : Theme.CLAIR;
        if (joue) {
            Dessins.busDuJoueur(g, LIGNE, y, 23, joueur.couleur());
        } else {
            g.setColor(Color.WHITE);
            g.fill(Dessins.rond(LIGNE, y, 14));
            g.setColor(Theme.couleur(joueur.couleur()));
            g.fill(Dessins.rond(LIGNE, y, 11.5));
            g.setColor(Color.WHITE);
            g.fill(Dessins.rond(LIGNE, y, 5));
        }
        if (joueur.couleur() == etat.moi()) Dessins.compteur(g, LIGNE, y + 38, "vous", Color.WHITE, Theme.ENCRE);

        Font grand = Theme.TITRE.deriveFont(27f);
        String[] score = score(joueur).split(" ");
        double largeurScore = Dessins.largeur(g, score[0], grand);
        Dessins.ecrire(g, score[0], SCORES - largeurScore, y + 5, grand, texte);
        Font petit = Theme.TEXTE.deriveFont(12.5f);
        Dessins.ecrire(g, score[1], SCORES - Dessins.largeur(g, score[1], petit), y + 20.6, petit, Theme.CLAIR_DOUX);

        Font gras = Dessins.ajuster(g, joueur.pseudo(), Theme.GRAS.deriveFont(joue ? 17f : 15f), SCORES - largeurScore - 8 - TEXTES);
        Dessins.ecrire(g, joueur.pseudo(), TEXTES, y - 1, gras, texte);
        if (joueur.aQuitte()) {
            Dessins.ecrire(g, "a quitté", TEXTES, y + 20.6, petit, Theme.CLAIR_DOUX);
        } else {
            Dessins.vehicule(g, new AffineTransform(.5, 0, 0, .5, TEXTES + 2, y + 11), 0, 0, 62, 21.5, joueur.couleur());
            Dessins.ecrire(g, String.valueOf(joueur.pions()), TEXTES + 41, y + 21.2, Theme.GRAS.deriveFont(14f), texte);
            dessinerPrise(g, prises.getOrDefault(joueur.couleur(), ""), y + 39);
        }
    }

    /** Une route aux noms trop longs passe à la ligne après le tiret. */
    private static void dessinerPrise(Graphics2D g, String prise, double y) {
        Font fin = Theme.TEXTE.deriveFont(11.5f);
        String[] lignes = Dessins.largeur(g, prise, fin) <= 134 ? new String[]{prise} : prise.split("(?<= –) ");
        for (int i = 0; i < lignes.length; i++) Dessins.ecrire(g, lignes[i], TEXTES, y + 13.5 * i, fin, Theme.CLAIR_DOUX);
    }
}
