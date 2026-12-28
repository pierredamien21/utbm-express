package utbmexpress.enligne;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import utbmexpress.JeuSansFenetre;
import utbmexpress.donnees.ChargeurDonnees;
import utbmexpress.interfacegraphique.EcranAccueil;
import utbmexpress.interfacegraphique.EcranClassement;
import utbmexpress.interfacegraphique.EcranPartie;
import utbmexpress.interfacegraphique.EcranSansFenetre;

/** Une partie entre plusieurs jeux reliés pour de vrai : ce que chacun voit, et ce qu'il peut faire de son poste. */
class PartieEnLigneTest extends JeuxRelies {
    /** Le jeu de Koffi, quand ils sont trois. */
    private JeuSansFenetre troisieme;
    /** Les écrans de partie : Pierre héberge, puis Jolie arrive, puis Koffi. */
    private EcranSansFenetre pierre, jolie, koffi;

    private void lancer(int nbJoueurs) throws Exception {
        String numero = creer(String.valueOf(nbJoueurs), "Pierre");
        rejoindre(joueur, numero, "Jolie");
        if (nbJoueurs == 3) {
            troisieme = ouvrir();
            rejoindre(troisieme, numero, "Koffi");
            koffi = ecranDePartie(troisieme);
        }
        pierre = ecranDePartie(hote);
        jolie = ecranDePartie(joueur);
    }

    /** La partie lancée, chacun garde deux tickets : c'est à Pierre de jouer. */
    private void commencer(int nbJoueurs) throws Exception {
        lancer(nbJoueurs);
        for (EcranSansFenetre ecran : nbJoueurs == 3 ? List.of(koffi, jolie, pierre) : List.of(jolie, pierre)) garderDeuxTickets(ecran);
        attendre(() -> pierre.invite().startsWith("À vous de jouer"));
        attendre(() -> jolie.invite().startsWith("Au tour de Pierre"));
        if (nbJoueurs == 3) attendre(() -> koffi.invite().startsWith("Au tour de Pierre"));
    }

    private static EcranSansFenetre ecranDePartie(JeuSansFenetre jeu) throws Exception {
        attendre(() -> jeu.ecran instanceof EcranPartie);
        EcranSansFenetre[] ecran = new EcranSansFenetre[1];
        faire(() -> ecran[0] = new EcranSansFenetre((EcranPartie) jeu.ecran));
        return ecran[0];
    }

    private static void garderDeuxTickets(EcranSansFenetre ecran) throws Exception {
        faire(() -> {
            ecran.cliquerTicketPropose(0);
            ecran.cliquerTicketPropose(1);
            ecran.cliquerBouton("Garder 2 tickets");
        });
    }

    private static void prendreDeuxCartes(EcranSansFenetre ecran) throws Exception {
        attendre(() -> ecran.invite().startsWith("À vous de jouer"));
        faire(ecran::cliquerCarteCachee);
        attendre(() -> ecran.invite().startsWith("Encore une carte"));
        faire(ecran::cliquerCarteCachee);
    }

    private static void quitter(EcranSansFenetre ecran) throws Exception {
        faire(() -> {
            ecran.cliquerBouton("Quitter la partie");
            ecran.cliquerBouton("Quitter");
        });
    }

    // ------------------------------------------------------------------ le début

    @Test void laPartieSOuvreSurChaqueOrdinateur() throws Exception {
        lancer(2);
        for (EcranSansFenetre ecran : List.of(pierre, jolie)) {
            assertEquals("Vos tickets mission | Gardez-en au moins deux.", ecran.invite());
            assertEquals(List.of("Pierre 0", "Jolie 0"), ecran.scores());
        }
    }

    @Test void chacunChoisitSesTicketsPuisLePremierArriveJoue() throws Exception {
        lancer(2);
        garderDeuxTickets(jolie);
        attendre(() -> jolie.invite().equals("Tickets choisis | La partie commence dès que chacun a choisi les siens."));
        garderDeuxTickets(pierre);
        attendre(() -> pierre.invite().startsWith("À vous de jouer"));
        attendre(() -> jolie.invite().startsWith("Au tour de Pierre"));
    }

    /** Une route de six cases avec les quatre cartes du départ : l'hôte refuse, et la partie continue. */
    @Test void laRaisonDUnRefusNeSAfficheQueChezSonAuteur() throws Exception {
        commencer(2);
        prendreDeuxCartes(pierre);
        attendre(() -> jolie.invite().startsWith("À vous de jouer"));
        faire(() -> jolie.cliquerRoute(new ChargeurDonnees().getPlateau().getRoutes().stream().filter(route -> route.getLongueur() == 6).findFirst().orElseThrow()));
        attendre(() -> jolie.refus().startsWith("Route refusée : il faut une carte "));
        assertEquals("", pierre.refus());
        prendreDeuxCartes(jolie);
        attendre(() -> pierre.invite().startsWith("À vous de jouer"));
    }

