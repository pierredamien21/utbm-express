package utbmexpress.modele;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Les départs et les joueurs bloqués, que le livret de règles ne prévoit pas et que le rapport a tranchés. */
class PartieCasParticuliersTest extends MontagePartie {

    // ------------------------------------------------------------------ les départs

    @Test void unJoueurPartiNeJouePlusMaisGardeSesRoutesEtSesPoints() throws ActionRefuseeException {
        Route ab = route("AB", 4);
        lancer("Jolie", "Koffi", "Mafor");
        Joueur jolie = joueur("Jolie");
        partie.prendreRoute(ab, donner(jolie, Couleur.TER, 4));
        partie.retirerJoueur(jolie);
        assertTrue(jolie.aQuitte());
        assertSame(jolie, ab.getProprietaire());
        assertEquals(7, jolie.getScore());

        assertTourDe("Koffi");
        passerUnTour();
        passerUnTour();
        assertTourDe("Koffi");
        List<CarteLigne> cartes = donner(joueur("Koffi"), Couleur.TER, 4);
        assertRefus("Route refusée : elle est déjà prise", () -> partie.prendreRoute(ab, cartes));
    }

    @Test void siLeJoueurCourantPartLeSuivantCommenceUnTourEntier() throws ActionRefuseeException {
        lancer("Jolie", "Koffi", "Mafor");
        partie.prendreCarteCachee();
        partie.retirerJoueur(joueur("Jolie"));
        assertTourDe("Koffi");
        partie.prendreCarteCachee();
        assertTourDe("Koffi");
        partie.prendreCarteCachee();
        assertTourDe("Mafor");
    }

    @Test void lesTicketsProposesAUnJoueurQuiPartRetournentSousLaPioche() throws ActionRefuseeException {
        for (int i = 0; i < 12; i++) ticket("AB", 5);
        lancer("Jolie", "Koffi", "Mafor");
        garderTousLesTickets();
        List<TicketMission> proposes = partie.piocherTickets();   // les trois derniers
        partie.retirerJoueur(joueur("Jolie"));
        assertTourDe("Koffi");
        assertEquals(proposes, partie.piocherTickets());
    }

    @Test void unDepartPendantLeChoixDesTicketsNeBloquePasLesAutres() throws ActionRefuseeException {
        for (int i = 0; i < 9; i++) ticket("AB", 5);
        lancer("Jolie", "Koffi", "Mafor");
        for (String pseudo : List.of("Koffi", "Mafor")) partie.choisirTicketsDeDepart(joueur(pseudo), joueur(pseudo).getTicketsProposes());
        assertEquals(EtatPartie.MISE_EN_PLACE, partie.getEtat());

        partie.retirerJoueur(joueur("Jolie"));
        assertEquals(EtatPartie.EN_COURS, partie.getEtat());
        assertTourDe("Koffi");
        assertEquals(3, partie.piocherTickets().size(), "ceux que Jolie n'a pas choisis");
    }

    @Test void leDernierJoueurRestantGagneSansDecompte() throws ActionRefuseeException {
        lancer("Jolie", "Koffi", "Mafor");
        Joueur koffi = joueur("Koffi");
        joueur("Jolie").ajouterPoints(30);
        koffi.getMain().ajouterTicket(ticket("AB", 8));
        partie.retirerJoueur(joueur("Jolie"));
        assertEquals(EtatPartie.EN_COURS, partie.getEtat());

        partie.retirerJoueur(joueur("Mafor"));
        assertEquals(EtatPartie.TERMINEE, partie.getEtat());
        assertEquals(0, koffi.getScore(), "son ticket manqué n'est pas compté");
        assertSame(koffi, partie.getClassement().get(0));
    }

    @Test void unJoueurPartiGardeSesPointsMaisNePeutPlusGagner() throws ActionRefuseeException {
        Route ab = route("AB", 6), bc = route("BC", 1);
        lancer("Jolie", "Koffi", "Mafor");
        Joueur jolie = joueur("Jolie"), koffi = joueur("Koffi"), mafor = joueur("Mafor");
        ab.attribuer(jolie);
        bc.attribuer(mafor);
        jolie.ajouterPoints(50);
        jolie.getMain().ajouterTicket(ticket("AC", 8));
        partie.retirerJoueur(jolie);

        koffi.retirerPions(26);
        while (partie.getEtat() != EtatPartie.TERMINEE) passerUnTour();
        assertEquals(List.of(mafor, koffi, jolie), partie.getClassement());
        assertEquals(50, jolie.getScore(), "ni ses tickets, ni son trajet ne sont comptés");
        assertEquals(10, mafor.getScore(), "le plus long trajet des joueurs encore là");
    }

