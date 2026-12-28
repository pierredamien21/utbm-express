package utbmexpress.interfacegraphique;

import com.formdev.flatlaf.FlatClientProperties;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.event.ActionListener;
import java.awt.font.TextAttribute;
import java.awt.geom.Line2D;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import utbmexpress.modele.CouleurPion;
import utbmexpress.modele.EtatVisible;
import utbmexpress.modele.EtatVisible.JoueurVisible;

/** La salle d'attente : son numéro, et une ligne de transport dont chaque arrêt est la place d'un joueur. */
public class EcranAttente extends EcranBillet {
    private final JLabel numero = new JLabel(), adresse = new JLabel();
    private final JPanel ligneAdresse = etiqueter("Adresse de l'hôte", adresse);
    private final JPanel places = new JPanel(new GridLayout(0, 1));
    private final JTextArea suite = Theme.texte(Theme.ENCRE_DOUCE);
    private final JButton autreFenetre = new JButton("Ouvrir une autre fenêtre du jeu");
    private final JButton nePlusJouer = lien("Héberger sans jouer");
    private final JButton quitter = lien("");

    public EcranAttente() {
        numero.setFont(Theme.TITRE.deriveFont(Map.of(TextAttribute.SIZE, 64f, TextAttribute.TRACKING, .06)));
        numero.setBorder(BorderFactory.createEmptyBorder(-10, -3, -10, 0));   // la police réserve de la place pour des accents
        adresse.setFont(Theme.TITRE.deriveFont(20f));
        JPanel identite = new JPanel(new BorderLayout());
        identite.add(etiqueter("Numéro de salle", numero));
        identite.add(ligneAdresse, BorderLayout.LINE_END);

        autreFenetre.setFont(Theme.GRAS.deriveFont(15f));
        autreFenetre.putClientProperty(FlatClientProperties.STYLE, "background: #FFFFFF; foreground: #1D2732; hoverBackground: #EDF1F5; pressedBackground: #DDE4EC;"
                + "borderColor: #7F8D9D; margin: 10,14,10,14; focusWidth: 0; innerFocusWidth: 2");
        JPanel liens = new JPanel(new BorderLayout());
        liens.add(quitter, BorderLayout.LINE_START);
        liens.add(nePlusJouer, BorderLayout.LINE_END);

        ligne(talon, identite, 20, 0);
        ligne(talon, places, 12, 0);
        ligne(talon, suite, 10, 0);
        ligne(talon, Box.createGlue(), 0, 1);
        ligne(talon, autreFenetre, 8, 0);
        ligne(talon, liens, 4, 0);
        ligne(talon, Box.createVerticalStrut(12), 0, 0);
    }

    private static JButton lien(String texte) {
        JButton lien = new JButton(texte);
        lien.setFont(Theme.GRAS.deriveFont(14f));
        lien.putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_BORDERLESS);
        lien.putClientProperty(FlatClientProperties.STYLE, "foreground: #4C5A69; toolbar.hoverBackground: #EDF1F5; toolbar.pressedBackground: #DDE4EC; margin: 6,8,6,8; focusWidth: 0; innerFocusWidth: 2");
        return lien;
    }

    // ------------------------------------------------------------------ ce que le contrôleur utilise

    public void quandOuvrirAutreFenetre(ActionListener ecouteur) {
        autreFenetre.addActionListener(ecouteur);
    }

    public void quandNePlusJouer(ActionListener ecouteur) {
        nePlusJouer.addActionListener(ecouteur);
    }

    public void quandQuitter(ActionListener ecouteur) {
        quitter.addActionListener(ecouteur);
    }

    /** @param adresse celle de l'hôte, que lui seul peut donner aux autres ; null sur le poste d'un joueur */
    public void afficher(EtatVisible etat, String adresse) {
        boolean hote = adresse != null;
        numero.setText(etat.numeroSalle());
        this.adresse.setText(adresse);
        ligneAdresse.setVisible(hote);
        suite.setText((hote ? "Donnez ce numéro aux autres joueurs. " : "") + "La partie se lance dès que la salle est complète.");
        nePlusJouer.setVisible(hote && etat.moi() != null);
        quitter.setText(hote ? "Fermer la salle" : "Quitter la salle");

        places.removeAll();
        List<JoueurVisible> joueurs = etat.joueurs();
        for (int i = 0; i < etat.nbJoueurs(); i++) places.add(place(i < joueurs.size() ? joueurs.get(i) : null, etat.moi(), i, etat.nbJoueurs()));
        revalidate();
        repaint();
    }

    private static JLabel place(JoueurVisible joueur, CouleurPion moi, int rang, int nbPlaces) {
        JLabel place = new JLabel();
        place.putClientProperty("html.disable", true);   // un pseudo reçu du réseau reste un simple texte
        place.setText(joueur == null ? "Place libre" : joueur.pseudo() + (joueur.couleur() == moi ? " (vous)" : ""));
        place.setIcon(new Arret(joueur == null ? null : joueur.couleur(), rang == 0, rang == nbPlaces - 1));
        place.setIconTextGap(12);
        place.setFont(joueur == null ? Theme.TEXTE.deriveFont(15.5f) : Theme.GRAS.deriveFont(16.5f));
        place.setForeground(joueur == null ? Theme.ENCRE_DOUCE : Theme.ENCRE);
        return place;
    }

    /** L'arrêt d'une place : le bus du joueur arrivé, ou un rond vide. */
    private record Arret(CouleurPion joueur, boolean premier, boolean dernier) implements Icon {
        private static final int TAILLE = 33;
        private static final Color TRAIT = new Color(0x97A3AF);

        @Override public void paintIcon(Component c, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            Dessins.lisser(g);
            double milieu = TAILLE / 2.;
            g.translate(x + milieu, y + milieu);
            g.setColor(TRAIT);
            g.setStroke(new BasicStroke(4, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
            g.draw(new Line2D.Double(0, premier ? 0 : -milieu, 0, dernier ? 0 : milieu));
            if (joueur != null) {
                Dessins.busDuJoueur(g, 0, 0, 12.5, joueur);
            } else {
                g.setColor(Color.WHITE);
                g.fill(Dessins.rond(0, 0, 8));
                g.setColor(TRAIT);
                g.setStroke(new BasicStroke(3));
                g.draw(Dessins.rond(0, 0, 8));
            }
            g.dispose();
        }

        @Override public int getIconWidth() {
            return TAILLE;
        }

        @Override public int getIconHeight() {
            return TAILLE;
        }
    }
}
