package utbmexpress.modele;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** Piocher des cartes Ligne : deux cartes, les visibles remplacées, les Pass et la défausse. */
class PartieCartesLigneTest extends MontagePartie {
    private List<CarteLigne> main(String pseudo) {
        return joueur(pseudo).getMain().getCartesLigne();
    }

    /** Les places des Pass parmi les cartes visibles, ou celles des cartes de couleur. */
    private List<Integer> places(boolean pass) {
        List<CarteLigne> visibles = partie.getCartesVisibles();
        return IntStream.range(0, visibles.size()).filter(i -> visibles.get(i).estUnPass() == pass).boxed().toList();
    }

    /** Change de mélange jusqu'à ce qu'un seul Pass soit visible, et rend sa place. */
    private int lancerAvecUnPassVisible() throws ActionRefuseeException {
        do {
            assertTrue(++graine < 1000, "aucun mélange ne donne un seul Pass visible");
            lancer("Jolie", "Koffi");
        } while (places(true).size() != 1);
        return places(true).get(0);
    }

    @Test void onPrendDeuxCartesPuisLeTourPasse() throws ActionRefuseeException {
        lancer("Jolie", "Koffi");
        partie.prendreCarteCachee();
        assertEquals(5, main("Jolie").size());
        assertTourDe("Jolie");

        partie.prendreCarteCachee();
        assertEquals(6, main("Jolie").size());
        assertEquals(4, main("Koffi").size());
        assertTourDe("Koffi");
    }

    @Test void laCarteVisiblePriseEstRemplaceeAvantLaSuivante() throws ActionRefuseeException {
        paquet = paquet(8, 0);   // sans Pass, les autres cartes n'ont aucune raison de changer
        lancer("Jolie", "Koffi");
        List<CarteLigne> avant = List.copyOf(partie.getCartesVisibles());
        partie.prendreCarteVisible(2);
        List<CarteLigne> apres = List.copyOf(partie.getCartesVisibles());

        assertSame(avant.get(2), main("Jolie").get(4));
        assertEquals(5, apres.size());
        assertNotSame(avant.get(2), apres.get(2));
        for (int i : new int[]{0, 1, 3, 4}) assertSame(avant.get(i), apres.get(i), "les autres cartes gardent leur place");

        partie.prendreCarteVisible(2);
        assertSame(apres.get(2), main("Jolie").get(5));
        assertTourDe("Koffi");
    }

    @Test void unPassVisibleCompteCommeDeuxCartes() throws ActionRefuseeException {
        int place = lancerAvecUnPassVisible();
        partie.prendreCarteVisible(place);
        assertEquals(5, main("Jolie").size());
        assertTrue(main("Jolie").get(4).estUnPass());
        assertTourDe("Koffi");
    }

    @Test void unPassVisibleEstRefuseEnDeuxiemeCarte() throws ActionRefuseeException {
        int place = lancerAvecUnPassVisible();
        partie.prendreCarteCachee();
        assertRefus("Pass visible interdit en 2e carte", () -> partie.prendreCarteVisible(place));

        partie.prendreCarteCachee();   // le joueur prend une autre carte
        assertTourDe("Koffi");
    }

