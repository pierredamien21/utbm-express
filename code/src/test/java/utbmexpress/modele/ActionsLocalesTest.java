package utbmexpress.modele;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Plusieurs joueurs sur un même poste : ce que l'écran demande, et ce qu'il reçoit. */
class ActionsLocalesTest extends MontagePartie implements EcouteurPartie {
    private final List<EtatVisible> recus = new ArrayList<>();
    private final List<String> refus = new ArrayList<>();
    private ActionsLocales actions;

    @Override public void etatRecu(EtatVisible etat) {
        recus.add(etat);
    }

    @Override public void actionRefusee(String raison) {
        refus.add(raison);
    }

    private void commencer(String... pseudos) throws ActionRefuseeException {
        lancer(pseudos);
        actions = new ActionsLocales(partie, this);
        actions.commencer();
        recus.clear();
    }

    /** Les joueurs dont l'écran vient de recevoir la vue, dans l'ordre. */
    private List<CouleurPion> vues() {
        List<CouleurPion> vues = recus.stream().map(EtatVisible::moi).toList();
        recus.clear();
        return vues;
    }

    private static List<Integer> idsDe(List<? extends Carte> cartes) {
        return cartes.stream().map(Carte::getIdCarte).toList();
    }

    @Test void lEcranMontreLaTableAvantLaMainDuPremierJoueur() throws ActionRefuseeException {
        route("AB", 1);
        lancer("Jolie", "Koffi");
        new ActionsLocales(partie, this).commencer();
        assertNull(recus.get(0).moi());
        assertEquals(CouleurPion.ROUGE, recus.get(1).moi());
        assertEquals(2, recus.size());
    }

    @Test void chacunChoisitSesTicketsPuisLePremierJoue() throws ActionRefuseeException {
        route("AB", 1);
        for (int i = 0; i < 6; i++) ticket("AB", 3);
        commencer("Jolie", "Koffi");
        List<Integer> proposes = idsDe(joueur("Jolie").getTicketsProposes());
        actions.choisirTicketsDeDepart(proposes.subList(1, 3));
        assertEquals(proposes.subList(1, 3), idsDe(joueur("Jolie").getMain().getTickets()));
        assertEquals(List.of(CouleurPion.ROUGE, CouleurPion.BLEU), vues());   // elle voit ce qu'elle a gardé, puis c'est à lui

        actions.choisirTicketsDeDepart(idsDe(joueur("Koffi").getTicketsProposes()));
        assertEquals(EtatPartie.EN_COURS, recus.get(0).etat());
        assertEquals(List.of(CouleurPion.BLEU, CouleurPion.ROUGE), vues());
    }

    @Test void apresUnePremiereCarteIlEnFautUneDeuxieme() throws ActionRefuseeException {
        route("AB", 1);
        commencer("Jolie", "Koffi");
        actions.prendreCarteCachee();
        assertEquals(1, recus.size());
        assertTrue(recus.get(0).deuxiemeCarte());
        assertEquals(5, recus.get(0).main().size());
        recus.clear();

        actions.prendreCarteCachee();
        assertEquals(6, recus.get(0).main().size());   // elle voit la carte qu'elle vient de prendre
        assertEquals(CouleurPion.BLEU, recus.get(0).joueurCourant());
        assertFalse(recus.get(0).deuxiemeCarte());
        assertEquals(List.of(CouleurPion.ROUGE, CouleurPion.BLEU), vues());
    }

    @Test void uneCarteVisibleEstDesigneeParSaPlace() throws ActionRefuseeException {
        route("AB", 1);
        commencer("Jolie", "Koffi");
        CarteLigne troisieme = partie.getCartesVisibles().get(2);
        actions.prendreCarteVisible(2);
        assertTrue(joueur("Jolie").getMain().getCartesLigne().contains(troisieme));
    }

    @Test void uneRouteSePaieAvecLesCartesDesignees() throws ActionRefuseeException {
        Route ab = route("AB", Couleur.TER, 2);
        commencer("Jolie", "Koffi");
        List<CarteLigne> ter = donner(joueur("Jolie"), Couleur.TER, 3);
        actions.prendreRoute(ab.getIdRoute(), idsDe(ter.subList(1, 3)));
        assertSame(joueur("Jolie"), ab.getProprietaire());
        assertTrue(joueur("Jolie").getMain().getCartesLigne().contains(ter.get(0)));
        assertEquals(List.of(), refus);
    }

    @Test void desTicketsSePiochentPuisSeChoisissent() throws ActionRefuseeException {
        route("AB", 1);
        for (int i = 0; i < 9; i++) ticket("AB", 3);
        commencer("Jolie", "Koffi");
        garderTousLesTickets();
        actions = new ActionsLocales(partie, this);
        actions.commencer();
        recus.clear();

        actions.piocherTickets();
        assertEquals(3, recus.get(0).ticketsProposes().size());
        assertEquals(List.of(CouleurPion.ROUGE), vues());
        actions.validerTickets(List.of(joueur("Jolie").getTicketsProposes().get(2).getIdCarte()));
        assertEquals(4, joueur("Jolie").getMain().getTickets().size());
        assertEquals(List.of(CouleurPion.ROUGE, CouleurPion.BLEU), vues());
    }

    @Test void unRefusDonneSaRaisonEtNeChangeRien() throws ActionRefuseeException {
        Route ab = route("AB", Couleur.TER, 2);
        commencer("Jolie", "Koffi");
        List<CarteLigne> dAutres = donner(joueur("Koffi"), Couleur.TER, 2);
        String avant = photo(partie, plateau);

        actions.prendreRoute(ab.getIdRoute(), List.of());
        actions.prendreRoute(ab.getIdRoute(), idsDe(dAutres));   // les cartes d'un autre joueur
        actions.prendreRoute(99, List.of());
        actions.prendreCarteVisible(7);
        actions.validerTickets(List.of(1));
        assertEquals(List.of("Route refusée : il faut une carte de sa couleur ou un Pass par case",
                "Route refusée : il faut une carte de sa couleur ou un Pass par case", "Cette route n'existe pas",
                "Cette carte n'est pas visible", "Aucun ticket ne vous est proposé"), refus);
        assertEquals(List.of(), recus);
        assertEquals(avant, photo(partie, plateau));
    }

    @Test void unJoueurQuitteEtLeSuivantPrendSaPlace() throws ActionRefuseeException {
        route("AB", 1);
        commencer("Jolie", "Koffi", "Mafor");
        actions.quitter();
        assertTrue(recus.get(0).joueurs().get(0).aQuitte());
        assertEquals(List.of(CouleurPion.ROUGE, CouleurPion.BLEU), vues());

        actions.quitter();   // il ne reste que Mafor : la partie s'arrête
        assertEquals(EtatPartie.TERMINEE, recus.get(0).etat());
        assertEquals("Mafor", recus.get(0).joueurs().get(0).pseudo());
        assertEquals(List.of(CouleurPion.BLEU), vues());
    }
}
