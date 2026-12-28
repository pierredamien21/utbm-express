package utbmexpress.interfacegraphique;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import utbmexpress.donnees.ChargeurDonnees;
import utbmexpress.modele.ActionRefuseeException;
import utbmexpress.modele.ActionsJoueur;
import utbmexpress.modele.Couleur;
import utbmexpress.modele.CouleurPion;
import utbmexpress.modele.EtatPartie;
import utbmexpress.modele.EtatVisible;
import utbmexpress.modele.EtatVisible.CarteVisible;
import utbmexpress.modele.EtatVisible.JoueurVisible;
import utbmexpress.modele.PartieEnregistree;
import utbmexpress.modele.Plateau;
import utbmexpress.modele.Route;

/** Ce que l'écran raconte doit être ce que le joueur a vraiment fait. */
class DerniereActionTest {
    private static final List<String> PSEUDOS = List.of("Jolie", "Koffi", "Mafor", "Ruphine", "Pierre");
    private final Plateau plateau = new ChargeurDonnees().getPlateau();

    // ------------------------------------------------------------------ des parties entières

    /** Chaque action d'une partie jouée d'avance est connue : tous les joueurs doivent la retrouver, comme l'hôte qui ne joue pas. */
    @ParameterizedTest(name = "à {0} joueurs") @ValueSource(ints = {2, 3, 4, 5})
    void chaqueActionSeLitDansDeuxEtatsSuccessifs(int nbJoueurs) throws ActionRefuseeException {
        int cartes = 0, introuvables = 0;
        for (long graine = 1; graine <= 4; graine++) {
            List<PartieEnregistree.Etape> etapes = new PartieEnregistree(graine, "4821", PSEUDOS.subList(0, nbJoueurs)).etapes;
            for (int i = 1; i < etapes.size(); i++) {
                List<EtatVisible> avant = etapes.get(i - 1).vues(), apres = etapes.get(i).vues();
                Attendu attendu = new Attendu(PSEUDOS.get(etapes.get(i).auteur()), avant.get(0));
                etapes.get(i).action().accept(attendu);
                for (int lecteur = -1; lecteur < nbJoueurs; lecteur++) {
                    DerniereAction action = lecteur < 0 ? DerniereAction.entre(avant.get(0).sansMain(), apres.get(0).sansMain(), plateau)
                            : DerniereAction.entre(avant.get(lecteur), apres.get(lecteur), plateau);
                    assertEquals(attendu.recit, action.recit(null));
                    if (attendu.place < 0 || action.place() >= 0) assertEquals(attendu.place, action.place());
                    else introuvables++;
                    if (attendu.place >= 0) cartes++;
                }
            }
        }
        assertTrue(introuvables * 20 < cartes, introuvables + " cartes sur " + cartes + " ne se voient pas partir");
    }

    /** Le récit de l'action que l'on demande. */
    private class Attendu implements ActionsJoueur {
        private final String auteur;
        private final EtatVisible avant;
        String recit = "";
        /** D'où part la carte Ligne ; -1 si l'action n'en prend pas. */
        int place = -1;

        Attendu(String auteur, EtatVisible avant) {
            this.auteur = auteur;
            this.avant = avant;
        }

        private void prendre(int place, boolean pass) {
            this.place = place;
            if (avant.deuxiemeCarte()) recit = auteur + " a pris deux cartes Ligne.";
            else if (pass) recit = auteur + " a pris un Pass visible.";
        }

        @Override public void prendreCarteVisible(int indice) {
            prendre(indice, avant.cartesVisibles().get(indice).couleur() == null);
        }

        @Override public void prendreCarteCachee() {
            prendre(PanneauPioches.PIOCHE, false);
        }

        @Override public void prendreRoute(int idRoute, List<Integer> idCartes) {
            Route route = plateau.getRoutes().stream().filter(r -> r.getIdRoute() == idRoute).findFirst().orElseThrow();
            recit = auteur + " a pris la route " + route.getDepart().getNom() + " – " + route.getArrivee().getNom() + ".";
        }

        @Override public void validerTickets(List<Integer> idTickets) {
            recit = auteur + " a pris des tickets mission.";
        }

        @Override public void piocherTickets() { }

        @Override public void choisirTicketsDeDepart(List<Integer> idTickets) { }

        @Override public void quitter() { }
    }

    // ------------------------------------------------------------------ ce qu'une partie ordinaire montre rarement

    private static final int ROUTE = 1;
    private static final List<CarteVisible> VISIBLES = cartes(1, 2, 3, 4, 5);

    private static List<CarteVisible> cartes(int... identifiants) {
        return Arrays.stream(identifiants).mapToObj(id -> new CarteVisible(id, Couleur.TER)).toList();
    }

