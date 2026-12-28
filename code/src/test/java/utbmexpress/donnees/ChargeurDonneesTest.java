package utbmexpress.donnees;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;
import utbmexpress.modele.CarteLigne;
import utbmexpress.modele.Couleur;
import utbmexpress.modele.Lieu;
import utbmexpress.modele.Route;
import utbmexpress.modele.Site;
import utbmexpress.modele.TicketMission;
import utbmexpress.modele.TypeSeance;

/** Les quatre fichiers JSON, comparés à ce que le rapport annonce. */
class ChargeurDonneesTest {
    private final ChargeurDonnees donnees = new ChargeurDonnees();
    private final List<Route> routes = donnees.getPlateau().getRoutes();

    @Test void lePlateauEstComplet() {
        assertEquals(60, donnees.getPositions().size(), "lieux");
        assertEquals(99, routes.size(), "voies");
        assertEquals(83, routes.stream().map(ChargeurDonneesTest::extremites).distinct().count(), "routes");
        assertEquals(141, routes.stream().mapToInt(Route::getLongueur).sum(), "cases");
        assertEquals(35, routes.stream().filter(Route::estAPied).count(), "trajets à pied");
    }

    /** Gson remplace par null, sans prévenir, une couleur ou un site mal écrit : ces nombres le révèlent. */
    @Test void chaqueLigneASesVoiesEtChaqueSiteSesLieux() {
        Map<Couleur, Integer> voies = new HashMap<>();
        for (Route route : routes) voies.merge(Objects.requireNonNull(route.getCouleur(), "voie " + route.getIdRoute()), 1, Integer::sum);
        assertEquals(Map.of(Couleur.OPTYMO_1, 5, Couleur.OPTYMO_2, 6, Couleur.OPTYMO_3, 14, Couleur.LIGNE_X, 1, Couleur.THNS_1, 8,
                Couleur.THNS_2, 8, Couleur.LIGNE_D, 3, Couleur.TER, 2, Couleur.GRIS, 52), voies);

        Map<Site, Integer> lieux = new HashMap<>();
        for (String id : donnees.getPositions().keySet()) lieux.merge(donnees.getPlateau().getLieu(id).getSite(), 1, Integer::sum);
        assertEquals(12, lieux.get(Site.BELFORT));
        assertEquals(9, lieux.get(Site.SEVENANS));
        assertEquals(4, lieux.get(Site.MONTBELIARD));
    }

    @Test void chaqueTicketVautSonPlusCourtTrajet() {
        assertEquals(30, donnees.getTickets().size());
        for (TicketMission ticket : donnees.getTickets())
            assertEquals(plusCourtTrajet(ticket.getDepart(), ticket.getArrivee()), ticket.getPoints(),
                    ticket.getDepart().getNom() + " - " + ticket.getArrivee().getNom());
    }

    @Test void chaqueTicketMeneAUnBatimentDeLUtbm() {
        for (TicketMission ticket : donnees.getTickets()) {
            assertNotNull(ticket.getSite(), "ticket " + ticket.getIdCarte());
            assertNotNull(ticket.getType(), "ticket " + ticket.getIdCarte());
        }
    }

    @Test void chaqueLigneAHuitCartesEtIlYAHuitPass() {
        Map<Couleur, Integer> nombres = new HashMap<>();
        for (CarteLigne carte : donnees.getCartesLigne()) nombres.merge(carte.getCouleur() == null ? Couleur.GRIS : carte.getCouleur(), 1, Integer::sum);
        for (Couleur couleur : Couleur.values()) assertEquals(8, nombres.get(couleur), couleur == Couleur.GRIS ? "Pass" : couleur.toString());
    }

    @Test void unIdentifiantNeSertQuUneFois() {
        assertEquals(99, routes.stream().map(Route::getIdRoute).distinct().count());
        assertEquals(30, donnees.getTickets().stream().map(TicketMission::getIdCarte).distinct().count());
        assertEquals(72, donnees.getCartesLigne().stream().map(CarteLigne::getIdCarte).distinct().count());
    }

    @Test void lesDeuxVoiesDUneRouteDoubleSontDePartEtDAutre() {
        Map<Set<String>, Set<Integer>> cotes = new HashMap<>();
        for (Route route : routes) cotes.computeIfAbsent(extremites(route), e -> new TreeSet<>()).add(donnees.getCotes().get(route.getIdRoute()));
        assertEquals(67, cotes.values().stream().filter(Set.of(0)::equals).count(), "routes simples");
        assertEquals(16, cotes.values().stream().filter(Set.of(-1, 1)::equals).count(), "routes doubles");
    }

    /** Les exemples du document de choix techniques ; ils vérifient aussi que les accents sont bien lus. */
    @Test void leLieuLaVoieEtLeTicketDonnesEnExempleSontLa() {
        Lieu batimentA = donnees.getPlateau().getLieu("batiment-a");
        assertEquals("Bâtiment A", batimentA.getNom());
        assertEquals(Site.BELFORT, batimentA.getSite());
        assertEquals("Salles de cours, amphi A101, bibliothèque", batimentA.getRole());
        assertEquals(406, donnees.getPositions().get("batiment-a").getX());
        assertEquals(596, donnees.getPositions().get("batiment-a").getY());

        Route voie = routes.stream().filter(r -> r.getIdRoute() == 25).findFirst().orElseThrow();
        assertEquals("Clémenceau", voie.getDepart().getNom());
        assertEquals("Rabin", voie.getArrivee().getNom());
        assertEquals(Couleur.OPTYMO_2, voie.getCouleur());
        assertEquals(-1, donnees.getCotes().get(25));

        TicketMission ticket = donnees.getTickets().get(3);
        assertEquals(4, ticket.getIdCarte());
        assertEquals(TypeSeance.TD, ticket.getType());
        assertEquals("Clémenceau", ticket.getDepart().getNom());
        assertEquals("Bâtiment A", ticket.getArrivee().getNom());
        assertEquals("Salles de cours", ticket.getSalleDeCours());
        assertEquals(5, ticket.getPoints());
    }

    @Test void chaqueLieuEstPlaceSurLImage() {
        donnees.getPositions().forEach((id, p) ->
                assertTrue(p.getX() > 0 && p.getX() < 1978 && p.getY() > 0 && p.getY() < 1319, id + " : " + p));
    }

    private static Set<String> extremites(Route route) {
        return Set.of(route.getDepart().getId(), route.getArrivee().getId());
    }

    /** L'algorithme de Dijkstra : le nombre de cases du plus court trajet entre deux lieux. */
    private int plusCourtTrajet(Lieu depart, Lieu arrivee) {
        Map<Lieu, Integer> distances = new HashMap<>(Map.of(depart, 0));
        PriorityQueue<Lieu> aVisiter = new PriorityQueue<>((a, b) -> distances.get(a) - distances.get(b));
        aVisiter.add(depart);
        while (!aVisiter.isEmpty()) {
            Lieu lieu = aVisiter.poll();
            if (lieu == arrivee) return distances.get(lieu);
            for (Route route : routes) {
                if (!route.touche(lieu)) continue;
                Lieu voisin = route.autreExtremite(lieu);
                int distance = distances.get(lieu) + route.getLongueur();
                if (distance >= distances.getOrDefault(voisin, Integer.MAX_VALUE)) continue;
                aVisiter.remove(voisin);   // sa place dans la file change avec sa distance
                distances.put(voisin, distance);
                aVisiter.add(voisin);
            }
        }
        throw new AssertionError("aucun trajet");
    }
}