    // ------------------------------------------------------------------ les départs

    @Test void unJoueurQuitteMemePendantLeTourDUnAutre() throws Exception {
        commencer(3);
        quitter(jolie);
        assertInstanceOf(EcranAccueil.class, joueur.ecran);
        assertEquals("", joueur.message());
        attendre(() -> koffi.invite().contains("Jolie a quitté la partie."));
        assertTrue(pierre.invite().startsWith("À vous de jouer"));
    }

    @Test void unJoueurPeutQuitterPendantLeChoixDesTickets() throws Exception {
        lancer(3);
        quitter(jolie);
        garderDeuxTickets(pierre);
        garderDeuxTickets(koffi);
        attendre(() -> pierre.invite().startsWith("À vous de jouer"));
    }

    /** L'hôte ne joue plus, mais la partie est dans son programme : il la suit jusqu'à la fin, sans rien voir de privé. */
    @Test void lHoteQuiQuitteSuitLaPartieDesAutres() throws Exception {
        commencer(3);
        quitter(pierre);
        assertEquals("Au tour de Jolie | Pierre a quitté la partie.", pierre.annonce());
        assertEquals("Vous suivez la partie | Elle se trouve sur cet ordinateur : laissez cette fenêtre ouverte et évitez la mise en veille.", pierre.invite());
        assertTrue(pierre.rienDePrive());

        prendreDeuxCartes(jolie);
        attendre(() -> pierre.annonce().equals("Au tour de Koffi | Jolie a pris deux cartes Ligne."));
    }

    @Test void unHoteQuiNeJouePasSuitTouteLaPartie() throws Exception {
        faire(() -> hote.cliquer("Je joue aussi"));
        String numero = creer("2");
        troisieme = ouvrir();
        rejoindre(joueur, numero, "Jolie");
        rejoindre(troisieme, numero, "Koffi");
        pierre = ecranDePartie(hote);
        jolie = ecranDePartie(joueur);
        koffi = ecranDePartie(troisieme);
        assertEquals("Choix des tickets de départ", pierre.annonce());
        assertTrue(pierre.rienDePrive());
        garderDeuxTickets(koffi);
        garderDeuxTickets(jolie);
        attendre(() -> pierre.annonce().startsWith("Au tour de Jolie"));
    }

    /** La partie est dans le programme de l'hôte : elle s'arrête avec lui, et chacun apprend pourquoi. */
    @Test void fermerLaSalleArreteLaPartieDeTous() throws Exception {
        commencer(3);
        quitter(pierre);
        faire(() -> pierre.cliquerBouton("Fermer la salle"));
        assertEquals("Fermer la salle ? | La partie s'arrêtera pour tous les joueurs.", pierre.invite());
        faire(() -> pierre.cliquerBouton("Continuer à suivre"));
        assertTrue(pierre.invite().startsWith("Vous suivez la partie"));

        faire(() -> {
            pierre.cliquerBouton("Fermer la salle");
            pierre.cliquerBouton("Fermer");
        });
        assertInstanceOf(EcranAccueil.class, hote.ecran);
        for (JeuSansFenetre jeu : List.of(joueur, troisieme)) {
            attendre(() -> jeu.ecran instanceof EcranAccueil);
            assertEquals("La liaison avec l'hôte est coupée", jeu.message());
        }
        creer("2", "Pierre");   // l'ordinateur peut ouvrir une nouvelle salle
    }

    @Test void fermerSaFenetreRappelleCeQueLOnPerd() throws Exception {
        commencer(2);
        assertTrue(hote.question.get().endsWith("La partie se trouve sur cet ordinateur : elle s'arrêtera pour tous les joueurs."));
        assertEquals("Quitter la partie ?\nVos pions restent sur le plateau et vous ne pourrez pas revenir.", joueur.question.get());
    }

    /** Le dernier présent gagne ; puis les mêmes fenêtres servent à une nouvelle partie. */
    @Test void leClassementSOuvreSurChaqueOrdinateur() throws Exception {
        commencer(3);
        quitter(koffi);
        attendre(() -> jolie.invite().contains("Koffi a quitté la partie."));
        quitter(pierre);
        for (JeuSansFenetre jeu : List.of(hote, joueur)) {
            attendre(() -> jeu.ecran instanceof EcranClassement);
            assertNull(jeu.question.get(), "il n'y a plus rien à perdre");
        }
        assertFalse(troisieme.ecran instanceof EcranClassement);

        faire(() -> hote.cliquer("Retour à l'accueil"));
        faire(() -> joueur.cliquer("Retour à l'accueil"));
        lancer(2);
    }
}
