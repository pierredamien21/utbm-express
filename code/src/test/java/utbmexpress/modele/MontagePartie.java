package utbmexpress.modele;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.function.Executable;

/** Une partie montée pour un test : un petit plateau, les cartes voulues et des joueurs déjà assis. */
abstract class MontagePartie extends PetitPlateau {
    final List<TicketMission> tickets = new ArrayList<>();
    List<CarteLigne> paquet = paquet(8, 8);
    long graine = 1;
    Plateau plateau;
    Partie partie;

    /** La salle se remplit et la partie se lance. Sans ticket à choisir, le premier tour commence aussitôt. */
    void lancer(String... pseudos) throws ActionRefuseeException {
        plateau = plateau();
        partie = new Partie(plateau, paquet, tickets, graine);
        partie.initialiserPartie(pseudos.length);
        partie.genererNumeroSalle();
        for (String pseudo : pseudos) partie.ajouterJoueur(pseudo);
    }

    /** Chacun garde tous les tickets proposés : le premier tour commence. */
    void garderTousLesTickets() throws ActionRefuseeException {
        for (Joueur joueur : partie.getJoueurs()) partie.choisirTicketsDeDepart(joueur, joueur.getTicketsProposes());
    }

    static List<CarteLigne> paquet(int parCouleur, int pass) {
        List<CarteLigne> cartes = new ArrayList<>();
        for (Couleur couleur : Couleur.values())
            for (int i = 0; couleur.estUneLigne() && i < parCouleur; i++) cartes.add(new CarteLigne(cartes.size() + 1, couleur));
        for (int i = 0; i < pass; i++) cartes.add(new CarteLigne(cartes.size() + 1, null));
        return cartes;
    }

    TicketMission ticket(String extremites, int points) {
        TicketMission ticket = new TicketMission(tickets.size() + 1, lieu(extremites.substring(0, 1)), lieu(extremites.substring(1)), TypeSeance.TD, "Salle", points);
        tickets.add(ticket);
        return ticket;
    }

    Joueur joueur(String pseudo) {
        return partie.getJoueurs().stream().filter(joueur -> joueur.getPseudo().equals(pseudo)).findFirst().orElseThrow();
    }

    /** Ajoute à la main du joueur des cartes de cette couleur (null : des Pass), et les rend pour les jouer. */
    List<CarteLigne> donner(Joueur joueur, Couleur couleur, int nombre) {
        List<CarteLigne> cartes = new ArrayList<>();
        for (int i = 0; i < nombre; i++) cartes.add(new CarteLigne(1000 + joueur.getMain().getCartesLigne().size() + i, couleur));
        cartes.forEach(joueur.getMain()::ajouterCarteLigne);
        return cartes;
    }

    static void viderLaMain(Joueur joueur) {
        joueur.getMain().retirerCartesLigne(List.copyOf(joueur.getMain().getCartesLigne()));
    }

    /** Le joueur courant prend deux cartes cachées : un tour qui ne change ni ses pions, ni son score. */
    void passerUnTour() throws ActionRefuseeException {
        partie.prendreCarteCachee();
        partie.prendreCarteCachee();
    }

    void assertTourDe(String pseudo) {
        assertEquals(pseudo, partie.getJoueurCourant().getPseudo());
    }

    /** L'action est refusée pour cette raison, et rien n'a changé dans la partie. */
    void assertRefus(String raison, Executable action) {
        String avant = photo(partie, plateau);
        assertEquals(raison, assertThrows(ActionRefuseeException.class, action).getMessage());
        assertEquals(avant, photo(partie, plateau));
    }

    /** Tout ce que la partie laisse voir : l'état, le joueur courant, les cartes visibles, puis chaque joueur. */
    static String photo(Partie partie, Plateau plateau) {
        StringBuilder photo = new StringBuilder(partie.getEtat() + ", visibles " + ids(partie.getCartesVisibles()));
        if (!partie.getJoueurs().isEmpty()) photo.append(", tour de ").append(partie.getJoueurCourant().getPseudo());
        for (Joueur j : partie.getJoueurs())
            photo.append('\n').append(j.getPseudo()).append(' ').append(j.getCouleurPions()).append(" : ").append(j.getPions()).append(" pions, ")
                    .append(j.getScore()).append(" points, main ").append(ids(j.getMain().getCartesLigne())).append(", tickets ")
                    .append(ids(j.getMain().getTickets())).append(", proposés ").append(ids(j.getTicketsProposes())).append(", routes ")
                    .append(plateau.getRoutesDe(j).stream().map(Route::getIdRoute).toList()).append(j.aQuitte() ? ", a quitté" : "");
        return photo.toString();
    }

    static String ids(List<? extends Carte> cartes) {
        return cartes.stream().map(carte -> String.valueOf(carte.getIdCarte())).collect(Collectors.joining(" ", "[", "]"));
    }
}
