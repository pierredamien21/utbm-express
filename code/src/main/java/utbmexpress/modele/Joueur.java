package utbmexpress.modele;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

/** Un joueur de la partie : ses pions, son score, sa main et les tickets entre lesquels il choisit. */
public class Joueur {
    public static final int PIONS_DEPART = 28;

    private final int idJoueur;
    private final String pseudo;
    private final CouleurPion couleurPions;
    private final Main main = new Main();
    private final List<TicketMission> ticketsProposes = new ArrayList<>();
    private int pions = PIONS_DEPART;
    private int score;
    private int ticketsReussis;
    private boolean aPlusLongTrajet;
    private boolean aQuitte;

    public Joueur(int idJoueur, String pseudo, CouleurPion couleurPions) {
        this.idJoueur = idJoueur;
        this.pseudo = pseudo;
        this.couleurPions = couleurPions;
    }

    public String getPseudo() {
        return pseudo;
    }

    public CouleurPion getCouleurPions() {
        return couleurPions;
    }

    public int getPions() {
        return pions;
    }

    public int getScore() {
        return score;
    }

    public Main getMain() {
        return main;
    }

    /** Ajoute des points au score, ou en retire si le nombre est négatif. */
    public void ajouterPoints(int points) {
        score += points;
    }

    public void retirerPions(int nb) {
        pions -= nb;
    }

    /** Vrai si le joueur a ces cartes, si elles paient la route et s'il lui reste assez de pions. */
    public boolean peutPrendre(Route route, List<CarteLigne> cartesJouees) {
        int cases = route.getLongueur();
        // La même carte donnée deux fois ne paie qu'une case : on compte aussi les cartes différentes.
        boolean uneParCase = cartesJouees.size() == cases && new HashSet<>(cartesJouees).size() == cases;
        List<Couleur> couleurs = cartesJouees.stream().filter(carte -> !carte.estUnPass()).map(CarteLigne::getCouleur).distinct().toList();
        boolean bonneCouleur = route.getCouleur().estUneLigne() ? List.of(route.getCouleur()).containsAll(couleurs) : couleurs.size() <= 1;
        return pions >= cases && uneParCase && bonneCouleur && main.getCartesLigne().containsAll(cartesJouees);
    }

    public void proposerTickets(List<TicketMission> tickets) {
        ticketsProposes.addAll(tickets);
    }

    public List<TicketMission> getTicketsProposes() {
        return Collections.unmodifiableList(ticketsProposes);
    }

    /** Met les tickets gardés dans la main et rend les autres. */
    public List<TicketMission> garderTickets(List<TicketMission> gardes) {
        List<TicketMission> rendus = new ArrayList<>(ticketsProposes);
        rendus.removeAll(gardes);
        gardes.forEach(main::ajouterTicket);
        ticketsProposes.clear();
        return rendus;
    }

    public void ajouterTicketReussi() {
        ticketsReussis++;
    }

    public int getTicketsReussis() {
        return ticketsReussis;
    }

    public void marquerPlusLongTrajet() {
        aPlusLongTrajet = true;
    }

    public boolean aPlusLongTrajet() {
        return aPlusLongTrajet;
    }

    /** Le joueur est parti : il garde ses routes et ses points, mais ne joue plus. */
    public void quitter() {
        aQuitte = true;
    }

    public boolean aQuitte() {
        return aQuitte;
    }
}
