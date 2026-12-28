package utbmexpress;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import javax.swing.JPanel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import utbmexpress.donnees.ChargeurDonnees;
import utbmexpress.interfacegraphique.EcranAccueil;
import utbmexpress.interfacegraphique.EcranPartie;
import utbmexpress.modele.ActionRefuseeException;
import utbmexpress.modele.ActionsLocales;
import utbmexpress.modele.Couleur;
import utbmexpress.modele.EcouteurPartie;
import utbmexpress.modele.EtatVisible;
import utbmexpress.modele.Joueur;
import utbmexpress.modele.Partie;

/** Du premier écran à la partie, quand tous les joueurs partagent cet ordinateur. Les salles sont dans SalleDAttenteTest. */
class LanceurTest {
    private final JeuSansFenetre jeu = new JeuSansFenetre();

    @ParameterizedTest(name = "à {0} joueurs") @ValueSource(ints = {2, 3, 4, 5})
    void tousLesJoueursSInscriventSurUnSeulOrdinateur(int nbJoueurs) {
        jeu.cliquer("Un seul ordinateur");
        jeu.cliquer(String.valueOf(nbJoueurs));
        assertEquals(nbJoueurs, jeu.champs().size());
        for (int i = 0; i < nbJoueurs; i++) jeu.champs().get(i).setText(" Joueur " + (i + 1) + " ");
        jeu.cliquer("Lancer la partie");
        assertInstanceOf(EcranPartie.class, jeu.ecran);
    }

    @Test void sansNombreDeJoueursRienNEstCree() {
        assertRefus("Nombre de joueurs invalide", "Créer la salle");
        jeu.cliquer("Un seul ordinateur");
        assertRefus("Nombre de joueurs invalide", "Lancer la partie");
    }

    /** Le message rouge parle du formulaire d'avant : il ne doit pas rester sous le nouveau. */
    @ParameterizedTest(name = "{0}") @ValueSource(strings = {"Un seul ordinateur", "3", "Je joue aussi"})
    void leMessageDErreurDisparaitQuandLeFormulaireChange(String choix) {
        assertRefus("Nombre de joueurs invalide", "Créer la salle");
        jeu.cliquer(choix);
        assertEquals("", jeu.message());
        assertRefus(choix.equals("3") ? "Pseudo refusé ou manquant" : "Nombre de joueurs invalide",
                choix.equals("Un seul ordinateur") ? "Lancer la partie" : "Créer la salle");
        jeu.ouvrirOnglet("Rejoindre une partie");
        assertEquals("", jeu.message());
    }

    @Test void unPseudoManquantOuEnDoubleEstRefuse() {
        jeu.cliquer("Un seul ordinateur");
        jeu.cliquer("3");
        jeu.ecrire("Jolie", "   ", "Koffi");
        assertRefus("Pseudo refusé ou manquant", "Lancer la partie");
        jeu.ecrire("Jolie", "koffi", "Koffi");
        assertRefus("Pseudo déjà pris", "Lancer la partie");
        jeu.ecrire("Jolie", "Mafor", "Koffi");
        jeu.cliquer("Lancer la partie");
        assertInstanceOf(EcranPartie.class, jeu.ecran);
    }

    /** Écrire les pseudos à la suite : Entrée passe au suivant, et lance la partie après le dernier. */
    @Test void entreeLanceLaPartieApresLeDernierPseudo() {
        jeu.cliquer("Un seul ordinateur");
        jeu.cliquer("2");
        assertFalse(jeu.boutons().contains("Je joue aussi"), "à plusieurs ici, tout le monde joue");
        jeu.ecrire("Jolie", "Koffi");
        jeu.champs().get(0).postActionEvent();
        assertInstanceOf(EcranAccueil.class, jeu.ecran);
        jeu.champs().get(1).postActionEvent();
        assertInstanceOf(EcranPartie.class, jeu.ecran);
    }

    @Test void unPseudoTropLongEstCoupeEnLEcrivant() {
        jeu.ecrire("Maximilienne-Alexandra");
        assertEquals("Maximilienne-A", jeu.champs().get(0).getText());
    }

