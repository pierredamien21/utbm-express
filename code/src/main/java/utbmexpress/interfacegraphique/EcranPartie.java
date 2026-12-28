package utbmexpress.interfacegraphique;

import com.formdev.flatlaf.FlatClientProperties;
import java.awt.Component;
import java.awt.Insets;
import java.awt.event.KeyEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import utbmexpress.modele.Couleur;
import utbmexpress.modele.CouleurPion;
import utbmexpress.modele.EtatVisible;
import utbmexpress.modele.EtatVisible.CarteVisible;
import utbmexpress.modele.EtatVisible.TicketVisible;
import utbmexpress.modele.Plateau;

/** L'écran de partie : le plateau au centre, les joueurs à gauche, les pioches à droite, les tickets et la main en bas. */
public class EcranPartie extends EcranPlateau {
    /** Le temps que met une carte pour aller jusqu'à la main, ou jusqu'à un autre joueur, en millisecondes. */
    private static final int DUREE_VOL = 450, DUREE_LONG_VOL = 750;

    private final PanneauJoueurs joueurs = new PanneauJoueurs(plateau.jetons);
    private final PanneauPioches pioches = new PanneauPioches();
    private final PanneauTickets tickets = new PanneauTickets(false);
    private final PanneauTickets proposes = new PanneauTickets(true);
    private final PanneauMain main = new PanneauMain();
    // L'invite, en bas à droite : ce que le joueur peut faire maintenant.
    private final JTextArea titre = Theme.texte(Theme.CLAIR);
    private final JTextArea sujet = Theme.texte(Theme.CLAIR);
    private final JTextArea detail = Theme.texte(Theme.CLAIR_DOUX);
    private final JButton valider = boutonClair();
    private final JButton annuler = new JButton();
    private final JLabel refus = new JLabel("", SwingConstants.CENTER);
    private final CarteEnVol carte = new CarteEnVol();
    /** Le mouvement d'une action, et celui de la vue, qui plonge vers la route choisie ou en revient : ils peuvent se croiser. */
    final Animation animation = new Animation(), plongee = new Animation();
    private int dureeMaximale;
    /** Le ticket dont les deux lieux restent entourés sur le plateau, null s'il n'y en a pas. */
    private TicketVisible epingle;

