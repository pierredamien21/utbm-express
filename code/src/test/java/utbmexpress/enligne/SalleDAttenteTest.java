package utbmexpress.enligne;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import javax.swing.JLabel;
import javax.swing.plaf.basic.BasicHTML;
import org.junit.jupiter.api.Test;
import utbmexpress.JeuSansFenetre;
import utbmexpress.interfacegraphique.EcranAccueil;
import utbmexpress.interfacegraphique.EcranAttente;

/** La salle d'attente, vue par l'hôte et par un joueur : deux jeux reliés pour de vrai, chacun manœuvré par ses boutons. */
class SalleDAttenteTest extends JeuxRelies {
    // ------------------------------------------------------------------ entrer dans la salle

    @Test void chacunVoitLesJoueursArriver() throws Exception {
        String numero = creer("3", "Pierre");
        assertEquals(List.of("Pierre (vous)", "Place libre", "Place libre"), places(hote));
        assertTrue(hote.etiquettes().contains("Adresse de l'hôte"));

        rejoindre(numero, "Jolie");
        assertEquals(List.of("Pierre", "Jolie (vous)", "Place libre"), places(joueur));
        assertTrue(joueur.etiquettes().contains(numero));
        assertFalse(joueur.etiquettes().contains("Adresse de l'hôte"), "un joueur ne connaît pas l'adresse que les autres doivent saisir");
        attendre(() -> places(hote).equals(List.of("Pierre (vous)", "Jolie", "Place libre")));
    }

    @Test void unHoteQuiNeJouePasLaisseToutesLesPlaces() throws Exception {
        faire(() -> hote.cliquer("Je joue aussi"));
        assertEquals(0, hote.champs().size());
        creer("2");
        assertEquals(List.of("Place libre", "Place libre"), places(hote));
        assertFalse(hote.boutons().contains("Héberger sans jouer"));
    }

    @Test void unHoteQuiJoueDonneSonPseudo() throws Exception {
        faire(() -> {
            hote.cliquer("3");
            hote.cliquer("Créer la salle");
        });
        assertEquals("Pseudo refusé ou manquant", hote.message());
        assertInstanceOf(EcranAccueil.class, hote.ecran);
    }

    /** Refusé, le joueur garde ce qu'il a écrit et recommence. */
    @Test void unPseudoDejaPrisSeCorrige() throws Exception {
        String numero = creer("3", "Pierre");
        demander(numero, "pierre");
        attendre(() -> joueur.message().equals("Pseudo déjà pris"));
        assertEquals(numero, joueur.champs().get(0).getText());
        rejoindre(numero, "Jolie");
    }

    /** Un pseudo vient d'un autre ordinateur : il s'affiche tel quel, sans rien mettre en forme. */
    @Test void unPseudoResteUnSimpleTexte() throws Exception {
        rejoindre(creer("3", "Pierre"), "<html><b>Jo");
        attendre(() -> places(hote).contains("<html><b>Jo"));
        assertTrue(hote.visibles(JLabel.class).allMatch(texte -> texte.getClientProperty(BasicHTML.propertyKey) == null));
    }

    @Test void uneSallePleineRefuseUnJoueurDePlus() throws Exception {
        String numero = creer("2", "Pierre");
        rejoindre(numero, "Jolie");
        joueur = ouvrir();
        demander(numero, "Koffi");
        attendre(() -> joueur.message().equals("Partie complète ou déjà démarrée"));
    }

    /** Personne ne répond : le joueur peut saisir l'adresse de l'hôte, qui vérifie lui-même le numéro. */
    @Test void unNumeroIncorrectFaitDemanderLAdresse() throws Exception {
        String numero = creer("3", "Pierre");
        demander("0000", "Jolie");
        faire(() -> joueur.ouvrirOnglet("Créer une partie"));
        assertEquals("Recherche de la salle sur le réseau…", joueur.message(), "changer d'onglet n'arrête pas la recherche");
        faire(() -> joueur.ouvrirOnglet("Rejoindre une partie"));
        attendre(() -> joueur.message().startsWith("Numéro de salle incorrect"));
        assertEquals(3, joueur.champs().size());

        faire(() -> {
            joueur.ecrire("0000", "127.0.0.1", "Jolie");
            joueur.cliquer("Rejoindre la salle");
        });
        attendre(() -> joueur.message().equals("Numéro de salle incorrect"));
        faire(() -> {
            joueur.ecrire(numero);
            joueur.cliquer("Rejoindre la salle");
        });
        attendre(() -> joueur.ecran instanceof EcranAttente);
    }

    @Test void unChampVideEstSignaleSansChercherLaSalle() throws Exception {
        demander("", "Jolie");
        assertEquals("Numéro de salle incorrect", joueur.message());
        faire(() -> {
            joueur.ecrire("4821", " ");
            joueur.cliquer("Rejoindre la salle");
        });
        assertEquals("Pseudo refusé ou manquant", joueur.message());
    }

    @Test void uneSeuleSalleParOrdinateur() throws Exception {
        creer("3", "Pierre");
        faire(() -> {
            joueur.cliquer("3");
            joueur.ecrire("Jolie");
            joueur.cliquer("Créer la salle");
        });
        assertEquals("Une salle est déjà ouverte sur cet ordinateur", joueur.message());
    }