    /** Changer de mode ou de nombre de joueurs n'efface pas les pseudos déjà écrits. */
    @Test void lesPseudosRestentQuandLeNombreDeJoueursChange() {
        jeu.cliquer("Un seul ordinateur");
        jeu.cliquer("3");
        jeu.ecrire("Jolie", "Koffi", "Mafor");
        jeu.cliquer("2");
        jeu.cliquer("4");
        assertEquals(List.of("Jolie", "Koffi", "Mafor", ""), jeu.champs().stream().map(champ -> champ.getText()).toList());
    }

    /** Une nouvelle partie dans le même programme : les pions de la précédente n'occupent plus les routes. */
    @Test void chaquePartieCommenceSurUnPlateauVide() throws ActionRefuseeException {
        int grise = new ChargeurDonnees().getPlateau().getRoutes().stream().filter(route -> route.getCouleur() == Couleur.GRIS && route.getLongueur() == 1).findFirst().orElseThrow().getIdRoute();
        for (int i = 0; i < 2; i++) {
            Partie partie = jeu.nouvellePartie();
            partie.initialiserPartie(2);
            for (String pseudo : List.of("Jolie", "Koffi")) partie.ajouterJoueur(pseudo);
            for (Joueur joueur : partie.getJoueurs()) partie.choisirTicketsDeDepart(joueur, joueur.getTicketsProposes());
            Joueur jolie = partie.getJoueurs().get(0);
            assertEquals(Map.of(), EtatVisible.pour(jolie, partie).routesPrises());

            ActionsLocales actions = new ActionsLocales(partie, new EcouteurPartie() {
                @Override public void etatRecu(EtatVisible etat) { }
                @Override public void actionRefusee(String raison) { }
            });
            actions.commencer();
            actions.prendreRoute(grise, List.of(jolie.getMain().getCartesLigne().get(0).getIdCarte()));
            assertEquals(Map.of(grise, jolie.getCouleurPions()), EtatVisible.pour(jolie, partie).routesPrises());
        }
    }

    /** Après une partie, les mêmes joueurs peuvent recommencer sans rien réécrire. */
    @Test void uneRevancheNeDemandeQuUnClic() {
        jeu.cliquer("Un seul ordinateur");
        jeu.cliquer("2");
        jeu.ecrire("Jolie", "Koffi");
        jeu.cliquer("Lancer la partie");
        JPanel premiere = jeu.ecran;
        jeu.accueillir();
        jeu.cliquer("Lancer la partie");
        assertInstanceOf(EcranPartie.class, jeu.ecran);
        assertNotSame(premiere, jeu.ecran);
    }

    @Test void fermerLaFenetreNAvertitQuePendantUnePartie() {
        assertNull(jeu.question.get());
        jeu.cliquer("Un seul ordinateur");
        jeu.cliquer("2");
        jeu.ecrire("Jolie", "Koffi");
        assertNull(jeu.question.get());
        jeu.cliquer("Lancer la partie");
        assertTrue(jeu.question.get().startsWith("Fermer le jeu ?"), jeu.question.get());
    }

    /** Pendant que le dernier geste reste à l'écran, le classement n'est pas encore ouvert, mais plus rien ne peut se perdre. */
    @Test void fermerLaFenetreNAvertitPlusUneFoisLaPartieFinie() {
        JeuSansFenetre lent = new JeuSansFenetre(60_000);
        lent.cliquer("Un seul ordinateur");
        lent.cliquer("2");
        lent.ecrire("Jolie", "Koffi");
        lent.cliquer("Lancer la partie");
        for (String bouton : List.of("Voir ma main", "Quitter la partie", "Quitter")) lent.cliquer(bouton);
        assertInstanceOf(EcranPartie.class, lent.ecran);
        assertNull(lent.question.get());
        lent.fermeture.run();
    }

    private void assertRefus(String raison, String bouton) {
        JPanel avant = jeu.ecran;
        jeu.cliquer(bouton);
        assertSame(avant, jeu.ecran);
        assertTrue(jeu.message().startsWith(raison), jeu.message());
    }
}
