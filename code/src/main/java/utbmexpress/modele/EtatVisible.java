package utbmexpress.modele;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Ce qu'un joueur a le droit de voir de la partie : le seul objet que les écrans affichent et que l'hôte envoie.
 * Il ne contient que des valeurs, jamais un objet du jeu : la main d'un autre joueur ne peut pas s'y glisser.
 * La couleur des pions y désigne un joueur, puisque chacun a la sienne.
 *
 * @param numeroSalle     null quand tous les joueurs sont sur le même poste
 * @param nbJoueurs       le nombre de joueurs attendus dans la salle
 * @param joueurs         dans l'ordre des tours, puis dans l'ordre du classement quand la partie est terminée
 * @param joueurCourant   null tant que les tours n'ont pas commencé, et quand la partie est terminée
 * @param deuxiemeCarte   vrai si le joueur courant a pris une carte Ligne et doit en prendre une deuxième
 * @param routesPrises    le joueur qui occupe chaque route prise, par identifiant de route
 * @param moi             le joueur à qui cet état est destiné, null pour un hôte qui ne joue pas
 * @param main            ses cartes Ligne, que lui seul reçoit, comme ses tickets
 * @param ticketsProposes les tickets entre lesquels il doit choisir ; vide quand il n'a rien à choisir
 */
