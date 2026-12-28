package utbmexpress.interfacegraphique;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import utbmexpress.donnees.ChargeurDonnees;
import utbmexpress.modele.CouleurPion;
import utbmexpress.modele.EtatPartie;
import utbmexpress.modele.EtatVisible;
import utbmexpress.modele.EtatVisible.JoueurVisible;
import utbmexpress.modele.EtatVisible.TicketVisible;
import utbmexpress.modele.Plateau;
import utbmexpress.modele.Site;
import utbmexpress.modele.TypeSeance;

/** Le décompte final refait sous les yeux des joueurs. Que son total soit celui de Partie se vérifie dans PartiesAuxClicsTest. */
class DecompteTest {
    private static final Plateau PLATEAU = new ChargeurDonnees().getPlateau();

    private final Map<Integer, CouleurPion> routesPrises = new TreeMap<>();

    /** Koffi a 10 points de route, Jolie 16 et Mafor, qui est parti, 7. */
    private Decompte partieATrois() {
        prendre(CouleurPion.ROUGE, 6);   // 15 points
        prendre(CouleurPion.ROUGE, 1);   // 1 point
        prendre(CouleurPion.BLEU, 5);    // 10 points
        prendre(CouleurPion.VERT, 4);    // 7 points
        return decompte(new JoueurVisible("Koffi", CouleurPion.BLEU, 23, 33, false, 2, true, List.of(ticket(5, true), ticket(8, true))),
                new JoueurVisible("Jolie", CouleurPion.ROUGE, 21, 13, false, 1, false, List.of(ticket(9, true), ticket(12, false))),
                new JoueurVisible("Mafor", CouleurPion.VERT, 24, 7, true, 0, false, List.of(ticket(4, true))));
    }

    @Test void chaqueScoreEstDetaille() {
        Decompte decompte = partieATrois();
        assertEquals(List.of("Koffi 10 +13 -0 +10 = 33", "Jolie 16 +9 -12 +0 = 13", "Mafor 7 +0 -0 +0 = 7"), lignes(decompte, decompte.etapes.size()));
    }

    /** Du dernier au premier, un ticket après l'autre, puis le bonus ; un joueur parti reste en bas et n'est pas compté. */
    @Test void leClassementChangeAChaqueEtape() {
        Decompte decompte = partieATrois();
        assertEquals(5, decompte.etapes.size());
        assertEquals(List.of("Jolie 16 +0 -0 +0 = 16", "Koffi 10 +0 -0 +0 = 10", "Mafor 7 +0 -0 +0 = 7"), lignes(decompte, 0));
        assertEquals(List.of("Jolie 16", "Koffi 15", "Mafor 7"), totaux(decompte, 1));
        assertEquals(List.of("Koffi 23", "Jolie 16", "Mafor 7"), totaux(decompte, 2));
        assertEquals(List.of("Jolie 25", "Koffi 23", "Mafor 7"), totaux(decompte, 3));
        assertEquals(List.of("Koffi 23", "Jolie 13", "Mafor 7"), totaux(decompte, 4));
        assertEquals(List.of("Koffi 33", "Jolie 13", "Mafor 7"), totaux(decompte, 5));
    }

    /** Pendant la pause qui suit le dernier geste, l'ordre des tours reste et les tickets sont encore secrets. */
    @Test void avantLeDecompteLaTableNeReveleRien() {
        List<JoueurVisible> tours = Stream.of(CouleurPion.VERT, CouleurPion.BLEU, CouleurPion.ROUGE).map(couleur -> new JoueurVisible(null, couleur, 0, 0, false, 0, false, List.of())).toList();
        List<JoueurVisible> table = partieATrois().tableAvant(tours).joueurs();
        assertEquals(List.of("Mafor 7", "Koffi 10", "Jolie 16"), table.stream().map(joueur -> joueur.pseudo() + " " + joueur.score()).toList());
        assertTrue(table.stream().allMatch(joueur -> joueur.tickets().isEmpty() && joueur.ticketsReussis() == 0 && !joueur.aPlusLongTrajet()));
    }

    @Test void leDernierJoueurPresentGagneSansDecompte() {
        prendre(CouleurPion.ROUGE, 2);
        prendre(CouleurPion.BLEU, 6);
        JoueurVisible[] joueurs = {new JoueurVisible("Jolie", CouleurPion.ROUGE, 26, 2, false, 0, false, List.of(ticket(9, false))),
                new JoueurVisible("Koffi", CouleurPion.BLEU, 22, 15, true, 0, false, List.of(ticket(5, true)))};
        assertEquals(List.of(), decompte(joueurs).etapes);
        assertEquals(List.of("Jolie 2", "Koffi 15"), totaux(decompte(joueurs), 0));
        assertEquals(List.of(1, 0), rangs(joueurs));
    }

    /** À points égaux, les tickets puis le trajet départagent ; quand rien ne départage, le rang est le même. */
    @Test void lesRangsNeDepartagentPasUneEgaliteParfaite() {
        assertEquals(List.of(1, 1, 3, 4, 0), rangs(new JoueurVisible("Jolie", CouleurPion.ROUGE, 28, 10, false, 1, false, List.of()),
                new JoueurVisible("Koffi", CouleurPion.BLEU, 28, 10, false, 1, false, List.of()),
                new JoueurVisible("Mafor", CouleurPion.VERT, 28, 10, false, 0, true, List.of()),
                new JoueurVisible("Pierre", CouleurPion.JAUNE, 28, 10, false, 0, false, List.of()),
                new JoueurVisible("Ruphine", CouleurPion.NOIR, 28, 10, true, 0, false, List.of())));
    }

    // ------------------------------------------------------------------ outils

    /** Donne au joueur une route libre de cette longueur. */
    private void prendre(CouleurPion joueur, int longueur) {
        routesPrises.put(PLATEAU.getRoutes().stream().filter(route -> route.getLongueur() == longueur && !routesPrises.containsKey(route.getIdRoute()))
                .findFirst().orElseThrow().getIdRoute(), joueur);
    }

    private static TicketVisible ticket(int points, boolean reussi) {
        return new TicketVisible(points, TypeSeance.TD, "Clémenceau", "Dubail", Site.BELFORT, "Salle", points, reussi);
    }

    private Decompte decompte(JoueurVisible... classement) {
        return new Decompte(new EtatVisible(null, classement.length, EtatPartie.TERMINEE, Arrays.asList(classement), null, false, routesPrises,
                List.of(), null, List.of(), List.of(), List.of()), PLATEAU);
    }

    private static List<String> lignes(Decompte decompte, int etapes) {
        return decompte.apres(etapes).stream().map(l -> l.joueur().pseudo() + " " + l.routes() + " +" + l.reussis() + " -" + l.manques() + " +" + l.trajet() + " = " + l.total()).toList();
    }

    private static List<String> totaux(Decompte decompte, int etapes) {
        return decompte.apres(etapes).stream().map(ligne -> ligne.joueur().pseudo() + " " + ligne.total()).toList();
    }

    private List<Integer> rangs(JoueurVisible... classement) {
        return Arrays.stream(classement).map(decompte(classement)::rang).toList();
    }
}
