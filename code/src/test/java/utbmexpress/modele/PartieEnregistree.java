package utbmexpress.modele;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import utbmexpress.donnees.ChargeurDonnees;

/** Une partie entière jouée d'avance, sur un seul poste, par des joueurs automatiques : chaque action, et ce que chacun doit voir ensuite. */
public class PartieEnregistree extends Partie {
    /** L'auteur d'une action, par son rang dans l'ordre des tours, et ce que voit ensuite chaque joueur, dans le même ordre. */
    public record Etape(int auteur, Consumer<ActionsJoueur> action, List<EtatVisible> vues) { }

    public final List<Etape> etapes = new ArrayList<>();
    private final String numeroSalle;

    /** @param numeroSalle celui de la salle où la partie sera rejouée : seule différence, sinon, entre deux parties de même graine */
    public PartieEnregistree(long graine, String numeroSalle, List<String> pseudos) throws ActionRefuseeException {
        this(new ChargeurDonnees(), graine, numeroSalle, pseudos);
    }

    private PartieEnregistree(ChargeurDonnees donnees, long graine, String numeroSalle, List<String> pseudos) throws ActionRefuseeException {
        super(donnees.getPlateau(), donnees.getCartesLigne(), donnees.getTickets(), graine);
        this.numeroSalle = numeroSalle;
        initialiserPartie(pseudos.size());
        for (String pseudo : pseudos) ajouterJoueur(pseudo);
        List<JoueurAutomatique> automates = getJoueurs().stream().map(joueur -> new JoueurAutomatique(this, donnees.getPlateau(), joueur, false)).toList();
        for (JoueurAutomatique automate : automates) automate.choisirTicketsDeDepart();
        while (getEtat() != EtatPartie.TERMINEE) automates.get(getJoueurs().indexOf(getJoueurCourant())).jouerUnTour();
    }

    private void noter(Joueur auteur, Consumer<ActionsJoueur> action) {
        etapes.add(new Etape(getJoueurs().indexOf(auteur), action, getJoueurs().stream().map(joueur -> EtatVisible.pour(joueur, this)).toList()));
    }

    private static List<Integer> identifiants(List<? extends Carte> cartes) {
        return cartes.stream().map(Carte::getIdCarte).toList();
    }

    /** Les cartes choisies, dans l'ordre où l'hôte les retrouve d'après leurs identifiants : défaussées autrement, elles changeraient le prochain mélange. */
    private static <T> List<T> choisies(List<T> possibles, List<T> choix) {
        return possibles.stream().filter(choix::contains).toList();
    }

    @Override String getNumeroSalle() {
        return numeroSalle;
    }

    @Override public void choisirTicketsDeDepart(Joueur joueur, List<TicketMission> choix) throws ActionRefuseeException {
        List<TicketMission> gardes = choisies(joueur.getTicketsProposes(), choix);
        super.choisirTicketsDeDepart(joueur, gardes);
        noter(joueur, actions -> actions.choisirTicketsDeDepart(identifiants(gardes)));
    }

    @Override public void prendreCarteVisible(int indice) throws ActionRefuseeException {
        Joueur auteur = getJoueurCourant();
        super.prendreCarteVisible(indice);
        noter(auteur, actions -> actions.prendreCarteVisible(indice));
    }

    @Override public void prendreCarteCachee() throws ActionRefuseeException {
        Joueur auteur = getJoueurCourant();
        super.prendreCarteCachee();
        noter(auteur, ActionsJoueur::prendreCarteCachee);
    }

    @Override public void prendreRoute(Route route, List<CarteLigne> choix) throws ActionRefuseeException {
        Joueur auteur = getJoueurCourant();
        List<CarteLigne> cartes = choisies(auteur.getMain().getCartesLigne(), choix);
        super.prendreRoute(route, cartes);
        noter(auteur, actions -> actions.prendreRoute(route.getIdRoute(), identifiants(cartes)));
    }

    @Override public List<TicketMission> piocherTickets() throws ActionRefuseeException {
        Joueur auteur = getJoueurCourant();
        List<TicketMission> tickets = super.piocherTickets();
        noter(auteur, ActionsJoueur::piocherTickets);
        return tickets;
    }

    @Override public void validerTickets(List<TicketMission> choix) throws ActionRefuseeException {
        Joueur auteur = getJoueurCourant();
        List<TicketMission> gardes = choisies(auteur.getTicketsProposes(), choix);
        super.validerTickets(gardes);
        noter(auteur, actions -> actions.validerTickets(identifiants(gardes)));
    }
}
