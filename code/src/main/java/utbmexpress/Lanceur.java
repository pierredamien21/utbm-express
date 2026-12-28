package utbmexpress;

import java.util.function.Supplier;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import utbmexpress.donnees.ChargeurDonnees;
import utbmexpress.interfacegraphique.ControleurAccueil;
import utbmexpress.interfacegraphique.ControleurPartie;
import utbmexpress.interfacegraphique.EcranAccueil;
import utbmexpress.interfacegraphique.EcranPartie;
import utbmexpress.interfacegraphique.Fenetre;
import utbmexpress.interfacegraphique.Navigation;
import utbmexpress.interfacegraphique.Theme;
import utbmexpress.modele.ActionsJoueur;
import utbmexpress.modele.EcouteurPartie;
import utbmexpress.modele.Partie;

/** Le point d'entrée du jeu : il crée les parties, les écrans et leurs contrôleurs, et les relie. Chaque fenêtre du jeu a le sien. */
public class Lanceur implements Navigation {
    /** Entre deux joueurs d'un même poste, le temps de voir la carte que l'on vient de prendre, en millisecondes. */
    private static final int PAUSE = 2000;

    private final int pause;
    /** Le plateau que montrent les écrans ; chaque partie a le sien, où les routes ont un propriétaire. */
    private final ChargeurDonnees donnees = new ChargeurDonnees();
    private Fenetre fenetre;
    /** Gardé d'une partie à l'autre : les mêmes joueurs recommencent sans rien réécrire. */
    private ControleurAccueil accueil;

    /** Les tests jouent sans pause. */
    protected Lanceur(int pause) {
        this.pause = pause;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Theme.installer();
            new Lanceur(PAUSE).accueillir();
        });
    }

    @Override public void montrer(JPanel ecran, Supplier<String> question, Runnable fermeture) {
        if (fenetre == null) fenetre = new Fenetre();
        fenetre.montrer(ecran, question, fermeture);
    }

    @Override public boolean confirmer(String question) {
        return fenetre.confirmer(question);
    }

    @Override public void signaler() {
        fenetre.signaler();
    }

    @Override public void accueillir() {
        if (accueil == null) accueil = new ControleurAccueil(new EcranAccueil(), this);
        accueil.commencer();
    }

    @Override public void ouvrirAutreFenetre(String numeroSalle) {
        EcranAccueil ecran = new EcranAccueil();
        ecran.preparerArrivee(numeroSalle);
        Lanceur autre = nouvelleFenetre();
        autre.accueil = new ControleurAccueil(ecran, autre);
        autre.accueillir();
    }

    protected Lanceur nouvelleFenetre() {
        return new Lanceur(pause);
    }

    @Override public Partie nouvellePartie() {
        ChargeurDonnees neuves = new ChargeurDonnees();
        return new Partie(neuves.getPlateau(), neuves.getCartesLigne(), neuves.getTickets(), System.nanoTime());
    }

    @Override public EcouteurPartie jouer(ActionsJoueur actions, Supplier<String> question, Runnable fermeture) {
        EcranPartie ecran = new EcranPartie(donnees.getPlateau(), donnees.getPositions(), donnees.getCotes());
        ControleurPartie controleur = new ControleurPartie(ecran, donnees.getPlateau(), pause, this);
        controleur.agirPar(actions);
        montrer(ecran, question, () -> {
            controleur.arreter();
            fermeture.run();
        });
        return controleur;
    }
}