    @Test void uneAutreFenetreEstPreteARejoindreLaSalle() throws Exception {
        creer("3", "Pierre");
        faire(() -> hote.cliquer("Ouvrir une autre fenêtre du jeu"));
        faire(() -> {
            hote.autre.champs().get(1).setText("Jolie");
            hote.autre.cliquer("Rejoindre la salle");
        });
        attendre(() -> places(hote).equals(List.of("Pierre (vous)", "Jolie", "Place libre")));
        attendre(() -> places(hote.autre).equals(List.of("Pierre", "Jolie (vous)", "Place libre")));
        faire(hote.autre.fermeture);
    }

    // ------------------------------------------------------------------ en sortir

    @Test void unJoueurQuiQuitteLaSalleLibereSaPlace() throws Exception {
        String numero = creer("3", "Pierre");
        rejoindre(numero, "Jolie");
        attendre(() -> places(hote).contains("Jolie"));
        faire(() -> joueur.cliquer("Quitter la salle"));
        assertInstanceOf(EcranAccueil.class, joueur.ecran);
        assertNull(joueur.questionPosee, "il ne fait rien perdre aux autres");
        attendre(() -> places(hote).equals(List.of("Pierre (vous)", "Place libre", "Place libre")));
        rejoindre(numero, "Jolie");   // il peut revenir
    }

    @Test void lHoteConfirmeAvantDeFermerLaSalle() throws Exception {
        rejoindre(creer("3", "Pierre"), "Jolie");
        hote.accepte = false;
        faire(() -> hote.cliquer("Fermer la salle"));
        assertNotNull(hote.questionPosee);
        assertInstanceOf(EcranAttente.class, hote.ecran);

        hote.accepte = true;
        faire(() -> hote.cliquer("Fermer la salle"));
        assertInstanceOf(EcranAccueil.class, hote.ecran);
        assertEquals("", hote.message());
        attendre(() -> joueur.ecran instanceof EcranAccueil);
        assertEquals("La liaison avec l'hôte est coupée", joueur.message());
        creer("2", "Pierre");   // l'ordinateur peut ouvrir une nouvelle salle
    }

    /** Fermer la fenêtre pose la même question que le bouton, et seulement quand d'autres y perdraient. */
    @Test void fermerLaFenetreNAvertitQueLHote() throws Exception {
        assertNull(hote.question.get());
        rejoindre(creer("3", "Pierre"), "Jolie");
        assertTrue(hote.question.get().startsWith("Fermer la salle"));
        assertNull(joueur.question.get());
    }

    /** La recherche a trouvé la salle, mais la fenêtre s'est fermée avant que ce soit affiché. */
    @Test void fermerSaFenetreEnArrivantNePrendPasDePlace() throws Exception {
        String numero = creer("2", "Pierre");
        faire(() -> {
            joueur.ouvrirOnglet("Rejoindre une partie");
            joueur.ecrire(numero, "Jolie");
            joueur.cliquer("Rejoindre la salle");
            attendreSansBouger(500);
            joueur.fermeture.run();
        });
        JeuSansFenetre ferme = joueur;
        joueur = ouvrir();
        rejoindre(numero, "Jolie");
        assertInstanceOf(EcranAccueil.class, ferme.ecran);
    }

    /** À chaque passage, la fenêtre se ferme un peu plus tard après la demande : ni liaison oubliée, ni thread qui l'attend. */
    @Test void lesPostesPartisNeLaissentRien() throws Exception {
        String numero = creer("5", "Pierre");
        for (int attente = 0; attente < 20; attente += 2) {
            demander(numero, "Jolie");
            Thread.sleep(attente);
            faire(joueur.fermeture);
            joueur = ouvrir();
        }
        rejoindre(numero, "Jolie");
        faire(() -> joueur.cliquer("Quitter la salle"));
        faire(hote.fermeture);
        attendre(() -> Thread.getAllStackTraces().keySet().stream().noneMatch(thread -> thread.getName().equals("réseau")));
    }

    @Test void lHoteQuiNeJouePlusGardeLaSalleOuverte() throws Exception {
        String numero = creer("3", "Pierre");
        rejoindre(numero, "Jolie");
        attendre(() -> places(hote).contains("Jolie"));
        faire(() -> hote.cliquer("Héberger sans jouer"));
        assertEquals(List.of("Jolie", "Place libre", "Place libre"), places(hote));
        assertFalse(hote.boutons().contains("Héberger sans jouer"));
        attendre(() -> places(joueur).equals(List.of("Jolie (vous)", "Place libre", "Place libre")));
    }

    // ------------------------------------------------------------------ outils

    private void demander(String numero, String pseudo) throws Exception {
        demander(joueur, numero, pseudo);
    }

    private void rejoindre(String numero, String pseudo) throws Exception {
        rejoindre(joueur, numero, pseudo);
    }

    /** Les places de la salle, dans l'ordre des arrivées. */
    private static List<String> places(JeuSansFenetre jeu) {
        return jeu.etiquettes().stream().filter(texte -> !texte.isEmpty() && !texte.matches("\\d.*|Numéro.*|Adresse.*")).toList();
    }

    /** L'interface est occupée : ce qui se termine pendant ce temps attend pour s'afficher. */
    private static void attendreSansBouger(int millisecondes) {
        try {
            Thread.sleep(millisecondes);
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }
}
