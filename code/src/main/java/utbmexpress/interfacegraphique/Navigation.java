package utbmexpress.interfacegraphique;

import java.util.function.Supplier;
import javax.swing.JPanel;
import utbmexpress.modele.ActionsJoueur;
import utbmexpress.modele.EcouteurPartie;
import utbmexpress.modele.Partie;

/**
 * Ce que les contrôleurs demandent au jeu pour passer d'un écran à l'autre. Lanceur le réalise :
 * il est seul à connaître à la fois les données, les écrans et la fenêtre.
 */
public interface Navigation {
    /**
     * Remplace l'écran affiché.
     *
     * @param question  donne ce qu'il faut demander avant de fermer la fenêtre ; elle rend null s'il n'y a rien à perdre
     * @param fermeture ce qui se ferme avec la fenêtre
     */
    void montrer(JPanel ecran, Supplier<String> question, Runnable fermeture);

    /** Vrai si le joueur accepte de fermer ; une première ligne pour la question, une seconde pour ce qu'il perdrait. Null : rien à demander. */
    boolean confirmer(String question);

    /** Le joueur est attendu : si une autre fenêtre est devant, celle du jeu l'appelle. */
    void signaler();

    /** L'écran d'accueil, prêt pour une autre partie. */
    void accueillir();

    /** Une partie toute neuve, avec son plateau et ses pioches, qui attend ses joueurs. */
    Partie nouvellePartie();

    /** Ouvre l'écran de partie, dont les gestes passent par ces actions ; rend celui à qui donner les états et les refus. Voir montrer pour la suite. */
    EcouteurPartie jouer(ActionsJoueur actions, Supplier<String> question, Runnable fermeture);

    /** Une deuxième fenêtre du jeu sur ce poste, prête à rejoindre cette salle. */
    void ouvrirAutreFenetre(String numeroSalle);
}
