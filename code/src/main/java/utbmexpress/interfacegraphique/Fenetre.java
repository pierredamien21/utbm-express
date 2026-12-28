package utbmexpress.interfacegraphique;

import java.awt.Dimension;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.awt.Taskbar;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.function.Supplier;
import java.util.stream.Stream;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

/** Une fenêtre du jeu : un écran à la fois, et une question avant de se fermer quand quelque chose serait perdu. */
public class Fenetre extends JFrame {
    private Supplier<String> question;
    private Runnable fermeture;

    public Fenetre() {
        super("UTBM Express");
        setIconImages(Dessins.icones());
        setMinimumSize(new Dimension(1040, 640));
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) {
                fermer();
            }
        });
    }

    /** Voir Navigation.montrer. */
    public void montrer(JPanel ecran, Supplier<String> question, Runnable fermeture) {
        this.question = question;
        this.fermeture = fermeture;
        setContentPane(ecran);
        if (isDisplayable()) revalidate();
        else ouvrir();
        ecran.requestFocusInWindow();   // sans cela, plus rien ne recevrait les touches Entrée et Échap
    }

    private void ouvrir() {
        if (ouvertes().count() == 0) {
            pack();
            Rectangle bureau = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
            if (getWidth() >= bureau.width || getHeight() >= bureau.height) setExtendedState(MAXIMIZED_BOTH);
            setLocationRelativeTo(null);
        } else {
            setSize(getMinimumSize());   // plus petite et décalée, elle laisse voir la première
            setLocationByPlatform(true);
        }
        setVisible(true);
    }

    private static Stream<Frame> ouvertes() {
        return Stream.of(getFrames()).filter(fenetre -> fenetre instanceof Fenetre && fenetre.isDisplayable());
    }

    private void fermer() {
        if (!confirmer(question.get())) return;
        fermeture.run();
        dispose();
        if (ouvertes().count() == 0) System.exit(0);
    }

    /** Voir Navigation.signaler. Sous Windows, l'icône du jeu clignote dans la barre des tâches jusqu'à ce que le joueur revienne ; ailleurs, rien. */
    public void signaler() {
        if (isActive() || !Taskbar.isTaskbarSupported()) return;
        Taskbar barre = Taskbar.getTaskbar();
        if (barre.isSupported(Taskbar.Feature.USER_ATTENTION_WINDOW)) barre.requestWindowUserAttention(this);
    }

    /** Voir Navigation.confirmer. */
    public boolean confirmer(String question) {
        if (question == null) return true;
        JPanel texte = new JPanel(new GridLayout(0, 1, 0, 6));
        Font police = Theme.TITRE.deriveFont(19f);
        for (String ligne : question.split("\n")) {
            JLabel label = new JLabel(ligne);
            label.setFont(police);
            texte.add(label);
            police = Theme.TEXTE.deriveFont(15f);
        }
        String[] reponses = {"Fermer", "Annuler"};
        return JOptionPane.showOptionDialog(this, texte, getTitle(), JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, reponses, reponses[1]) == 0;
    }
}