    public EcranPartie(Plateau plateau, Map<String, Point2D> positions, Map<Integer, Integer> cotes) {
        super(new PanneauPlateau(plateau, positions, cotes));
        annuler.putClientProperty(FlatClientProperties.STYLE, "foreground: #AAB7C7; toolbar.hoverBackground: #33435A; toolbar.pressedBackground: #4C5A69; focusWidth: 0; arc: 16");
        annuler.putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_BORDERLESS);
        annuler.setMargin(new Insets(0, 4, 0, 4));
        annuler.setMultiClickThreshhold(500);
        for (JButton bouton : List.of(valider, annuler)) bouton.setFocusable(false);   // le dernier bouton cliqué garderait la touche Entrée pour lui
        refus.putClientProperty(FlatClientProperties.STYLE, "background: #B3261E; foreground: #FFFFFF; arc: 18");
        refus.setOpaque(false);
        // Le premier ajouté est dessiné par-dessus les suivants.
        for (Component c : List.of(carte, refus, proposes, main, tickets, joueurs, pioches, titre, sujet, detail, valider, annuler, this.plateau)) add(c);
        carte.setVisible(false);
        tickets.quandChoisi(ticket -> epingler(ticket.equals(epingle) ? null : ticket));
        for (PanneauTickets panneau : List.of(tickets, proposes)) panneau.quandSurvole(ticket -> montrerUnTicket());
        joueurs.quandSurvole(joueur -> this.plateau.eclairer(joueur == null ? null : joueur.couleur()));
        registerKeyboardAction(e -> valider.doClick(), KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), WHEN_IN_FOCUSED_WINDOW);
        registerKeyboardAction(e -> annuler.doClick(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), WHEN_IN_FOCUSED_WINDOW);
    }

    // ------------------------------------------------------------------ ce que le contrôleur utilise

    public void ecouter(EcouteurEcran ecouteur) {
        plateau.quandChoisi(ecouteur::routeChoisie);
        plateau.quandRenonce(ecouteur::annulationDemandee);
        pioches.quandChoisi(element -> {
            switch (element) {
                case PanneauPioches.PIOCHE -> ecouteur.carteCacheeChoisie();
                case PanneauPioches.TICKETS -> ecouteur.ticketsDemandes();
                default -> ecouteur.carteVisibleChoisie(element);
            }
        });
        main.quandChoisi(pile -> ecouteur.pileChoisie(pile.couleur()));
        proposes.quandChoisi(ecouteur::ticketChoisi);
        valider.addActionListener(e -> ecouteur.validationDemandee());
        annuler.addActionListener(e -> ecouteur.annulationDemandee());
    }

    /** Un mouvement ne dure jamais plus que ce temps, en millisecondes ; 0 : l'écran montre tout de suite le résultat. */
    void limiterLesMouvements(int millisecondes) {
        dureeMaximale = millisecondes;
    }

    /**
     * Le nouvel état, et le mouvement qui y mène : la carte prise glisse jusqu'à la main, où elle ressort, ou jusqu'au joueur qui l'a prise ;
     * les pions d'une route arrivent un par un, de près si c'est la sienne.
     *
     * @param recues les cartes que le joueur de ce poste vient de recevoir
     * @param action ce qui vient de se passer, null si rien n'a changé
     */
    void afficher(EtatVisible etat, List<CarteVisible> recues, DerniereAction action) {
        double approche = plateau.approche();
        animation.finir();   // le joueur n'attend pas la fin d'un mouvement pour faire le geste suivant
        plateau.approcher(approche);   // mais la vue ne saute pas : elle continue de là où elle en est
        int origine = !recues.isEmpty() ? pioches.placeDe(recues.get(0)) : action == null ? -1 : action.place();
        Couleur couleur = !recues.isEmpty() ? recues.get(0).couleur() : origine < 0 || origine == PanneauPioches.PIOCHE ? null : pioches.couleur(origine);
        plateau.afficher(etat);
        approcher(plateau.priseDePres() ? 1 : 0);
        joueurs.afficher(etat, action);
        pioches.afficher(etat);
        tickets.afficher(etat.tickets());
        proposes.afficher(etat.ticketsProposes());
        proposes.setVisible(!etat.ticketsProposes().isEmpty());
        main.afficher(etat, recues);
        epingler(epingle == null ? null : etat.tickets().stream().filter(ticket -> ticket.idCarte() == epingle.idCarte()).findFirst().orElse(null));

        if (!recues.isEmpty()) {
            main.attendre(true);
            voler(couleur, origine, false, versLaFenetre(main, main.repereDeCarte(couleur)), DUREE_VOL);
        } else if (origine >= 0) {
            voler(couleur, origine, origine == PanneauPioches.PIOCHE, versLaFenetre(joueurs, joueurs.repereDeCarte(action.auteur().couleur())), DUREE_LONG_VOL);
        } else if (plateau.nouvelleRoute() != null) {
            animation.jouer(Math.min(dureeMaximale, plateau.dureePrise()), avancement -> {
                plateau.poser(avancement);
                joueurs.repaint();
            }, () -> {
                if (plateau.priseDePres()) approcher(0);   // la route d'un autre ne fait pas bouger la vue
            });
        }
    }

    /** Le plateau, pour l'écran du classement : plus rien n'y bouge. */
    PanneauPlateau cederLePlateau() {
        animation.finir();
        plongee.finir();
        return plateau;
    }

    /** Fait glisser la vue de là où elle est jusqu'à tout le plateau, 0, ou jusqu'à la route choisie, 1. */
    private void approcher(double arrivee) {
        double depart = plateau.approche();   // à lire d'abord : jouer() termine le mouvement en cours
        plongee.jouer(Math.min(dureeMaximale, (int) (PanneauPlateau.DUREE_PLONGEE * Math.abs(arrivee - depart))),
                avancement -> plateau.approcher(Animation.entre(depart, arrivee, avancement)), () -> { });
    }

    /** La carte prise à cet endroit des pioches glisse jusqu'à cette arrivée. */
    private void voler(Couleur couleur, int origine, boolean secrete, AffineTransform arrivee, int duree) {
        AffineTransform place = AffineTransform.getTranslateInstance(PanneauPioches.place(origine).getCenterX(), PanneauPioches.place(origine).getCenterY());
        carte.partir(couleur, origine == PanneauPioches.PIOCHE, secrete, versLaFenetre(pioches, place), arrivee);
        carte.setVisible(true);
        animation.jouer(Math.min(dureeMaximale, duree), carte::avancer, () -> {
            carte.setVisible(false);
            main.attendre(false);
        });
    }

    /** Le repère d'un élément de ce panneau, vu de la fenêtre. */
    private static AffineTransform versLaFenetre(PanneauDessine<?> panneau, AffineTransform repere) {
        AffineTransform t = AffineTransform.getTranslateInstance(panneau.getX(), panneau.getY());
        t.concatenate(panneau.versFenetre());
        t.concatenate(repere);
        return t;
    }

    /** Un clic sur un ticket l'épingle : ses deux lieux restent entourés quand la souris s'en va. */
    private void epingler(TicketVisible ticket) {
        epingle = ticket;
        tickets.cocher(ticket == null ? List.of() : List.of(ticket.idCarte()));
        montrerUnTicket();
    }

    /** Entoure les deux lieux du ticket sous la souris ou, à défaut, du ticket épinglé. */
    private void montrerUnTicket() {
        TicketVisible survole = tickets.survole() != null ? tickets.survole() : proposes.survole();
        plateau.montrer(survole != null ? survole : epingle);
    }

    /** À la place de la main : à qui est le tour. */
    public void annoncer(CouleurPion joueur, String annonce, String precision) {
        main.annoncer(joueur, annonce, precision);
    }

    /** La route que le joueur est en train de payer, qu'il voit alors de près, et les cartes qu'il y met ; null quand il y renonce. */
    void payer(Paiement paiement) {
        plateau.choisir(paiement == null ? null : paiement.getRoute());
        approcher(paiement == null ? 0 : 1);
        main.payer(paiement);
    }

    /** Les identifiants des tickets proposés que le joueur garde. */
    public void cocher(Collection<Integer> idTickets) {
        proposes.cocher(idTickets);
    }

    /** Ce que le joueur peut faire maintenant : un texte vide ne prend pas de place, un bouton sans texte disparaît, et le dernier refus s'efface. */
    public void inviter(String titre, String sujet, String detail, String validation, String annulation) {
        this.titre.setText(souder(titre));
        this.sujet.setText(souder(sujet));
        this.detail.setText(souder(detail));
        valider.setText(validation);
        valider.setVisible(!validation.isEmpty());
        annuler.setText(annulation);
        annuler.setVisible(!annulation.isEmpty());
        afficherRefus("");
    }

    /** Une ligne de l'invite ne commence jamais par un tiret, un deux-points ou un point d'interrogation : l'espace qui le précède devient insécable. */
    private static String souder(String texte) {
        return texte.replaceAll(" (?=[–:?])", "\u00A0");
    }

    /** La raison d'un refus, en rouge au bas du plateau ; vide pour l'effacer. */
    public void afficherRefus(String raison) {
        refus.setText(raison);
        refus.setVisible(!raison.isEmpty());
        doLayout();
        repaint();
    }

    // ------------------------------------------------------------------ mise en page

    /**
     * Le plateau touche les colonnes ou la main : dans une fenêtre plus large ou plus haute, l'espace libre
     * se partage entre les bords, les colonnes, le plateau et la main.
     */
    private void placer(Component c, double x, double y, double l, double h) {
        placer(c, x, y, l, h, x < 216 ? .25 : x < 1070 ? .5 : .75, y < 560 ? 1 / 3. : 2 / 3.);
    }

    @Override public void doLayout() {
        double m = PanneauPioches.MARGE, e = echelle();
        if (e <= 0) return;
        placer(plateau, 216, 12, 848, 565.5);
        placer(joueurs, 0, 12, 216, 565);
        placer(pioches, 1080 - m, 12 - m, 184 + 2 * m, 481 + 2 * m);
        placer(tickets, 16 - PanneauTickets.MARGE, 591 - PanneauTickets.MARGE, 316, 137);
        placer(proposes, 856, 36, 180, 308);
        placer(main, 330, 560, PanneauMain.LARGEUR, PanneauMain.HAUTEUR);

        double bas = valider.isVisible() ? 650 : annuler.isVisible() ? 687 : 716, taille = e;
        while (ecrireLInvite(taille) > bas && taille > .6 * e) taille -= .05 * e;
        valider.setFont(Theme.GRAS.deriveFont((float) (14 * e)));
        annuler.setFont(Theme.GRAS.deriveFont((float) (12.5 * e)));
        placer(valider, 1080, 652, 184, 34);
        placer(annuler, 1080, 688, 184, 24);

        refus.setFont(Theme.GRAS.deriveFont((float) (14.5 * e)));
        double l = refus.getPreferredSize().width / e + 36;
        placer(refus, 640 - l / 2, 541, l, 31);
    }

    /** Place les textes de l'invite l'un sous l'autre et rend le bas du dernier : des noms longs peuvent demander une taille plus petite. */
    private double ecrireLInvite(double taille) {
        double e = echelle(), y = 570;
        titre.setFont(Theme.TITRE.deriveFont((float) (17 * taille)));
        sujet.setFont(Theme.GRAS.deriveFont((float) (13 * taille)));
        detail.setFont(Theme.TEXTE.deriveFont((float) (12.5 * taille)));
        for (JTextArea texte : List.of(titre, sujet, detail)) {
            texte.setSize((int) Math.round(184 * e), Short.MAX_VALUE);   // la hauteur d'un texte dépend de sa largeur
            double h = texte.getText().isEmpty() ? 0 : texte.getPreferredSize().height / e;
            placer(texte, 1080, y, 184, h);
            y += h;
        }
        return y;
    }
}
