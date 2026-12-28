package utbmexpress.modele;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** La salle, le lancement et le choix des tickets de départ. */
class PartieMiseEnPlaceTest extends MontagePartie {
    private static final String[] PSEUDOS = {"Jolie", "Koffi", "Mafor", "Serena", "Pierre"};

    /** Une salle ouverte, encore vide. */
    private void ouvrir(int nbJoueurs) throws ActionRefuseeException {
        for (int i = 0; i < 30; i++) ticket("AB", 5);
        plateau = plateau();
        partie = new Partie(plateau, paquet, tickets, 1);
        partie.initialiserPartie(nbJoueurs);
        partie.genererNumeroSalle();
    }

    // ------------------------------------------------------------------ la salle

    @Test void unePartieAccueilleDeDeuxACinqJoueurs() throws ActionRefuseeException {
        partie = new Partie(plateau(), paquet, tickets, 1);
        for (int refuse : new int[]{-1, 0, 1, 6}) {
            ActionRefuseeException refus = assertThrows(ActionRefuseeException.class, () -> partie.initialiserPartie(refuse));
            assertEquals("Nombre de joueurs invalide", refus.getMessage());
        }
        for (int accepte = 2; accepte <= 5; accepte++) partie.initialiserPartie(accepte);
    }

    @Test void onEntreAvecLeNumeroDeSalle() {
        partie = new Partie(plateau(), paquet, tickets, 1);
        assertFalse(partie.verifierNumeroSalle(""));
        assertFalse(partie.verifierNumeroSalle(null));

        String numero = "";
        for (int i = 0; i < 200; i++) {
            numero = partie.genererNumeroSalle();
            assertTrue(numero.matches("[1-9][0-9]{3}"), numero);
        }
        assertTrue(partie.verifierNumeroSalle(numero));
        assertFalse(partie.verifierNumeroSalle(numero + "0"));
        assertFalse(partie.verifierNumeroSalle(null));
    }

    @Test void lePseudoEstObligatoireEtUniqueDansLaSalle() throws ActionRefuseeException {
        ouvrir(3);
        partie.ajouterJoueur(" Jolie ");
        assertEquals("Jolie", partie.getJoueurs().get(0).getPseudo());

        assertTrue(partie.verifierPseudo("Koffi"));
        for (String vide : List.of("", "   ")) {
            assertFalse(partie.verifierPseudo(vide));
            assertRefus("Pseudo refusé ou manquant", () -> partie.ajouterJoueur(vide));
        }
        for (String pris : List.of("Jolie", "jolie", "Jolie ")) {
            assertFalse(partie.verifierPseudo(pris));
            assertRefus("Pseudo déjà pris", () -> partie.ajouterJoueur(pris));
        }
    }

    @Test void unePartieCompleteNAcceptePlusPersonne() throws ActionRefuseeException {
        ouvrir(2);
        partie.ajouterJoueur("Jolie");
        partie.ajouterJoueur("Koffi");
        assertRefus("Partie complète ou déjà démarrée", () -> partie.ajouterJoueur("Mafor"));

        partie.retirerJoueur(joueur("Koffi"));
        assertRefus("Partie complète ou déjà démarrée", () -> partie.ajouterJoueur("Mafor"));
    }

    @Test void chacunASaCouleurEtUnePlaceLibereeSertAuSuivant() throws ActionRefuseeException {
        ouvrir(5);
        Joueur jolie = partie.ajouterJoueur("Jolie"), koffi = partie.ajouterJoueur("Koffi"), mafor = partie.ajouterJoueur("Mafor");
        CouleurPion libre = koffi.getCouleurPions();
        assertEquals(3, Set.of(jolie.getCouleurPions(), libre, mafor.getCouleurPions()).size());

        partie.retirerJoueur(koffi);
        assertEquals(List.of(jolie, mafor), partie.getJoueurs());
        assertTrue(partie.verifierPseudo("Koffi"));
        assertEquals(libre, partie.ajouterJoueur("Serena").getCouleurPions());
    }

    @Test void siLHotePartAvantLeLancementSonRolePasseAuPremierArrive() throws ActionRefuseeException {
        partie = new Partie(plateau(), paquet, tickets, 1);
        partie.initialiserPartie(4);
        partie.ajouterJoueur("Jolie");      // avant le numéro de salle : c'est l'hôte
        partie.genererNumeroSalle();
        partie.ajouterJoueur("Koffi");
        partie.ajouterJoueur("Mafor");

        partie.retirerHote();
        assertEquals(List.of(joueur("Koffi"), joueur("Mafor")), partie.getJoueurs());
        partie.retirerJoueur(joueur("Koffi"));      // le nouvel hôte perd la connexion : le rôle passe encore
        partie.retirerHote();
        assertTrue(partie.getJoueurs().isEmpty());
    }

    @Test void unHoteQuiNeJouePasNePrendPasDePlace() throws ActionRefuseeException {
        ouvrir(3);
        partie.ajouterJoueur("Jolie");
        partie.ajouterJoueur("Koffi");

        partie.retirerHote();
        assertEquals(2, partie.getJoueurs().size());
        partie.retirerHote();
        assertEquals(List.of(joueur("Koffi")), partie.getJoueurs());
    }