    /** Jolie déclenche le dernier tour ; l'un des quatre joueurs part pendant le tour d'un autre, ou pendant le sien. */
    @ParameterizedTest(name = "{0} part pendant le tour de {1}")
    @CsvSource({
        "Serena, Koffi, Koffi Mafor Jolie",
        "Koffi,  Mafor, Koffi Mafor Serena Jolie",
        "Jolie,  Koffi, Koffi Mafor Serena",
        "Mafor,  Mafor, Koffi Mafor Serena Jolie",
        "Jolie,  Jolie, Koffi Mafor Serena Jolie"
    })
    void unDepartNEnleveLeDernierTourDePersonneDAutre(String partant, String pendant, String attendus) throws ActionRefuseeException {
        lancer("Jolie", "Koffi", "Mafor", "Serena");
        joueur("Jolie").retirerPions(26);
        passerUnTour();
        assertEquals(EtatPartie.DERNIER_TOUR, partie.getEtat());

        List<String> tours = new ArrayList<>();
        while (partie.getEtat() == EtatPartie.DERNIER_TOUR) {
            String courant = partie.getJoueurCourant().getPseudo();
            tours.add(courant);
            assertTrue(tours.size() < 10, "le dernier tour ne finit pas : " + tours);
            if (courant.equals(pendant)) partie.retirerJoueur(joueur(partant));
            if (!courant.equals(partant) || !courant.equals(pendant)) passerUnTour();
        }
        assertEquals(Arrays.asList(attendus.split(" ")), tours);
    }

    @Test void unDepartAvantLeDernierTourNEnPrivePersonne() throws ActionRefuseeException {
        lancer("Jolie", "Koffi", "Mafor");
        partie.retirerJoueur(joueur("Koffi"));
        joueur("Jolie").retirerPions(26);
        passerUnTour();
        assertTourDe("Mafor");
        passerUnTour();
        assertTourDe("Jolie");
        assertEquals(EtatPartie.DERNIER_TOUR, partie.getEtat());
        passerUnTour();
        assertEquals(EtatPartie.TERMINEE, partie.getEtat());
    }

    @Test void unDepartApresLaFinNeChangeRien() throws ActionRefuseeException {
        lancer("Jolie", "Koffi");
        partie.retirerJoueur(joueur("Koffi"));
        String fin = photo(partie, plateau);
        partie.retirerJoueur(joueur("Jolie"));
        partie.retirerJoueur(joueur("Koffi"));
        partie.retirerHote();
        assertEquals(fin, photo(partie, plateau));
    }

    // ------------------------------------------------------------------ les joueurs bloqués

    @Test void onPeutAgirTantQuIlResteUneRoutePayable() throws ActionRefuseeException {
        Route depart = route("YZ", 1), ter = route("AB", Couleur.TER, 2);
        paquet = paquet(1, 0);   // 8 cartes, toutes distribuées : ni pioche, ni ticket
        lancer("Jolie", "Koffi");
        Joueur jolie = joueur("Jolie");
        viderLaMain(jolie);
        assertFalse(partie.peutAgir(jolie), "sans carte");

        donner(jolie, Couleur.OPTYMO_1, 2);
        assertTrue(partie.peutAgir(jolie), "une carte paie la route grise");
        depart.attribuer(joueur("Koffi"));
        assertFalse(partie.peutAgir(jolie), "deux cartes d'une autre ligne ne paient pas la route TER");
        donner(jolie, Couleur.TER, 1);
        assertFalse(partie.peutAgir(jolie), "il manque une carte pour la route TER");
        donner(jolie, null, 1);
        assertTrue(partie.peutAgir(jolie), "un Pass la remplace");
        jolie.retirerPions(27);
        assertFalse(partie.peutAgir(jolie), "il faut deux pions");
        ter.attribuer(jolie);
        assertFalse(partie.peutAgir(joueur("Koffi")), "plus aucune route libre");
    }

    @Test void onNePeutPasAgirAvecLaSecondeVoieDeSaPropreRoute() throws ActionRefuseeException {
        Route voie1 = route("AB", 1);
        route("BA", 1);
        paquet = paquet(2, 0);   // 16 cartes, toutes distribuées
        lancer("Jolie", "Koffi", "Mafor", "Serena");
        voie1.attribuer(joueur("Jolie"));
        assertFalse(partie.peutAgir(joueur("Jolie")));
        assertTrue(partie.peutAgir(joueur("Koffi")));
    }

    @Test void onPeutAgirTantQuIlResteUneCarteOuUnTicket() throws ActionRefuseeException {
        paquet = paquet(2, 0).subList(0, 9);   // 8 distribuées, 1 visible
        lancer("Jolie", "Koffi");
        viderLaMain(joueur("Jolie"));
        assertTrue(partie.peutAgir(joueur("Jolie")));

        paquet = paquet.subList(0, 8);
        for (int i = 0; i < 7; i++) ticket("AB", 5);
        lancer("Jolie", "Koffi");
        garderTousLesTickets();
        assertTrue(partie.peutAgir(joueur("Jolie")), "il reste un ticket");
    }

    @Test void unJoueurQuiNePeutRienFairePasseSonTour() throws ActionRefuseeException {
        route("AB", 1);
        paquet = paquet(2, 0).subList(0, 13);   // 12 distribuées, 1 visible
        lancer("Jolie", "Koffi", "Mafor");
        viderLaMain(joueur("Koffi"));
        partie.prendreCarteVisible(0);
        assertTourDe("Mafor");
        assertEquals(EtatPartie.EN_COURS, partie.getEtat());
    }

    @Test void siPersonneNePeutAgirLaPartieSeTermineParLeDecompte() throws ActionRefuseeException {
        paquet = paquet(2, 0).subList(0, 9);
        lancer("Jolie", "Koffi");
        joueur("Jolie").getMain().ajouterTicket(ticket("AB", 8));
        partie.prendreCarteVisible(0);
        assertEquals(EtatPartie.TERMINEE, partie.getEtat());
        assertEquals(-8, joueur("Jolie").getScore());
        assertEquals(List.of(joueur("Koffi"), joueur("Jolie")), partie.getClassement());
    }
}
