package utbmexpress.interfacegraphique;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import utbmexpress.modele.ActionRefuseeException;
import utbmexpress.modele.Couleur;
import utbmexpress.modele.EtatPartie;
import utbmexpress.modele.Joueur;
import utbmexpress.modele.Route;

/** Des parties entières jouées à la souris, au hasard : il reste toujours un geste possible, et un refus ne change rien. */
class PartiesAuxClicsTest {
    private static final List<String> PSEUDOS = List.of("Jolie", "Koffi", "Mafor", "Ruphine", "Pierre");

    private EcranAuxClics jeu;
    private Random hasard;

    @ParameterizedTest(name = "à {0} joueurs") @ValueSource(ints = {2, 3, 4, 5})
    void unePartieSeJoueJusquAuBout(int nbJoueurs) throws ActionRefuseeException {
        hasard = new Random(nbJoueurs);
        jeu = new EcranAuxClics(nbJoueurs, PSEUDOS.subList(0, nbJoueurs).toArray(String[]::new)).ouvrir(0);
        BufferedImage vue = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_RGB);
        int tours = 0;
        while (jeu.partie.getEtat() != EtatPartie.TERMINEE) {
            assertTrue(tours < 1000, "la partie ne finit pas");
            assertEquals(List.of("Voir ma main"), jeu.boutons());
            assertTrue(jeu.rienDePrive());
            jeu.cliquerBouton("Voir ma main");
            if (tours % 40 == 0) jeu.ecran.printAll(vue.createGraphics());
            jouerUnTour();
            if (tours++ % 40 == 0) jeu.ecran.printAll(vue.createGraphics());
        }
        // Le décompte refait à l'écran arrive aux scores de la partie, dans le même ordre.
        assertEquals(jeu.partie.getClassement().stream().map(joueur -> joueur.getPseudo() + " " + joueur.getScore()).toList(),
                EcranClassementTest.lignes((EcranClassement) jeu.fenetre.ecran));
    }

    private void jouerUnTour() {
        for (int essais = 0; jeu.annonce() == null && jeu.partie.getEtat() != EtatPartie.TERMINEE; essais++) {
            assertTrue(essais < 2000, () -> "aucun geste n'aboutit : " + jeu.invite());
            if (jeu.boutons().stream().anyMatch(texte -> texte.startsWith("Garder "))) garderDesTickets();
            else if (hasard.nextInt(3) > 0) essayer(() -> jeu.cliquerPioche(hasard.nextInt(6)));
            else if (hasard.nextInt(20) == 0) piocherDesTickets();
            else prendreUneRoute();
        }
    }

    /** Un geste au hasard : la partie avance, ou l'écran dit pourquoi elle n'avance pas. */
    private void essayer(Runnable geste) {
        String avant = jeu.photo();
        geste.run();
        if (!jeu.refus().isEmpty()) assertEquals(avant, jeu.photo(), jeu.refus());
    }

    private void garderDesTickets() {
        jeu.cliquerTicketPropose(hasard.nextInt(3));
        String garder = jeu.boutons().stream().filter(texte -> texte.startsWith("Garder ")).findFirst().orElseThrow();
        essayer(() -> jeu.cliquerBouton(garder));
    }

    private void piocherDesTickets() {
        essayer(() -> jeu.cliquerPioche(PanneauPioches.TICKETS));
        if (jeu.boutons().contains("Piocher des tickets")) essayer(() -> jeu.cliquerBouton("Piocher des tickets"));
    }

    private void prendreUneRoute() {
        Route route = jeu.plateau.getRoutes().get(hasard.nextInt(jeu.plateau.getRoutes().size()));
        essayer(() -> jeu.cliquerRoute(route));
        if (!jeu.boutons().contains("Annuler")) return;   // refusée
        List<Couleur> piles = new ArrayList<>(jeu.piles());
        Collections.shuffle(piles, hasard);
        for (Couleur pile : piles) jeu.cliquerPile(pile);
        Joueur joueur = jeu.partie.getJoueurCourant();
        jeu.cliquerBouton("Prendre la route");
        assertEquals("", jeu.refus());
        assertSame(joueur, route.getProprietaire());
    }
}