    @Test void unPassDeLaPiocheCompteCommeUneCarteOrdinaire() {
        paquet = paquet(0, 30);
        // Il n'y a que des Pass à poser : les cinq cartes visibles ne doivent pas changer sans fin.
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> lancer("Jolie", "Koffi"));
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> partie.prendreCarteCachee());
        assertTourDe("Jolie");
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> partie.prendreCarteCachee());
        assertTourDe("Koffi");
        assertEquals(5, partie.getCartesVisibles().size());
    }

    @Test void troisPassVisiblesFontChangerLesCinqCartes() throws ActionRefuseeException {
        paquet = paquet(4, 32);   // un Pass sur deux : le cas se présente souvent
        int changements = 0;
        for (graine = 1; graine <= 200; graine++) {
            lancer("Jolie", "Koffi");
            assertTrue(places(true).size() < 3, "dès la mise en place");

            int place = places(false).get(0);
            List<CarteLigne> autres = new ArrayList<>(partie.getCartesVisibles());
            autres.remove(place);
            partie.prendreCarteVisible(place);
            assertEquals(5, partie.getCartesVisibles().size());
            assertTrue(places(true).size() < 3, "après une carte prise");

            autres.retainAll(partie.getCartesVisibles());
            assertTrue(autres.size() == 4 || autres.isEmpty(), "une seule carte change, ou les cinq");
            if (autres.isEmpty()) changements++;
        }
        assertTrue(changements > 20, changements + " changements");
    }

    @Test void uneCarteAbsenteEstRefusee() throws ActionRefuseeException {
        lancer("Jolie", "Koffi");
        for (int place : new int[]{-1, 5}) assertRefus("Cette carte n'est pas visible", () -> partie.prendreCarteVisible(place));
    }

    @Test void apresUnePremiereCarteSeuleUneDeuxiemeCarteEstPermise() throws ActionRefuseeException {
        Route ab = route("AB", 1);
        lancer("Jolie", "Koffi");
        List<CarteLigne> cartes = donner(joueur("Jolie"), Couleur.TER, 1);
        partie.prendreCarteCachee();
        assertRefus("Prenez d'abord votre deuxième carte", () -> partie.prendreRoute(ab, cartes));
        assertRefus("Prenez d'abord votre deuxième carte", () -> partie.piocherTickets());
    }

    // ------------------------------------------------------------------ quand les cartes manquent

    @Test void quandLaPiocheEstVideLaDefausseLaRemplace() throws ActionRefuseeException {
        Route ab = route("AB", Couleur.TER, 3);
        paquet = paquet(2, 0);   // 16 cartes : 8 distribuées, 5 visibles, 3 dans la pioche
        lancer("Jolie", "Koffi");
        List<CarteLigne> jouees = donner(joueur("Jolie"), Couleur.TER, 3);
        partie.prendreRoute(ab, jouees);
        for (int i = 0; i < 3; i++) partie.prendreCarteCachee();   // Koffi deux fois, puis Jolie
        assertTourDe("Jolie");

        partie.prendreCarteCachee();
        assertTrue(jouees.contains(main("Jolie").get(5)), "elle retrouve une des cartes jouées");
    }

    @Test void lesPlacesVidesSeRemplissentDesQueLaDefausseLePermet() throws ActionRefuseeException {
        Route ab = route("AB", Couleur.TER, 3);
        route("YZ", 1);          // sans elle, personne ne pourrait agir et la partie finirait aussitôt
        paquet = paquet(1, 0);   // 8 cartes, toutes distribuées
        lancer("Jolie", "Koffi");
        assertEquals(0, partie.getCartesVisibles().size());

        partie.prendreRoute(ab, donner(joueur("Jolie"), Couleur.TER, 3));
        assertEquals(3, partie.getCartesVisibles().size());
    }

    @Test void sansAucuneCarteOnNePeutPasPiocher() throws ActionRefuseeException {
        route("AB", 1);
        paquet = paquet(1, 0);   // 8 cartes, toutes distribuées
        lancer("Jolie", "Koffi");
        assertRefus("Il ne reste aucune carte Ligne", () -> partie.prendreCarteCachee());
        assertRefus("Cette carte n'est pas visible", () -> partie.prendreCarteVisible(0));
    }

    @Test void lActionSArreteQuandAucuneDeuxiemeCarteNEstPermise() throws ActionRefuseeException {
        route("AB", 1);
        paquet = paquet(2, 0).subList(0, 9);   // 8 distribuées, 1 visible
        lancer("Jolie", "Koffi");
        partie.prendreCarteVisible(0);
        assertTourDe("Koffi");

        paquet = new ArrayList<>(paquet);
        paquet.add(new CarteLigne(99, null));
        lancerAvecUnPassVisible();             // 1 carte de couleur et 1 Pass visibles, rien d'autre
        partie.prendreCarteVisible(places(false).get(0));
        assertTourDe("Koffi");
    }
}
