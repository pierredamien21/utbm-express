package utbmexpress.modele;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import utbmexpress.donnees.ChargeurDonnees;
import utbmexpress.modele.EtatVisible.CarteVisible;
import utbmexpress.modele.EtatVisible.JoueurVisible;
import utbmexpress.modele.EtatVisible.TicketVisible;

/** Ce qu'un joueur voit de la partie, et les routes que l'écran lui dit possibles. */
class EtatVisibleTest extends MontagePartie {
    private EtatVisible vuPar(String pseudo) {
        return EtatVisible.pour(pseudo == null ? null : joueur(pseudo), partie);
    }

    private static List<Integer> idsDe(List<CarteVisible> cartes) {
        return cartes.stream().map(CarteVisible::idCarte).toList();
    }

    @Test void unJoueurVoitLaTableEtSaSeuleMain() throws ActionRefuseeException {
        Route ab = route("AB", Couleur.TER, 2);
        lancer("Jolie", "Koffi");
        TicketMission abTicket = ticket("AB", 5);
        joueur("Jolie").getMain().ajouterTicket(abTicket);
        partie.prendreRoute(ab, donner(joueur("Jolie"), Couleur.TER, 2));

        EtatVisible jolie = vuPar("Jolie"), koffi = vuPar("Koffi");
        assertTrue(partie.verifierNumeroSalle(jolie.numeroSalle()));
        assertEquals(2, jolie.nbJoueurs());
        assertEquals(EtatPartie.EN_COURS, jolie.etat());
        assertEquals(CouleurPion.BLEU, jolie.joueurCourant());
        assertEquals(List.of(new JoueurVisible("Jolie", CouleurPion.ROUGE, 26, 2, false, 0, false, List.of()),
                new JoueurVisible("Koffi", CouleurPion.BLEU, 28, 0, false, 0, false, List.of())), jolie.joueurs());
        assertEquals(Map.of(ab.getIdRoute(), CouleurPion.ROUGE), jolie.routesPrises());
        assertEquals(partie.getCartesVisibles().stream().map(Carte::getIdCarte).toList(), idsDe(jolie.cartesVisibles()));

        assertEquals(CouleurPion.ROUGE, jolie.moi());
        assertEquals(joueur("Jolie").getMain().getCartesLigne().stream().map(Carte::getIdCarte).toList(), idsDe(jolie.main()));
        assertEquals(List.of(new TicketVisible(abTicket.getIdCarte(), TypeSeance.TD, "Lieu A", "Lieu B", null, "Salle", 5, true)), jolie.tickets());
        assertEquals(joueur("Koffi").getMain().getCartesLigne().stream().map(Carte::getIdCarte).toList(), idsDe(koffi.main()));
        assertEquals(List.of(), koffi.tickets());
        assertEquals(jolie.joueurs(), koffi.joueurs());
        assertEquals(vuPar(null), jolie.sansMain());
    }

    @Test void avantLesToursIlVoitLesTicketsEntreLesquelsChoisir() throws ActionRefuseeException {
        route("AB", 1);
        for (String extremites : List.of("AB", "BA", "AB", "BA", "AB", "BA")) ticket(extremites, 3);
        lancer("Jolie", "Koffi");
        assertEquals(EtatPartie.MISE_EN_PLACE, vuPar("Jolie").etat());
        assertNull(vuPar("Jolie").joueurCourant());
        assertEquals(joueur("Jolie").getTicketsProposes().stream().map(Carte::getIdCarte).toList(),
                vuPar("Jolie").ticketsProposes().stream().map(TicketVisible::idCarte).toList());
        assertEquals(vuPar(null), vuPar("Jolie").sansMain(), "sans sa main, il ne reste que ce que tous peuvent voir");
    }

    /** Un hôte qui ne joue pas, ou les autres joueurs autour du même écran. */
    @Test void sansJoueurNiMainNiTicket() throws ActionRefuseeException {
        route("AB", 1);
        for (int i = 0; i < 6; i++) ticket("AB", 3);
        lancer("Jolie", "Koffi");
        EtatVisible table = vuPar(null);
        assertNull(table.moi());
        assertEquals(List.of(), table.main());
        assertEquals(List.of(), table.tickets());
        assertEquals(List.of(), table.ticketsProposes());
        assertEquals(vuPar("Jolie").joueurs(), table.joueurs());
        assertEquals(vuPar("Jolie").cartesVisibles(), table.cartesVisibles());
    }

