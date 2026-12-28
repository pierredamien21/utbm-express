package utbmexpress.modele;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Choisir des tickets mission en cours de partie. */
class PartieTicketsTest extends MontagePartie {
    /** Jolie et Koffi gardent leurs trois tickets de départ ; il en reste six de moins dans la pioche. */
    private void commencer(int nbTickets) throws ActionRefuseeException {
        for (int i = 0; i < nbTickets; i++) ticket("AB", 5);
        lancer("Jolie", "Koffi");
        garderTousLesTickets();
    }

    @Test void onEnGardeAuMoinsUnEtLesAutresPassentSousLaPioche() throws ActionRefuseeException {
        commencer(10);
        Joueur jolie = joueur("Jolie");
        List<TicketMission> proposes = partie.piocherTickets();
        assertEquals(3, proposes.size());
        assertEquals(proposes, jolie.getTicketsProposes());
        assertTourDe("Jolie");

        assertRefus("Garder au moins 1 ticket", () -> partie.validerTickets(List.of()));
        assertRefus("Ces tickets ne vous sont pas proposés", () -> partie.validerTickets(joueur("Koffi").getMain().getTickets()));
        partie.validerTickets(List.of(proposes.get(1)));
        assertEquals(4, jolie.getMain().getTickets().size());
        assertSame(proposes.get(1), jolie.getMain().getTickets().get(3));
        assertTourDe("Koffi");

        List<TicketMission> suivants = partie.piocherTickets();
        assertEquals(List.of(proposes.get(0), proposes.get(2)), suivants.subList(1, 3), "après celui qui restait dans la pioche");
        partie.validerTickets(suivants);
        assertEquals(6, joueur("Koffi").getMain().getTickets().size());
    }

    @Test void sIlEnResteMoinsDeTroisCeuxQuiRestentSontProposes() throws ActionRefuseeException {
        commencer(8);
        assertEquals(2, partie.piocherTickets().size());
        partie.validerTickets(joueur("Jolie").getTicketsProposes());
        assertRefus("Il ne reste aucun ticket mission", () -> partie.piocherTickets());
    }

    @Test void onChoisitSesTicketsAvantDeFaireAutreChose() throws ActionRefuseeException {
        Route ab = route("AB", 1);
        commencer(12);
        assertRefus("Aucun ticket ne vous est proposé", () -> partie.validerTickets(List.of()));

        List<CarteLigne> cartes = donner(joueur("Jolie"), Couleur.TER, 1);
        partie.piocherTickets();
        String raison = "Choisissez d'abord vos tickets mission";
        assertRefus(raison, () -> partie.prendreCarteCachee());
        assertRefus(raison, () -> partie.prendreCarteVisible(0));
        assertRefus(raison, () -> partie.prendreRoute(ab, cartes));
        assertRefus(raison, () -> partie.piocherTickets());
    }
}
