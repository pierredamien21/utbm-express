package utbmexpress.donnees;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import java.awt.geom.Point2D;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import utbmexpress.modele.CarteLigne;
import utbmexpress.modele.Couleur;
import utbmexpress.modele.Graphe;
import utbmexpress.modele.Lieu;
import utbmexpress.modele.Plateau;
import utbmexpress.modele.Route;
import utbmexpress.modele.Site;
import utbmexpress.modele.TicketMission;
import utbmexpress.modele.TypeSeance;

/**
 * Lit les fichiers JSON du jeu et crée le plateau, les tickets mission et les cartes Ligne d'une partie.
 * Les positions et les côtés ne concernent que l'écran : ils sont donnés à part, et le modèle les ignore.
 */
public class ChargeurDonnees {
    private record DonneesLieu(String id, String nom, Site site, String role, double x, double y) { }

    private record DonneesRoute(int idRoute, String depart, String arrivee, Couleur couleur, int longueur,
                                boolean aPied, int cote) { }

    private record DonneesTicket(int idCarte, TypeSeance type, String depart, String arrivee, String salleDeCours,
                                 int points) { }

    private record DonneesCartes(int parCouleur, int pass) { }

    private final Plateau plateau;
    private final List<TicketMission> tickets = new ArrayList<>();
    private final List<CarteLigne> cartesLigne = new ArrayList<>();
    private final Map<String, Point2D> positions = new HashMap<>();
    private final Map<Integer, Integer> cotes = new HashMap<>();

    public ChargeurDonnees() {
        List<Lieu> lieux = new ArrayList<>();
        for (DonneesLieu d : lire("lieux.json", DonneesLieu[].class)) {
            lieux.add(new Lieu(d.id, d.nom, d.site, d.role));
            positions.put(d.id, new Point2D.Double(d.x, d.y));
        }
        Graphe parIdentifiant = new Graphe(lieux, List.of());

        List<Route> routes = new ArrayList<>();
        for (DonneesRoute d : lire("routes.json", DonneesRoute[].class)) {
            routes.add(new Route(d.idRoute, parIdentifiant.getLieu(d.depart), parIdentifiant.getLieu(d.arrivee), d.couleur, d.longueur, d.aPied));
            cotes.put(d.idRoute, d.cote);
        }
        plateau = new Plateau(lieux, routes);

        for (DonneesTicket d : lire("tickets.json", DonneesTicket[].class))
            tickets.add(new TicketMission(d.idCarte, plateau.getLieu(d.depart), plateau.getLieu(d.arrivee), d.type, d.salleDeCours, d.points));

        DonneesCartes nombres = lire("cartes.json", DonneesCartes.class);
        for (Couleur couleur : Couleur.values())
            if (couleur.estUneLigne()) ajouterCartes(couleur, nombres.parCouleur);
        ajouterCartes(null, nombres.pass);
    }

    public Plateau getPlateau() {
        return plateau;
    }

    public List<TicketMission> getTickets() {
        return Collections.unmodifiableList(tickets);
    }

    public List<CarteLigne> getCartesLigne() {
        return Collections.unmodifiableList(cartesLigne);
    }

    /** La position de chaque lieu, par identifiant, en pixels de l'image du plateau. */
    public Map<String, Point2D> getPositions() {
        return Collections.unmodifiableMap(positions);
    }

    /** Le côté de chaque voie, par identifiant de route : -1 ou 1 pour une route double, sinon 0. */
    public Map<Integer, Integer> getCotes() {
        return Collections.unmodifiableMap(cotes);
    }

    private void ajouterCartes(Couleur couleur, int nombre) {
        for (int i = 0; i < nombre; i++) cartesLigne.add(new CarteLigne(cartesLigne.size() + 1, couleur));
    }

    private static <T> T lire(String fichier, Class<T> type) {
        try (Reader lecteur = new InputStreamReader(ChargeurDonnees.class.getResourceAsStream(fichier), StandardCharsets.UTF_8)) {
            return new Gson().fromJson(lecteur, type);
        } catch (IOException | JsonParseException e) {
            throw new IllegalStateException("Fichier illisible dans le .jar : " + fichier, e);
        }
    }
}
