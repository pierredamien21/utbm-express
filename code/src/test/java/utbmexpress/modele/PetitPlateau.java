package utbmexpress.modele;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Un petit réseau dessiné à la main, dont chaque réponse se compte sans ordinateur. */
abstract class PetitPlateau {
    final List<Route> routes = new ArrayList<>();
    private final Map<String, Lieu> lieux = new TreeMap<>();

    /** Une route grise libre ; route("AB", 2) relie A à B en 2 cases. */
    Route route(String extremites, int longueur) {
        return route(extremites, Couleur.GRIS, longueur);
    }

    Route route(String extremites, Couleur couleur, int longueur) {
        Route route = new Route(routes.size() + 1, lieu(extremites.substring(0, 1)), lieu(extremites.substring(1)), couleur, longueur, false);
        routes.add(route);
        return route;
    }

    Lieu lieu(String id) {
        return lieux.computeIfAbsent(id, i -> new Lieu(i, "Lieu " + i, null, ""));
    }

    Plateau plateau() {
        return new Plateau(lieux.values(), routes);
    }
}