public record EtatVisible(
        String numeroSalle,
        int nbJoueurs,
        EtatPartie etat,
        List<JoueurVisible> joueurs,
        CouleurPion joueurCourant,
        boolean deuxiemeCarte,
        Map<Integer, CouleurPion> routesPrises,
        List<CarteVisible> cartesVisibles,
        CouleurPion moi,
        List<CarteVisible> main,
        List<TicketVisible> tickets,
        List<TicketVisible> ticketsProposes) {

    /** Un joueur, tel que tous le voient. Ses tickets ne sont révélés qu'à la fin : la liste est vide avant. */
    public record JoueurVisible(String pseudo, CouleurPion couleur, int pions, int score, boolean aQuitte,
                                int ticketsReussis, boolean aPlusLongTrajet, List<TicketVisible> tickets) { }

    /** Une carte Ligne ; la couleur est null pour un Pass. */
    public record CarteVisible(int idCarte, Couleur couleur) { }

    /** Un ticket mission, avec les noms de ses deux lieux ; il est réussi quand le joueur les a reliés. */
    public record TicketVisible(int idCarte, TypeSeance type, String depart, String arrivee, Site site,
                                String salleDeCours, int points, boolean reussi) { }

    /** L'état de la partie vu par ce joueur ; null : ce que tout le monde peut voir. */
    public static EtatVisible pour(Joueur moi, Partie partie) {
        Plateau plateau = partie.getPlateau();
        EtatPartie etat = partie.getEtat();
        boolean enCours = etat == EtatPartie.EN_COURS || etat == EtatPartie.DERNIER_TOUR, terminee = etat == EtatPartie.TERMINEE;
        List<JoueurVisible> joueurs = new ArrayList<>();
        for (Joueur joueur : terminee ? partie.getClassement() : partie.getJoueurs())
            joueurs.add(new JoueurVisible(joueur.getPseudo(), joueur.getCouleurPions(), joueur.getPions(), joueur.getScore(), joueur.aQuitte(),
                    joueur.getTicketsReussis(), joueur.aPlusLongTrajet(), terminee ? tickets(joueur, joueur.getMain().getTickets(), plateau) : List.of()));
        Map<Integer, CouleurPion> routesPrises = new TreeMap<>();
        for (Route route : plateau.getRoutes())
            if (!route.estLibre()) routesPrises.put(route.getIdRoute(), route.getProprietaire().getCouleurPions());

        return new EtatVisible(partie.getNumeroSalle(), partie.getNbJoueurs(), etat, joueurs, enCours ? partie.getJoueurCourant().getCouleurPions() : null,
                enCours && partie.getCartesLignePiochees() > 0, routesPrises, cartes(partie.getCartesVisibles()),
                moi == null ? null : moi.getCouleurPions(),
                moi == null ? List.of() : cartes(moi.getMain().getCartesLigne()),
                moi == null ? List.of() : tickets(moi, moi.getMain().getTickets(), plateau),
                moi == null ? List.of() : tickets(moi, moi.getTicketsProposes(), plateau));
    }

    private static List<CarteVisible> cartes(List<CarteLigne> cartes) {
        return cartes.stream().map(carte -> new CarteVisible(carte.getIdCarte(), carte.getCouleur())).toList();
    }

    private static List<TicketVisible> tickets(Joueur joueur, List<TicketMission> tickets, Plateau plateau) {
        return tickets.stream().map(ticket -> new TicketVisible(ticket.getIdCarte(), ticket.getType(), ticket.getDepart().getNom(), ticket.getArrivee().getNom(),
                ticket.getSite(), ticket.getSalleDeCours(), ticket.getPoints(), plateau.sontRelies(joueur, ticket.getDepart(), ticket.getArrivee()))).toList();
    }

    /** Le même état sans rien de privé, quand un autre joueur vient s'asseoir au même poste. */
    public EtatVisible sansMain() {
        return new EtatVisible(numeroSalle, nbJoueurs, etat, joueurs, joueurCourant, deuxiemeCarte, routesPrises, cartesVisibles, null, List.of(), List.of(), List.of());
    }

    // ------------------------------------------------------------------ ce que l'écran en déduit pour aider le joueur ; Partie reste seule juge

    /** Vrai quand c'est à ce joueur de prendre des cartes Ligne, une route ou des tickets. */
    public boolean aMonTour() {
        return moi != null && moi == joueurCourant && ticketsProposes.isEmpty();
    }

    /** Vrai quand la partie attend ce joueur : c'est son tour, ou il a des tickets à choisir. */
    public boolean estAttendu() {
        return aMonTour() || !ticketsProposes.isEmpty();
    }

    /** Le joueur qui a cette couleur. */
    public JoueurVisible joueur(CouleurPion couleur) {
        return joueurs.stream().filter(joueur -> joueur.couleur() == couleur).findFirst().orElseThrow();
    }

    /** Les cartes Ligne arrivées dans sa main depuis cet autre état. */
    public List<CarteVisible> cartesRecuesDepuis(EtatVisible avant) {
        return main.stream().filter(carte -> !avant.main().contains(carte)).toList();
    }

    /** Le nombre de cartes de cette couleur dans sa main ; null compte les Pass. */
    public int compterCartes(Couleur couleur) {
        return (int) main.stream().filter(carte -> carte.couleur() == couleur).count();
    }

    /** Les couleurs avec lesquelles ce joueur peut payer cette route, complétées par ses Pass ; null : des Pass seuls. Aucune s'il ne peut pas la prendre. */
    public List<Couleur> couleursPour(Route route, Plateau plateau) {
        int cases = route.getLongueur(), pass = compterCartes(null);
        int pions = joueurs.stream().filter(joueur -> joueur.couleur() == moi).mapToInt(JoueurVisible::pions).sum();
        List<Couleur> couleurs = new ArrayList<>();
        if (moi == null || pions < cases || estFermee(route, plateau)) return couleurs;
        for (Couleur couleur : route.getCouleur().estUneLigne() ? List.of(route.getCouleur()) : List.of(Couleur.values()))
            if (compterCartes(couleur) > 0 && compterCartes(couleur) + pass >= cases) couleurs.add(couleur);
        if (pass >= cases) couleurs.add(null);
        return couleurs;
    }

    /** Vrai si la route est prise, si ce joueur a l'autre voie, ou si l'autre voie est prise à 2 ou 3 joueurs. */
    public boolean estFermee(Route route, Plateau plateau) {
        return plateau.getRoutes().stream().filter(voie -> voie.touche(route.getDepart()) && voie.touche(route.getArrivee())).anyMatch(voie -> {
            CouleurPion occupant = routesPrises.get(voie.getIdRoute());
            return occupant != null && (voie == route || occupant == moi || nbJoueurs <= 3);
        });
    }
}
