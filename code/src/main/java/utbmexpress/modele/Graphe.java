package utbmexpress.modele;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Des lieux et les routes qui les relient. */
public class Graphe {
    private final Map<String, Lieu> lieux = new LinkedHashMap<>();
    private final List<Route> routes;

    public Graphe(Collection<Lieu> lieux, List<Route> routes) {
        lieux.forEach(lieu -> this.lieux.put(lieu.getId(), lieu));
        this.routes = List.copyOf(routes);
    }

    /** Le graphe formé par ces seules routes, par exemple celles d'un joueur. */
    public Graphe(List<Route> routes) {
        this(List.of(), routes);
        for (Route route : routes) {
            lieux.put(route.getDepart().getId(), route.getDepart());
            lieux.put(route.getArrivee().getId(), route.getArrivee());
        }
    }

    public Lieu getLieu(String id) {
        Lieu lieu = lieux.get(id);
        if (lieu == null) throw new IllegalArgumentException("Lieu inconnu : " + id);
        return lieu;
    }

    public List<Route> getRoutes() {
        return routes;
    }

    /** Vrai si une suite continue de routes mène d'un lieu à l'autre. */
    public boolean sontRelies(Lieu depart, Lieu arrivee) {
        Set<Lieu> atteints = new HashSet<>(Set.of(depart));
        Deque<Lieu> aVisiter = new ArrayDeque<>(atteints);
        while (!aVisiter.isEmpty()) {
            Lieu lieu = aVisiter.pop();
            if (lieu.equals(arrivee)) return true;
            for (Route route : routes) {
                if (!route.touche(lieu)) continue;
                Lieu voisin = route.autreExtremite(lieu);
                if (atteints.add(voisin)) aVisiter.push(voisin);
            }
        }
        return false;
    }
}
