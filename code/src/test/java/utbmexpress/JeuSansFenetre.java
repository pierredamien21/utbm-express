package utbmexpress;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Stream;
import javax.swing.AbstractButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

/** Le jeu tel qu'on le lance, mais sans fenêtre : un test y voit l'écran affiché, y clique et y écrit comme un joueur. */
public class JeuSansFenetre extends Lanceur {
    public JPanel ecran;
    /** Ce qui serait demandé avant de fermer la fenêtre, et ce qui se fermerait avec elle. */
    public Supplier<String> question;
    public Runnable fermeture;
    /** La dernière question posée au joueur, et sa réponse. */
    public String questionPosee;
    public boolean accepte = true;
    /** Combien de fois la fenêtre a appelé le joueur. */
    public int signaux;
    /** La deuxième fenêtre, une fois que le joueur l'a ouverte. */
    public JeuSansFenetre autre;

    public JeuSansFenetre() {
        this(0);
    }

    JeuSansFenetre(int pause) {
        super(pause);
        accueillir();
    }

    @Override public void montrer(JPanel ecran, Supplier<String> question, Runnable fermeture) {
        this.ecran = ecran;
        this.question = question;
        this.fermeture = fermeture;
        ecran.setSize(1280, 720);
    }

    @Override public boolean confirmer(String question) {
        questionPosee = question;
        return question == null || accepte;
    }

    @Override public void signaler() {
        signaux++;
    }

    @Override protected Lanceur nouvelleFenetre() {
        autre = new JeuSansFenetre();
        return autre;
    }

    // ------------------------------------------------------------------ la souris, le clavier et les yeux du joueur

    public void cliquer(String bouton) {
        AbstractButton trouve = visibles(AbstractButton.class).filter(b -> bouton.equals(b.getText())).findFirst()
                .orElseThrow(() -> new AssertionError("pas de bouton « " + bouton + " » : " + boutons()));
        assertTrue(trouve.isEnabled(), bouton);
        trouve.doClick(0);
    }

    public void ouvrirOnglet(String titre) {
        JTabbedPane onglets = visibles(JTabbedPane.class).findFirst().orElseThrow();
        onglets.setSelectedIndex(onglets.indexOfTab(titre));
    }

    public List<String> boutons() {
        return visibles(AbstractButton.class).map(AbstractButton::getText).toList();
    }

    public List<JTextField> champs() {
        return visibles(JTextField.class).toList();
    }

    /** Remplit les champs affichés, dans l'ordre. */
    public void ecrire(String... textes) {
        for (int i = 0; i < textes.length; i++) champs().get(i).setText(textes[i]);
    }

    public List<String> etiquettes() {
        return visibles(JLabel.class).map(JLabel::getText).toList();
    }

    /** La nouvelle ou l'erreur affichée sous les champs. */
    public String message() {
        return visibles(JTextArea.class).map(JTextArea::getText).findFirst().orElseThrow();
    }

    public <T> Stream<T> visibles(Class<T> type) {
        return visibles(ecran).filter(type::isInstance).map(type::cast);
    }

    private static Stream<Component> visibles(Container parent) {
        return Arrays.stream(parent.getComponents()).filter(Component::isVisible)
                .flatMap(c -> Stream.concat(Stream.of(c), c instanceof Container enfant ? visibles(enfant) : Stream.empty()));
    }
}