    // ------------------------------------------------------------------ le lancement

    @ParameterizedTest @ValueSource(ints = {2, 3, 4, 5})
    void laPartieSeLanceDesQueLaSalleEstComplete(int nbJoueurs) throws ActionRefuseeException {
        ouvrir(nbJoueurs);
        for (int i = 0; i < nbJoueurs; i++) {
            assertEquals(EtatPartie.CREEE, partie.getEtat());
            assertTrue(partie.getCartesVisibles().isEmpty());
            partie.ajouterJoueur(PSEUDOS[i]);
        }
        assertEquals(EtatPartie.MISE_EN_PLACE, partie.getEtat());
        assertEquals(5, partie.getCartesVisibles().size());

        Set<Carte> distribuees = new HashSet<>(partie.getCartesVisibles());
        for (Joueur joueur : partie.getJoueurs()) {
            assertEquals(28, joueur.getPions());
            assertEquals(0, joueur.getScore());
            assertEquals(4, joueur.getMain().getCartesLigne().size());
            assertEquals(3, joueur.getTicketsProposes().size());
            assertTrue(joueur.getMain().getTickets().isEmpty());
            distribuees.addAll(joueur.getMain().getCartesLigne());
            distribuees.addAll(joueur.getTicketsProposes());
        }
        assertEquals(5 + 7 * nbJoueurs, distribuees.size(), "aucune carte n'est donnée deux fois");
    }

    @Test void laPartieNeSeLancePasDeuxFois() throws ActionRefuseeException {
        ouvrir(2);
        partie.ajouterJoueur("Jolie");
        assertThrows(IllegalStateException.class, partie::demarrer);
        partie.ajouterJoueur("Koffi");
        assertThrows(IllegalStateException.class, partie::demarrer);
        assertEquals(4, joueur("Jolie").getMain().getCartesLigne().size());
    }

    // ------------------------------------------------------------------ les tickets de départ

    @Test void chacunGardeAuMoinsDeuxTicketsEnMemeTempsQueLesAutres() throws ActionRefuseeException {
        ouvrir(2);
        Joueur jolie = partie.ajouterJoueur("Jolie"), koffi = partie.ajouterJoueur("Koffi");
        List<TicketMission> proposes = List.copyOf(koffi.getTicketsProposes());

        assertRefus("Garder au moins 2 tickets", () -> partie.choisirTicketsDeDepart(koffi, List.of()));
        assertRefus("Garder au moins 2 tickets", () -> partie.choisirTicketsDeDepart(koffi, proposes.subList(0, 1)));
        assertRefus("Garder au moins 2 tickets", () -> partie.choisirTicketsDeDepart(koffi, List.of(proposes.get(0), proposes.get(0))));
        assertRefus("Ces tickets ne vous sont pas proposés", () -> partie.choisirTicketsDeDepart(koffi, jolie.getTicketsProposes()));

        partie.choisirTicketsDeDepart(koffi, proposes.subList(1, 3));
        assertEquals(proposes.subList(1, 3), koffi.getMain().getTickets());
        assertEquals(EtatPartie.MISE_EN_PLACE, partie.getEtat(), "Jolie n'a pas encore choisi");
        assertRefus("Vos tickets de départ sont déjà choisis", () -> partie.choisirTicketsDeDepart(koffi, proposes.subList(1, 3)));

        partie.choisirTicketsDeDepart(jolie, jolie.getTicketsProposes());
        assertEquals(3, jolie.getMain().getTickets().size());
        assertEquals(EtatPartie.EN_COURS, partie.getEtat());
        assertSame(jolie, partie.getJoueurCourant(), "le premier arrivé commence");
        assertRefus("Vos tickets de départ sont déjà choisis", () -> partie.choisirTicketsDeDepart(jolie, proposes));
    }

    @Test void aucuneActionAvantQueTousAientChoisi() throws ActionRefuseeException {
        ouvrir(2);
        partie.ajouterJoueur("Jolie");
        partie.ajouterJoueur("Koffi");
        String raison = "Les tickets de départ ne sont pas encore tous choisis";
        assertRefus(raison, () -> partie.prendreCarteCachee());
        assertRefus(raison, () -> partie.prendreCarteVisible(0));
        assertRefus(raison, () -> partie.prendreRoute(route("AB", 1), List.of()));
        assertRefus(raison, () -> partie.piocherTickets());
        assertRefus(raison, () -> partie.validerTickets(joueur("Jolie").getTicketsProposes()));
    }

    @Test void lesListesQueLaPartieMontreNeSeModifientPas() throws ActionRefuseeException {
        for (int i = 0; i < 6; i++) ticket("AB", 5);
        lancer("Jolie", "Koffi");
        Joueur jolie = joueur("Jolie");
        for (List<?> liste : List.of(partie.getJoueurs(), partie.getCartesVisibles(), partie.getClassement(), jolie.getTicketsProposes(),
                jolie.getMain().getCartesLigne(), jolie.getMain().getTickets(), plateau.getRoutes()))
            assertThrows(UnsupportedOperationException.class, () -> liste.remove(null));
    }
}
