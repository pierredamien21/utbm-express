package utbmexpress.modele;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Ce qu'un joueur a en main, et ce qu'il peut payer avec. */
class JoueurTest {
    private static final Lieu A = new Lieu("A", "Lieu A", null, ""), B = new Lieu("B", "Lieu B", null, "");

    private final Joueur jolie = new Joueur(1, "Jolie", CouleurPion.ROUGE);

    /** Des cartes données à Jolie ; « TER PASS » donne une carte TER et un Pass. */
    private List<CarteLigne> recevoir(String couleurs) {
        List<CarteLigne> cartes = new ArrayList<>();
        for (String couleur : couleurs.split(" "))
            cartes.add(new CarteLigne(cartes.size() + 1, couleur.equals("PASS") ? null : Couleur.valueOf(couleur)));
        cartes.forEach(jolie.getMain()::ajouterCarteLigne);
        return cartes;
    }

    private static Route route(Couleur couleur, int longueur) {
        return new Route(1, A, B, couleur, longueur, false);
    }

    private static TicketMission ticket(int idCarte) {
        return new TicketMission(idCarte, A, B, TypeSeance.TD, "Salle", 5);
    }

    @ParameterizedTest(name = "route {0} de {1} cases avec {2} : {3}")
    @CsvSource({
        "TER,  2, TER TER,                      true",
        "TER,  2, TER PASS,                     true",
        "TER,  2, PASS PASS,                    true",
        "TER,  2, TER OPTYMO_1,                 false",
        "TER,  2, OPTYMO_1 OPTYMO_1,            false",
        "TER,  2, TER,                          false",
        "TER,  2, TER TER TER,                  false",
        "GRIS, 3, OPTYMO_3 OPTYMO_3 OPTYMO_3,   true",
        "GRIS, 3, PASS OPTYMO_3 OPTYMO_3,       true",
        "GRIS, 3, PASS PASS PASS,               true",
        "GRIS, 3, OPTYMO_3 OPTYMO_3 OPTYMO_1,   false",
        "GRIS, 3, OPTYMO_3 PASS OPTYMO_1,       false",
        "GRIS, 3, OPTYMO_3 OPTYMO_3,            false"
    })
    void uneRouteSePaieAvecLesBonnesCartes(Couleur couleur, int longueur, String cartes, boolean attendu) {
        assertEquals(attendu, jolie.peutPrendre(route(couleur, longueur), recevoir(cartes)));
    }

    @Test void onNePaieQuAvecSesPropresCartesEtUneSeuleFoisChacune() {
        List<CarteLigne> cartes = recevoir("TER TER");
        CarteLigne ailleurs = new CarteLigne(99, Couleur.TER);

        assertFalse(jolie.peutPrendre(route(Couleur.TER, 2), List.of(cartes.get(0), ailleurs)));
        assertFalse(jolie.peutPrendre(route(Couleur.TER, 2), List.of(cartes.get(0), cartes.get(0))));
        assertFalse(jolie.peutPrendre(route(Couleur.TER, 2), List.of(cartes.get(0), cartes.get(1), cartes.get(1))));
    }

    @Test void ilFautAssezDePions() {
        List<CarteLigne> cartes = recevoir("TER TER");
        jolie.retirerPions(26);
        assertTrue(jolie.peutPrendre(route(Couleur.TER, 2), cartes));
        jolie.retirerPions(1);
        assertEquals(1, jolie.getPions());
        assertFalse(jolie.peutPrendre(route(Couleur.TER, 2), cartes));
    }

    @Test void lesCartesSeComptentParCouleurEtLesPassAPart() {
        List<CarteLigne> cartes = recevoir("TER PASS TER OPTYMO_1");
        assertEquals(2, jolie.getMain().compterCartes(Couleur.TER));
        assertEquals(1, jolie.getMain().compterCartes(null));
        assertEquals(0, jolie.getMain().compterCartes(Couleur.THNS_1));

        jolie.getMain().retirerCartesLigne(cartes.subList(0, 2));
        assertEquals(cartes.subList(2, 4), jolie.getMain().getCartesLigne());
    }

    @Test void lesTicketsGardesEntrentDansLaMainEtLesAutresSontRendus() {
        TicketMission un = ticket(1), deux = ticket(2), trois = ticket(3);
        jolie.proposerTickets(List.of(un, deux, trois));
        assertEquals(List.of(un, deux, trois), jolie.getTicketsProposes());

        assertEquals(List.of(deux), jolie.garderTickets(List.of(un, trois)));
        assertEquals(List.of(un, trois), jolie.getMain().getTickets());
        assertTrue(jolie.getTicketsProposes().isEmpty());

        jolie.proposerTickets(List.of(deux));
        assertEquals(List.of(), jolie.garderTickets(jolie.getTicketsProposes()));
        assertEquals(List.of(un, trois, deux), jolie.getMain().getTickets());
    }

    @Test void leScorePeutBaisser() {
        jolie.ajouterPoints(4);
        jolie.ajouterPoints(-9);
        assertEquals(-5, jolie.getScore());
    }
}
