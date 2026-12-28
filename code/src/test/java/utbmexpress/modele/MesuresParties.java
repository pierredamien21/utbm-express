package utbmexpress.modele;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.TreeSet;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;
import utbmexpress.donnees.ChargeurDonnees;

/**
 * Combien de cartes Ligne et de Pass faut-il, et que donnent les parties à cinq joueurs ?
 * Ce n'est pas un test : la construction du jeu ne lance pas cette classe. Pour refaire le tableau :
 * ./mvnw test -Dtest=MesuresParties -Dparties=500
 */
class MesuresParties {
    private static final int PARTIES = Integer.getInteger("parties", 100);

    /** Les mesures d'une partie, dans l'ordre des colonnes du tableau. */
    private static double[] jouer(int nbJoueurs, int parCouleur, int pass, int nbQuiAmassent, long graine) {
        try {
            ChargeurDonnees donnees = new ChargeurDonnees();
            Plateau plateau = donnees.getPlateau();
            Partie partie = new Partie(plateau, MontagePartie.paquet(parCouleur, pass), donnees.getTickets(), graine);
            partie.initialiserPartie(nbJoueurs);
            for (int i = 1; i <= nbJoueurs; i++) partie.ajouterJoueur("Joueur " + i);
            List<Joueur> joueurs = partie.getJoueurs();
            List<JoueurAutomatique> automates = new ArrayList<>();
            for (int i = 0; i < nbJoueurs; i++) automates.add(new JoueurAutomatique(partie, plateau, joueurs.get(i), (i + graine) % nbJoueurs < nbQuiAmassent));
            for (JoueurAutomatique automate : automates) automate.choisirTicketsDeDepart();

            int tours = 0, sansCarte = 0, incompletes = 0, toursPasses = 0;
            boolean dernierTour = false;
            while (partie.getEtat() != EtatPartie.TERMINEE) {
                int courant = joueurs.indexOf(partie.getJoueurCourant());
                automates.get(courant).jouerUnTour();
                tours++;
                if (partie.getCartesVisibles().isEmpty()) sansCarte++;
                if (partie.getCartesVisibles().size() < Partie.CARTES_VISIBLES) incompletes++;
                if (partie.getEtat() == EtatPartie.DERNIER_TOUR) dernierTour = true;
                if (partie.getEtat() != EtatPartie.TERMINEE) toursPasses += (joueurs.indexOf(partie.getJoueurCourant()) - courant - 1 + nbJoueurs) % nbJoueurs;
            }
            double tickets = joueurs.stream().mapToInt(joueur -> joueur.getMain().getTickets().size()).sum();
            return new double[]{
                (double) tours / nbJoueurs, dernierTour ? 100 : 0, toursPasses, 100.0 * sansCarte / tours, 100.0 * incompletes / tours,
                100 * joueurs.stream().mapToInt(Joueur::getTicketsReussis).sum() / tickets,
                joueurs.stream().mapToInt(Joueur::getScore).average().getAsDouble(),
                partie.getClassement().get(0).getScore(),
                partie.getClassement().get(0) == joueurs.get(0) ? 100 : 0};
        } catch (ActionRefuseeException e) {
            throw new AssertionError("un joueur automatique a tenté une action interdite, graine " + graine, e);
        }
    }

    @Test void mesurer() {
        System.out.printf("%n%d parties par ligne. « Amassent » : les joueurs qui gardent leurs cartes jusqu'à pouvoir payer tout un trajet.%n", PARTIES);
        System.out.printf("%-8s %-7s %-8s | %7s %8s %7s | %7s %10s | %8s %6s %6s %6s%n", "cartes", "joueurs", "amassent",
                "tours/j", "dern.t %", "passés", "sans c%", "< 5 vis. %", "réussis%", "moyen", "gagn.", "1er %");
        for (int[] paquet : new int[][]{{8, 8}, {10, 10}, {12, 14}}) {
            for (int nbJoueurs = Partie.JOUEURS_MIN; nbJoueurs <= Partie.JOUEURS_MAX; nbJoueurs++) {
                for (int nbQuiAmassent : new TreeSet<>(List.of(0, nbJoueurs / 2, nbJoueurs))) {
                    int nb = nbJoueurs;
                    List<double[]> parties = LongStream.rangeClosed(1, PARTIES).parallel().mapToObj(graine -> jouer(nb, paquet[0], paquet[1], nbQuiAmassent, graine)).toList();
                    double[] m = new double[parties.get(0).length];
                    Arrays.setAll(m, i -> parties.stream().mapToDouble(partie -> partie[i]).average().getAsDouble());
                    System.out.printf("%2d + %-3d %-7d %-8d | %7.1f %8.1f %7.2f | %7.1f %10.1f | %8.0f %6.0f %6.0f %6.0f%n",
                            paquet[0], paquet[1], nbJoueurs, nbQuiAmassent, m[0], m[1], m[2], m[3], m[4], m[5], m[6], m[7], m[8]);
                }
            }
        }
    }
}
