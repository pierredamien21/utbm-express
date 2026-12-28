package utbmexpress.modele;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** Le réseau complet, avec ce qui dépend des joueurs : qui possède quoi, et ce qui reste à prendre. */
public class Plateau extends Graphe {
    public Plateau(Collection<Lieu> lieux, List<Route> routes) {
        super(lieux, routes);
    }

    /** Les routes que l'on peut encore prendre. À 2 ou 3 joueurs, une route double ne sert qu'une fois. */
    public List<Route> getRoutesLibres(int nbJoueurs) {
        return getRoutes().stream().filter(route -> route.estLibre() && (nbJoueurs > 3 || !autreVoiePrise(route))).toList();
    }

    public List<Route> getRoutesDe(Joueur joueur) {
        return getRoutes().stream().filter(route -> route.getProprietaire() == joueur).toList();
    }

    /** Vrai si le joueur relie ces deux lieux avec ses seules routes. */
    public boolean sontRelies(Joueur joueur, Lieu depart, Lieu arrivee) {
        return new Graphe(getRoutesDe(joueur)).sontRelies(depart, arrivee);
    }

    /** Le nombre de cases du plus long trajet continu du joueur. Il peut repasser par un lieu, jamais par une route. */
    public int plusLongChemin(Joueur joueur) {
        List<Route> routes = getRoutesDe(joueur);
        int plusLong = 0;
        for (Route route : routes)
            for (Lieu depart : List.of(route.getDepart(), route.getArrivee()))
                plusLong = Math.max(plusLong, plusLongDepuis(depart, routes));
        return plusLong;
    }

    /** Essaie toutes les suites possibles à partir de ce lieu, avec les routes qui n'ont pas encore servi. */
    private static int plusLongDepuis(Lieu lieu, List<Route> restantes) {
        int plusLong = 0;
        for (Route route : restantes) {
            if (!route.touche(lieu)) continue;
            List<Route> suite = new ArrayList<>(restantes);
            suite.remove(route);
            plusLong = Math.max(plusLong, route.getLongueur() + plusLongDepuis(route.autreExtremite(lieu), suite));
        }
        return plusLong;
    }

    private boolean autreVoiePrise(Route route) {
        return getRoutes().stream().anyMatch(r -> !r.estLibre() && r.touche(route.getDepart()) && r.touche(route.getArrivee()));
    }
}