    @Test void aLaFinLeClassementEtLesTicketsDeChacunSontReveles() throws ActionRefuseeException {
        Route ab = route("AB", 1), cd = route("CD", 2);
        lancer("Jolie", "Koffi");
        joueur("Jolie").getMain().ajouterTicket(ticket("AB", 9));
        joueur("Koffi").getMain().ajouterTicket(ticket("AB", 4));
        joueur("Jolie").retirerPions(25);
        partie.prendreRoute(ab, donner(joueur("Jolie"), Couleur.TER, 1));
        partie.prendreRoute(cd, donner(joueur("Koffi"), Couleur.TER, 2));
        passerUnTour();

        EtatVisible fin = vuPar("Koffi");
        assertEquals(EtatPartie.TERMINEE, fin.etat());
        assertNull(fin.joueurCourant());
        assertEquals(List.of("Jolie", "Koffi"), fin.joueurs().stream().map(JoueurVisible::pseudo).toList());
        assertEquals(List.of(true, false), fin.joueurs().stream().map(joueur -> joueur.tickets().get(0).reussi()).toList());
        assertEquals(List.of(1, 0), fin.joueurs().stream().map(JoueurVisible::ticketsReussis).toList());
    }

    // ------------------------------------------------------------------ payer une route

    @Test void lesCouleursQuiPaientUneRoute() throws ActionRefuseeException {
        Route grise = route("AB", 3), ter = route("BC", Couleur.TER, 3);
        lancer("Jolie", "Koffi");
        Joueur jolie = joueur("Jolie");
        viderLaMain(jolie);
        donner(jolie, Couleur.OPTYMO_1, 3);
        donner(jolie, Couleur.LIGNE_X, 1);
        donner(jolie, Couleur.TER, 2);
        assertEquals(List.of(Couleur.OPTYMO_1), vuPar("Jolie").couleursPour(grise, plateau));
        assertEquals(List.of(), vuPar("Jolie").couleursPour(ter, plateau));

        donner(jolie, null, 1);
        assertEquals(List.of(Couleur.OPTYMO_1, Couleur.TER), vuPar("Jolie").couleursPour(grise, plateau));
        assertEquals(List.of(Couleur.TER), vuPar("Jolie").couleursPour(ter, plateau));

        donner(jolie, null, 2);   // trois Pass suffisent à eux seuls : null
        assertEquals(Arrays.asList(Couleur.OPTYMO_1, Couleur.LIGNE_X, Couleur.TER, null), vuPar("Jolie").couleursPour(grise, plateau));
        jolie.retirerPions(26);
        assertEquals(List.of(), vuPar("Jolie").couleursPour(grise, plateau));
    }

    @Test void unHoteQuiNeJouePasNePrendAucuneRoute() throws ActionRefuseeException {
        Route ab = route("AB", 1);
        lancer("Jolie", "Koffi");
        assertEquals(List.of(), vuPar(null).couleursPour(ab, plateau));
    }

    /** L'écran estompe une route quand couleursPour ne donne rien : Partie doit alors la refuser, et accepter toutes les autres. */
    @ParameterizedTest(name = "à {0} joueurs") @ValueSource(ints = {2, 3, 4, 5})
    void lEcranEtLaPartieSontDAccordSurLesRoutesPossibles(int nbJoueurs) throws ActionRefuseeException {
        int prises = 0, refusees = 0;
        for (long graine = 1; graine <= 2; graine++) {
            Random hasard = new Random(graine);
            ChargeurDonnees donnees = new ChargeurDonnees();
            plateau = donnees.getPlateau();
            partie = new Partie(plateau, donnees.getCartesLigne(), donnees.getTickets(), graine);
            partie.initialiserPartie(nbJoueurs);
            for (int i = 1; i <= nbJoueurs; i++) partie.ajouterJoueur("Joueur " + i);
            garderTousLesTickets();
            while (partie.getEtat() != EtatPartie.TERMINEE) {
                Joueur joueur = partie.getJoueurCourant();
                EtatVisible etat = EtatVisible.pour(joueur, partie);
                List<Route> possibles = plateau.getRoutes().stream().filter(route -> !etat.couleursPour(route, plateau).isEmpty()).toList();
                for (Route route : plateau.getRoutes()) {
                    if (possibles.contains(route)) continue;
                    assertThrows(ActionRefuseeException.class, () -> partie.prendreRoute(route, JoueurAutomatique.paiement(joueur, route)));
                    refusees++;
                }
                if (possibles.isEmpty() || hasard.nextInt(3) == 0) {
                    prendreDesCartes(joueur);
                    continue;
                }
                Route route = possibles.get(hasard.nextInt(possibles.size()));
                partie.prendreRoute(route, JoueurAutomatique.paiement(joueur, route));   // un refus ferait échouer le test
                assertTrue(route.getProprietaire() == joueur);
                prises++;
            }
        }
        assertTrue(prises > 20 && refusees > 1000, prises + " prises, " + refusees + " refusées");
    }

    private void prendreDesCartes(Joueur joueur) throws ActionRefuseeException {
        for (int i = 0; i < 2 && partie.getJoueurCourant() == joueur && partie.getEtat() != EtatPartie.TERMINEE; i++) {
            try {
                partie.prendreCarteCachee();
            } catch (ActionRefuseeException piocheVide) {
                partie.validerTickets(partie.piocherTickets());
                return;
            }
        }
    }
}
