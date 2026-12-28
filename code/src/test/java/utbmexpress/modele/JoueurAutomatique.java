package utbmexpress.modele;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Joue à la place d'un joueur, pour les tests et les mesures seulement.
 * Il relie ses tickets au plus court, commence par les passages les plus étroits et ne reprend des tickets que si les siens sont réussis.
 */
class JoueurAutomatique {
    /** Au-dessous, il n'a plus assez de pions pour se lancer dans un nouveau ticket. */
    private static final int PIONS_POUR_UN_TICKET = 10;

    private final Partie partie;
    private final Plateau plateau;
    private final Joueur joueur;
    private final boolean amasse;
    /** Les routes qu'il a le droit de prendre, avec ou sans les cartes : relevées au début de chaque tour. */
    private List<Route> ouvertes;

    /** Un joueur qui amasse attend d'avoir toutes les cartes de ses trajets avant de prendre une première route. */
    JoueurAutomatique(Partie partie, Plateau plateau, Joueur joueur, boolean amasse) {
        this.partie = partie;
        this.plateau = plateau;
        this.joueur = joueur;
        this.amasse = amasse;
    }

    void choisirTicketsDeDepart() throws ActionRefuseeException {
        ouvertes = routesOuvertes();
        partie.choisirTicketsDeDepart(joueur, meilleursTickets(Partie.TICKETS_MIN_DEPART));
    }

    void jouerUnTour() throws ActionRefuseeException {
        ouvertes = routesOuvertes();
        Set<Route> visees = routesVisees();
        List<Route> possibles = ouvertes.stream().filter(route -> !paiement(joueur, route).isEmpty())
                .sorted(Comparator.comparingInt(Route::getLongueur).reversed()).toList();
        Route utile = possibles.stream().filter(visees::contains).min(Comparator.comparingLong(this::passages)).orElse(null);
        boolean tousReussis = joueur.getMain().getTickets().stream().allMatch(ticket -> plateau.sontRelies(joueur, ticket.getDepart(), ticket.getArrivee()));
        boolean resteDesCartes = !partie.getCartesVisibles().isEmpty();

        if (utile != null && (!amasse || !resteDesCartes || peutToutPayer(visees))) prendre(utile);
        else if (tousReussis && joueur.getPions() >= PIONS_POUR_UN_TICKET && prendreDesTickets()) return;
        else if (visees.isEmpty() && !possibles.isEmpty()) prendre(possibles.get(0));
        else if (resteDesCartes) prendreDesCartes(visees);
        else if (!possibles.isEmpty()) prendre(possibles.get(0));
        else prendreDesTickets();
    }

    /** Le nombre de routes encore ouvertes au bout le plus encombré de cette route : moins il y en a, plus elle presse. */
    private long passages(Route route) {
        return Math.min(ouvertes.stream().filter(r -> r.touche(route.getDepart())).count(), ouvertes.stream().filter(r -> r.touche(route.getArrivee())).count());
    }

    /** Les cartes à jouer pour cette route, avec le moins de Pass possible ; aucune s'il ne peut pas la payer. */
    static List<CarteLigne> paiement(Joueur joueur, Route route) {
        List<CarteLigne> main = joueur.getMain().getCartesLigne(), meilleur = List.of();
        if (joueur.getPions() < route.getLongueur()) return meilleur;
        for (Couleur couleur : Couleur.values()) {
            if (route.getCouleur().estUneLigne() && couleur != route.getCouleur()) continue;
            List<CarteLigne> cartes = Stream.concat(main.stream().filter(carte -> carte.getCouleur() == couleur),
                    main.stream().filter(CarteLigne::estUnPass)).limit(route.getLongueur()).toList();
            if (cartes.size() == route.getLongueur() && (meilleur.isEmpty() || nbPass(cartes) < nbPass(meilleur))) meilleur = cartes;
        }
        return meilleur;
    }

    private static long nbPass(List<CarteLigne> cartes) {
        return cartes.stream().filter(CarteLigne::estUnPass).count();
    }

    private void prendre(Route route) throws ActionRefuseeException {
        partie.prendreRoute(route, paiement(joueur, route));
    }

    /** Le seul moyen de savoir s'il reste des tickets est d'en demander. */
    private boolean prendreDesTickets() throws ActionRefuseeException {
        try {
            partie.piocherTickets();
        } catch (ActionRefuseeException plusDeTicket) {
            return false;
        }
        partie.validerTickets(meilleursTickets(Partie.TICKETS_MIN_EN_JEU));
        return true;
    }

    // ------------------------------------------------------------------ les cartes

    private void prendreDesCartes(Set<Route> visees) throws ActionRefuseeException {
        prendreUneCarte(visees, true);
        if (partie.getJoueurCourant() == joueur && partie.getEtat() != EtatPartie.TERMINEE) prendreUneCarte(visees, false);
    }

