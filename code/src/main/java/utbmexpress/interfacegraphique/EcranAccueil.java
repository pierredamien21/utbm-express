package utbmexpress.interfacegraphique;

import com.formdev.flatlaf.FlatClientProperties;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.event.ActionListener;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import javax.swing.Box;
import javax.swing.ButtonGroup;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import utbmexpress.modele.CouleurPion;
import utbmexpress.modele.Partie;

/** Le premier écran : créer une partie, sur un ou plusieurs ordinateurs, ou rejoindre celle d'un autre poste. */
public class EcranAccueil extends EcranBillet {
    /** Au-delà, le pseudo deviendrait trop petit à côté du score. */
    private static final int LONGUEUR_PSEUDO = 14;

    private final JTabbedPane onglets = new JTabbedPane();

    private final ButtonGroup postes = new ButtonGroup(), nombres = new ButtonGroup();
    private final JToggleButton unParJoueur = choix("Un ordinateur par joueur", postes);
    private final JToggleButton unSeul = choix("Un seul ordinateur", postes);
    private final JCheckBox joueAussi = new JCheckBox("Je joue aussi", true);
    /** Un champ par joueur, dans l'ordre des tours ; seuls ceux qu'il faut remplir sont dans le panneau. */
    private final List<JTextField> pseudos = IntStream.range(0, Partie.JOUEURS_MAX).mapToObj(this::champDuJoueur).toList();
    private final JPanel inscription = new JPanel();
    private final JButton creer = principal(new JButton());

    private final JTextField numeroSalle = new JTextField();
    private final JTextField adresse = new JTextField();
    private final JPanel ligneAdresse = etiqueter("Adresse de l'hôte", adresse);
    private final JTextField pseudoJoueur = champ();
    private final JButton rejoindre = principal(new JButton("Rejoindre la salle"));

    private final JTextArea reponse = Theme.texte(Theme.ENCRE_DOUCE);

    public EcranAccueil() {
        onglets.setTabLayoutPolicy(JTabbedPane.SCROLL_TAB_LAYOUT);   // une seule rangée, donc une hauteur juste
        onglets.addTab("Créer une partie", creation());
        onglets.addTab("Rejoindre une partie", arrivee());
        onglets.addChangeListener(e -> changerDeFormulaire());
        ligne(talon, onglets, 16, 0);
        ligne(talon, reponse, 10, 0);
        ligne(talon, Box.createGlue(), 0, 1);
        unParJoueur.setSelected(true);
        inscrire();
    }

    private JPanel creation() {
        JPanel mode = new JPanel(new BorderLayout(6, 0));
        mode.add(unParJoueur);
        mode.add(unSeul, BorderLayout.LINE_END);

        JPanel choixDuNombre = new JPanel(new GridLayout(1, 0, 6, 0));
        for (int n = Partie.JOUEURS_MIN; n <= Partie.JOUEURS_MAX; n++) choixDuNombre.add(choix(String.valueOf(n), nombres));
        JPanel nombre = new JPanel(new BorderLayout());
        nombre.add(etiquette("Nombre de joueurs"));
        nombre.add(choixDuNombre, BorderLayout.LINE_END);

        joueAussi.addActionListener(e -> inscrire());
        JPanel creation = new JPanel(new GridBagLayout());
        ligne(creation, mode, 16, 0);
        ligne(creation, nombre, 12, 0);
        ligne(creation, joueAussi, 12, 0);
        ligne(creation, inscription, 12, 0);
        ligne(creation, Box.createGlue(), 0, 1);
        ligne(creation, creer, 14, 0);
        creation.setPreferredSize(new Dimension(10, 306));   // ne change pas de hauteur avec le nombre de champs
        return creation;
    }

    private JPanel arrivee() {
        JPanel numeroEtAdresse = new JPanel(new BorderLayout(12, 0));
        numeroEtAdresse.add(etiqueter("Numéro de salle", numeroSalle));
        numeroEtAdresse.add(ligneAdresse, BorderLayout.LINE_END);
        ligneAdresse.setPreferredSize(new Dimension(230, ligneAdresse.getPreferredSize().height));
        ligneAdresse.setVisible(false);
        for (JTextField champ : List.of(numeroSalle, adresse, pseudoJoueur)) champ.addActionListener(e -> rejoindre.doClick());

        JPanel arrivee = new JPanel(new GridBagLayout());
        ligne(arrivee, numeroEtAdresse, 20, 0);
        ligne(arrivee, etiqueter("Votre pseudo", pseudoJoueur), 16, 0);
        ligne(arrivee, Box.createGlue(), 0, 1);
        ligne(arrivee, rejoindre, 14, 0);
        return arrivee;
    }