    /** Un moment d'une partie de Jolie, Koffi, Mafor et Ruphine ; les joueurs sont désignés par leur rang. */
    private static EtatVisible etat(EtatPartie etat, int courant, boolean deuxiemeCarte, List<CarteVisible> visibles, Map<Integer, CouleurPion> routes, Integer... partis) {
        List<JoueurVisible> joueurs = IntStream.range(0, 4).mapToObj(i -> new JoueurVisible(PSEUDOS.get(i), CouleurPion.values()[i], 20, 0, List.of(partis).contains(i), 0, false, List.of())).toList();
        return new EtatVisible("4821", 4, etat, joueurs, courant < 0 ? null : CouleurPion.values()[courant], deuxiemeCarte, routes, visibles, null, List.of(), List.of(), List.of());
    }

    private static EtatVisible tourDe(int courant, Integer... partis) {
        return etat(EtatPartie.EN_COURS, courant, false, VISIBLES, Map.of(), partis);
    }

    private static EtatVisible apresUneRoute(EtatPartie etat, int courant, Integer... partis) {
        return etat(etat, courant, false, VISIBLES, Map.of(ROUTE, CouleurPion.values()[0]), partis);
    }

    private String recit(EtatVisible avant, EtatVisible apres) {
        return DerniereAction.entre(avant, apres, plateau).recit(null).replaceAll("la route .* – [^.]*", "la route");
    }

    @Test void unJoueurQuiNePeutRienFaireEstNomme() {
        assertEquals("Jolie a pris la route. Aucune action possible pour Koffi : tour passé.", recit(tourDe(0), apresUneRoute(EtatPartie.EN_COURS, 2)));
        assertEquals("Jolie a pris la route. Aucune action possible pour Koffi, Mafor et Ruphine : tour passé.", recit(tourDe(0), apresUneRoute(EtatPartie.EN_COURS, 0)));
        assertEquals("Jolie a pris la route. Aucune action possible pour Mafor : tour passé.", recit(tourDe(0, 1), apresUneRoute(EtatPartie.EN_COURS, 3, 1)), "le tour de Koffi, qui est parti, ne se passe plus");
    }

    /** Le joueur le lit sur son propre poste. */
    @Test void leRecitSAdresseASonLecteur() {
        DerniereAction action = DerniereAction.entre(tourDe(0), apresUneRoute(EtatPartie.EN_COURS, 3), plateau);
        assertTrue(action.recit(CouleurPion.values()[0]).startsWith("Vous avez pris la route "));
        assertTrue(action.recit(CouleurPion.values()[1]).endsWith(" Aucune action possible pour vous et Mafor : tour passé."));
    }

    @Test void unDepartNEstPasUneCartePrise() {
        EtatVisible enCours = etat(EtatPartie.EN_COURS, 0, true, VISIBLES, Map.of());
        DerniereAction depart = DerniereAction.entre(enCours, tourDe(1, 0), plateau);
        assertEquals("Jolie a quitté la partie.", depart.recit(null));
        assertEquals(-1, depart.place());
        assertEquals("Mafor a quitté la partie.", recit(enCours, etat(EtatPartie.EN_COURS, 0, true, VISIBLES, Map.of(), 2)));
        assertEquals("Mafor a quitté la partie.", recit(etat(EtatPartie.MISE_EN_PLACE, -1, false, VISIBLES, Map.of()), etat(EtatPartie.MISE_EN_PLACE, -1, false, VISIBLES, Map.of(), 2)));
    }

    /** La première carte était la dernière : il n'y en a pas de deuxième à prendre. */
    @Test void uneSeuleCartePeutFinirLeTour() {
        assertEquals("Jolie a pris une carte Ligne.", recit(etat(EtatPartie.EN_COURS, 0, false, cartes(7), Map.of()), etat(EtatPartie.EN_COURS, 1, false, List.of(), Map.of())));
    }

    /** Trois Pass visibles font changer les cinq cartes : on ne sait plus laquelle a été prise, mais une a été prise. */
    @Test void quandLesCinqCartesChangentLaCartePriseResteInconnue() {
        DerniereAction action = DerniereAction.entre(tourDe(0), etat(EtatPartie.EN_COURS, 0, true, cartes(11, 12, 13, 14, 15), Map.of()), plateau);
        assertEquals(-1, action.place());
        assertEquals("", action.recit(null), "le tour continue");
        assertEquals("Jolie a pris deux cartes Ligne.", recit(etat(EtatPartie.EN_COURS, 0, true, VISIBLES, Map.of()), etat(EtatPartie.EN_COURS, 1, false, cartes(11, 12, 13, 14, 15), Map.of())));
    }

    @Test void laFinAvantLeDernierTourSExplique() {
        assertEquals("Jolie a pris la route. Plus aucun joueur ne peut agir.", recit(tourDe(0), apresUneRoute(EtatPartie.TERMINEE, -1)));
        assertEquals("Koffi a quitté la partie.", recit(tourDe(0, 2, 3), etat(EtatPartie.TERMINEE, -1, false, VISIBLES, Map.of(), 1, 2, 3)));
        assertEquals("Jolie a pris la route.", recit(etat(EtatPartie.DERNIER_TOUR, 0, false, VISIBLES, Map.of()), apresUneRoute(EtatPartie.TERMINEE, -1)));
    }
}
