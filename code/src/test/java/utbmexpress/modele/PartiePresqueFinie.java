package utbmexpress.modele;

import java.util.List;
import javax.swing.SwingUtilities;
import utbmexpress.Lanceur;
import utbmexpress.donnees.ChargeurDonnees;
import utbmexpress.interfacegraphique.Theme;

/**
 * Ouvre le jeu sur une partie presque finie : des joueurs automatiques ont joué à la place de ceux inscrits à l'accueil, à qui il reste quelques tours avant le décompte.
 * Ce n'est pas un test. Pour lancer cette classe après une construction, depuis le dossier du projet :
 * java -cp "target\UTBM_Express.jar;target\test-classes" utbmexpress.modele.PartiePresqueFinie
 */
class PartiePresqueFinie extends Lanceur {
    /** Le joueur qui a le moins de pions peut encore prendre une ou deux routes. */
    private static final int PIONS = 6;

    private PartiePresqueFinie() {
        super(2000);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Theme.installer();
            new PartiePresqueFinie().accueillir();
        });
    }

    /** Avancée dès que la salle est complète, la partie s'ouvre ainsi sur chaque poste, qu'il y en ait un ou plusieurs. */
    @Override public Partie nouvellePartie() {
        ChargeurDonnees donnees = new ChargeurDonnees();
        return new Partie(donnees.getPlateau(), donnees.getCartesLigne(), donnees.getTickets(), System.nanoTime()) {
            @Override public void demarrer() {
                super.demarrer();
                avancer(this);
            }
        };
    }

    static void avancer(Partie partie) {
        List<Joueur> joueurs = partie.getJoueurs();
        List<JoueurAutomatique> automates = joueurs.stream().map(joueur -> new JoueurAutomatique(partie, partie.getPlateau(), joueur, false)).toList();
        try {
            for (JoueurAutomatique automate : automates) automate.choisirTicketsDeDepart();
            while (joueurs.stream().allMatch(joueur -> joueur.getPions() > PIONS)) automates.get(joueurs.indexOf(partie.getJoueurCourant())).jouerUnTour();
        } catch (ActionRefuseeException e) {
            throw new AssertionError(e);
        }
    }
}
