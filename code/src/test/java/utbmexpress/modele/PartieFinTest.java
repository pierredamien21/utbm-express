package utbmexpress.modele;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Le dernier tour, le décompte final et le classement. */
class PartieFinTest extends MontagePartie {
    /** Le joueur courant n'a presque plus de pions : la partie va jusqu'au décompte sans qu'aucune route ne soit prise. */
    private void terminer() throws ActionRefuseeException {
        partie.getJoueurCourant().retirerPions(partie.getJoueurCourant().getPions() - 2);
        while (partie.getEtat() != EtatPartie.TERMINEE) passerUnTour();
    }

    // ------------------------------------------------------------------ le dernier tour

    @Test void aDeuxPionsOuMoinsChacunJoueUneDerniereFois() throws ActionRefuseeException {
        Route ab = route("AB", 1), bc = route("BC", 1);
        lancer("Jolie", "Koffi", "Mafor");
        passerUnTour();
        joueur("Koffi").retirerPions(25);
        partie.prendreRoute(ab, donner(joueur("Koffi"), Couleur.TER, 1));   // il lui en reste 2
        assertEquals(EtatPartie.DERNIER_TOUR, partie.getEtat());

        assertTourDe("Mafor");
        joueur("Mafor").retirerPions(25);
        partie.prendreRoute(bc, donner(joueur("Mafor"), Couleur.TER, 1));   // lui aussi : le dernier tour ne recommence pas
        assertTourDe("Jolie");
        passerUnTour();
        assertTourDe("Koffi");
        assertEquals(EtatPartie.DERNIER_TOUR, partie.getEtat());
        passerUnTour();
        assertEquals(EtatPartie.TERMINEE, partie.getEtat());

        assertRefus("La partie n'est pas en cours", () -> partie.prendreCarteCachee());
    }

    @Test void aTroisPionsLaPartieContinue() throws ActionRefuseeException {
        Route ab = route("AB", 1);
        lancer("Jolie", "Koffi");
        joueur("Jolie").retirerPions(24);
        partie.prendreRoute(ab, donner(joueur("Jolie"), Couleur.TER, 1));
        assertEquals(3, joueur("Jolie").getPions());
        assertEquals(EtatPartie.EN_COURS, partie.getEtat());
    }

    // ------------------------------------------------------------------ le décompte

    @Test void unTicketReussiRapporteEtUnTicketManqueCoute() throws ActionRefuseeException {
        Route ab = route("AB", 1), bc = route("BC", 1);
        lancer("Jolie", "Koffi");
        Joueur jolie = joueur("Jolie"), koffi = joueur("Koffi");
        ab.attribuer(jolie);
        bc.attribuer(jolie);
        jolie.getMain().ajouterTicket(ticket("AC", 8));
        jolie.getMain().ajouterTicket(ticket("BA", 3));
        jolie.getMain().ajouterTicket(ticket("AD", 5));
        koffi.getMain().ajouterTicket(ticket("AC", 8));   // les routes de Jolie ne lui servent pas

        terminer();
        assertEquals(8 + 3 - 5 + 10, jolie.getScore(), "avec les 10 points du plus long trajet");
        assertEquals(2, jolie.getTicketsReussis());
        assertEquals(-8, koffi.getScore());
        assertEquals(0, koffi.getTicketsReussis());
    }

    @Test void lePlusLongTrajetRapporteDixPointsAChacunEnCasDEgalite() throws ActionRefuseeException {
        Route ab = route("AB", 2), bc = route("BC", 1), de = route("DE", 3), fg = route("FG", 2);
        lancer("Jolie", "Koffi", "Mafor");
        ab.attribuer(joueur("Jolie"));
        bc.attribuer(joueur("Jolie"));
        de.attribuer(joueur("Koffi"));
        fg.attribuer(joueur("Mafor"));

        terminer();
        assertEquals(List.of(10, 10, 0), partie.getJoueurs().stream().map(Joueur::getScore).toList());
        assertEquals(List.of(true, true, false), partie.getJoueurs().stream().map(Joueur::aPlusLongTrajet).toList());
    }

    @Test void sansAucuneRoutePersonneNALePlusLongTrajet() throws ActionRefuseeException {
        lancer("Jolie", "Koffi");
        terminer();
        for (Joueur joueur : partie.getJoueurs()) {
            assertEquals(0, joueur.getScore());
            assertFalse(joueur.aPlusLongTrajet());
        }
    }

    // ------------------------------------------------------------------ le classement

    @Test void lesEgalitesSeDepartagentParLesTicketsReussisPuisParLePlusLongTrajet() throws ActionRefuseeException {
        lancer("Jolie", "Koffi", "Mafor", "Serena");
        Joueur jolie = joueur("Jolie"), koffi = joueur("Koffi"), mafor = joueur("Mafor"), serena = joueur("Serena");
        for (Joueur joueur : List.of(jolie, mafor, serena)) {
            joueur.ajouterPoints(20);
            joueur.ajouterTicketReussi();
        }
        koffi.ajouterPoints(21);
        mafor.ajouterTicketReussi();
        serena.ajouterTicketReussi();
        serena.marquerPlusLongTrajet();
        jolie.marquerPlusLongTrajet();

        assertEquals(List.of(koffi, serena, mafor, jolie), partie.getClassement());
    }
}