    /** Montre les champs à remplir : un par joueur s'ils partagent cet ordinateur, sinon celui de l'hôte s'il joue. */
    private void inscrire() {
        boolean ensemble = estSurUnSeulPoste();
        int champs = ensemble ? getNbJoueurs() : joueAussi.isSelected() ? 1 : 0;
        joueAussi.setVisible(!ensemble);
        creer.setText(ensemble ? "Lancer la partie" : "Créer la salle");
        inscription.removeAll();
        inscription.setLayout(new GridLayout(0, ensemble ? 2 : 1, 10, 8));
        for (JTextField champ : pseudos.subList(0, champs)) {
            String nom = ensemble ? "Joueur " + (pseudos.indexOf(champ) + 1) : "Votre pseudo";
            champ.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, nom);
            champ.getAccessibleContext().setAccessibleName(nom);
            inscription.add(champ);
        }
        revalidate();
        repaint();
        changerDeFormulaire();
    }

    /** L'erreur d'avant ne concerne plus ce que le joueur a sous les yeux. Une recherche en cours, elle, continue. */
    private void changerDeFormulaire() {
        if (creer.isEnabled()) reponse.setText("");
        placerLeCurseur();
    }

    // ------------------------------------------------------------------ ce que le contrôleur utilise

    public void quandCreer(ActionListener ecouteur) {
        creer.addActionListener(ecouteur);
    }

    public void quandRejoindre(ActionListener ecouteur) {
        rejoindre.addActionListener(ecouteur);
    }

    /** Le joueur peut écrire tout de suite : dans le premier champ encore vide. */
    public void placerLeCurseur() {
        List<JTextField> champs = onglets.getSelectedIndex() == 1 ? List.of(numeroSalle, pseudoJoueur) : champsDeCreation();
        champs.stream().filter(champ -> champ.getText().isBlank()).findFirst().ifPresent(JTextField::requestFocusInWindow);
    }

    /** Vrai si tous les joueurs partagent cet ordinateur. */
    public boolean estSurUnSeulPoste() {
        return unSeul.isSelected();
    }

    /** 0 tant que rien n'est choisi. */
    public int getNbJoueurs() {
        return nombres.getSelection() == null ? 0 : Integer.parseInt(nombres.getSelection().getActionCommand());
    }

    /** Les joueurs à inscrire sur ce poste, dans l'ordre des tours ; aucun quand l'hôte ne joue pas. */
    public List<String> getPseudos() {
        return champsDeCreation().stream().map(JTextField::getText).toList();
    }

    private List<JTextField> champsDeCreation() {
        return Stream.of(inscription.getComponents()).map(JTextField.class::cast).toList();
    }

    /** Le pseudo de celui qui rejoint une salle. */
    public String getPseudo() {
        return pseudoJoueur.getText().strip();
    }

    public String getNumeroSalle() {
        return numeroSalle.getText().strip();
    }

    /** L'adresse de l'hôte, vide tant que la recherche automatique suffit. */
    public String getAdresse() {
        return adresse.getText().strip();
    }

    /** Il ne reste que le pseudo à saisir pour entrer dans cette salle. */
    public void preparerArrivee(String numero) {
        numeroSalle.setText(numero);
        onglets.setSelectedIndex(1);
    }

    /** Sous les champs : une nouvelle, ou rien. Pendant une attente, les boutons sont grisés. */
    public void informer(String texte, boolean attente) {
        repondre(texte, Theme.ENCRE_DOUCE, attente);
    }

    public void afficherErreur(String raison) {
        repondre(raison, Theme.ERREUR, false);
        placerLeCurseur();
    }

    private void repondre(String texte, Color couleur, boolean attente) {
        creer.setEnabled(!attente);
        rejoindre.setEnabled(!attente);
        reponse.setForeground(couleur);
        reponse.setText(texte);
    }

    /** La recherche n'a rien donné : le joueur peut indiquer lui-même le poste de l'hôte. */
    public void demanderAdresse() {
        ligneAdresse.setVisible(true);
        revalidate();
    }

    // ------------------------------------------------------------------ champs et boutons

    /** Un champ pour un pseudo : ce qui dépasse la longueur permise n'est pas écrit. */
    private static JTextField champ() {
        JTextField champ = new JTextField();
        ((AbstractDocument) champ.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override public void replace(FilterBypass saisie, int debut, int longueur, String texte, AttributeSet style) throws BadLocationException {
                int place = LONGUEUR_PSEUDO - saisie.getDocument().getLength() + longueur;
                super.replace(saisie, debut, longueur, texte.substring(0, Math.min(place, texte.length())), style);
            }
        });
        return champ;
    }

    /** Le champ d'un joueur, avec le bus à sa couleur ; Entrée passe au suivant, puis valide après le dernier. */
    private JTextField champDuJoueur(int rang) {
        JTextField champ = champ();
        champ.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, new BusDuJoueur(CouleurPion.values()[rang]));
        champ.addActionListener(e -> {
            if (rang + 1 < inscription.getComponentCount()) pseudos.get(rang + 1).requestFocusInWindow();
            else creer.doClick();
        });
        return champ;
    }

    /** L'un des boutons d'un groupe : un seul reste enfoncé. */
    private JToggleButton choix(String texte, ButtonGroup groupe) {
        JToggleButton bouton = new JToggleButton(texte);
        bouton.setActionCommand(texte);
        bouton.setFont(Theme.GRAS.deriveFont(14f));
        bouton.putClientProperty(FlatClientProperties.STYLE, "background: #FFFFFF; foreground: #1D2732; hoverBackground: #EDF1F5; pressedBackground: #DDE4EC;"
                + "selectedBackground: #1D2732; selectedForeground: #FFFFFF; borderColor: #7F8D9D; margin: 7,14,7,14; focusWidth: 0; innerFocusWidth: 2; arc: 16");
        bouton.addActionListener(e -> inscrire());
        groupe.add(bouton);
        return bouton;
    }

    private record BusDuJoueur(CouleurPion couleur) implements Icon {
        @Override public void paintIcon(Component c, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            Dessins.lisser(g);
            Dessins.busDuJoueur(g, x + 14, y + 10, 10, couleur);
            g.dispose();
        }

        @Override public int getIconWidth() {
            return 24;
        }

        @Override public int getIconHeight() {
            return 20;
        }
    }
}