    private void prendreUneCarte(Set<Route> visees, boolean premiere) throws ActionRefuseeException {
        List<CarteLigne> visibles = partie.getCartesVisibles();
        List<Couleur> couleurs = visibles.stream().map(CarteLigne::getCouleur).toList();
        for (Couleur couleur : couleurs) {
            if (couleur != null && visees.stream().anyMatch(route -> route.getCouleur() == couleur && joueur.getMain().compterCartes(couleur) < route.getLongueur())) {
                partie.prendreCarteVisible(couleurs.indexOf(couleur));
                return;
            }
        }
        if (premiere && couleurs.contains(null) && visees.stream().anyMatch(route -> route.getCouleur().estUneLigne())) {
            partie.prendreCarteVisible(couleurs.indexOf(null));
            return;
        }
        try {
            partie.prendreCarteCachee();
        } catch (ActionRefuseeException piocheVide) {
            Couleur couleur = couleurs.stream().filter(c -> c != null).findFirst().orElse(null);
            partie.prendreCarteVisible(couleurs.indexOf(couleur));
        }
    }

    private boolean peutToutPayer(Set<Route> visees) {
        List<CarteLigne> main = new ArrayList<>(joueur.getMain().getCartesLigne());
        Joueur essai = new Joueur(0, "essai", joueur.getCouleurPions());
        main.forEach(essai.getMain()::ajouterCarteLigne);
        for (boolean grise : new boolean[]{false, true}) {   // les routes grises, moins exigeantes, en dernier
            for (Route route : visees) {
                if (route.getCouleur().estUneLigne() == grise) continue;
                List<CarteLigne> cartes = paiement(essai, route);
                if (cartes.isEmpty()) return false;
                essai.getMain().retirerCartesLigne(cartes);
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ les trajets

    /** Au moins ce nombre de tickets, les moins chers d'abord, puis ceux qui ne demandent presque rien de plus. */
    private List<TicketMission> meilleursTickets(int minimum) {
        List<TicketMission> gardes = new ArrayList<>();
        joueur.getTicketsProposes().stream()
                .sorted(Comparator.comparingDouble(ticket -> cout(chemin(Set.of(), ticket)) / (double) ticket.getPoints()))
                .forEach(ticket -> {
                    if (gardes.size() < minimum || cout(chemin(Set.of(), ticket)) <= 2) gardes.add(ticket);
                });
        return gardes;
    }

    /** Les routes qui lui manquent pour ses tickets, les plus rentables d'abord, tant qu'il lui reste assez de pions. */
    private Set<Route> routesVisees() {
        Set<Route> visees = new LinkedHashSet<>();
        for (TicketMission ticket : joueur.getMain().getTickets().stream().sorted(Comparator.comparingInt(TicketMission::getPoints).reversed()).toList()) {
            Set<Route> chemin = chemin(visees, ticket);
            if (chemin != null && cout(visees) + cout(chemin) <= joueur.getPions()) visees.addAll(chemin);
        }
        return visees;
    }

    private static int cout(Set<Route> chemin) {
        return chemin == null ? 100 : chemin.stream().mapToInt(Route::getLongueur).sum();
    }

    private List<Route> routesOuvertes() {
        List<Route> siennes = plateau.getRoutesDe(joueur);
        return plateau.getRoutesLibres(partie.getJoueurs().size()).stream()
                .filter(route -> siennes.stream().noneMatch(r -> r.touche(route.getDepart()) && r.touche(route.getArrivee()))).toList();
    }

    /** Les routes à prendre pour relier ce ticket au plus court, en passant par les siennes ; null s'il n'y a plus de passage. */
    private Set<Route> chemin(Set<Route> dejaVisees, TicketMission ticket) {
        Set<Route> gratuites = new LinkedHashSet<>(plateau.getRoutesDe(joueur));
        gratuites.addAll(dejaVisees);
        List<Route> toutes = Stream.concat(gratuites.stream(), ouvertes.stream()).toList();
        Map<Lieu, Integer> distances = new HashMap<>(Map.of(ticket.getDepart(), 0));
        Map<Lieu, Route> venuePar = new HashMap<>();
        for (boolean change = true; change; ) {
            change = false;
            for (Route route : toutes) {
                for (Lieu lieu : List.of(route.getDepart(), route.getArrivee())) {
                    if (!distances.containsKey(lieu)) continue;
                    int distance = distances.get(lieu) + (gratuites.contains(route) ? 0 : route.getLongueur());
                    Lieu autre = route.autreExtremite(lieu);
                    if (distance >= distances.getOrDefault(autre, Integer.MAX_VALUE)) continue;
                    distances.put(autre, distance);
                    venuePar.put(autre, route);
                    change = true;
                }
            }
        }
        if (!distances.containsKey(ticket.getArrivee())) return null;
        Set<Route> chemin = new LinkedHashSet<>();
        for (Lieu lieu = ticket.getArrivee(); lieu != ticket.getDepart(); lieu = venuePar.get(lieu).autreExtremite(lieu))
            if (!gratuites.contains(venuePar.get(lieu))) chemin.add(venuePar.get(lieu));
        return chemin;
    }
}
