package utbmexpress.enligne;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import utbmexpress.JeuSansFenetre;
import utbmexpress.interfacegraphique.EcranAttente;

/** Plusieurs jeux sur cet ordinateur, reliés pour de vrai, chacun manœuvré par ses boutons : celui de l'hôte, celui d'un joueur, et d'autres au besoin. */
abstract class JeuxRelies {
    private final List<JeuSansFenetre> jeux = new ArrayList<>();
    private InetSocketAddress ecouteHabituelle;
    /** Swing affiche les erreurs de son fil sans arrêter le test. */
    private volatile Throwable erreurDAffichage;
    JeuSansFenetre hote, joueur;

    @BeforeEach void ouvrirLesDeuxJeux() throws Exception {
        Thread.setDefaultUncaughtExceptionHandler((fil, erreur) -> erreurDAffichage = erreur);
        ecouteHabituelle = Hote.ecoute;
        Hote.ecoute = DeuxPostesTest.surCePoste();
        hote = ouvrir();
        joueur = ouvrir();
    }

    @AfterEach void toutFermer() throws Exception {
        for (JeuSansFenetre jeu : jeux) faire(() -> jeu.fermeture.run());
        Hote.ecoute = ecouteHabituelle;
        Thread.setDefaultUncaughtExceptionHandler(null);
        assertNull(erreurDAffichage);
    }

    /** Un jeu de plus, fermé avec les autres à la fin du test. */
    JeuSansFenetre ouvrir() throws Exception {
        faire(() -> jeux.add(new JeuSansFenetre()));
        return jeux.get(jeux.size() - 1);
    }

    /** L'hôte crée sa salle ; rend le numéro affiché. */
    String creer(String nbJoueurs, String... pseudo) throws Exception {
        faire(() -> {
            hote.cliquer(nbJoueurs);
            hote.ecrire(pseudo);
            hote.cliquer("Créer la salle");
        });
        attendre(() -> hote.ecran instanceof EcranAttente);
        return hote.etiquettes().stream().filter(texte -> texte.matches("\\d{4}")).findFirst().orElseThrow();
    }

    static void demander(JeuSansFenetre jeu, String numero, String pseudo) throws Exception {
        faire(() -> {
            jeu.ouvrirOnglet("Rejoindre une partie");
            jeu.ecrire(numero, pseudo);
            jeu.cliquer("Rejoindre la salle");
        });
    }

    /** Ce joueur entre dans la salle : il voit qui d'autre y attend ou, s'il est le dernier attendu, la partie. */
    static void rejoindre(JeuSansFenetre jeu, String numero, String pseudo) throws Exception {
        JPanel accueil = jeu.ecran;
        demander(jeu, numero, pseudo);
        attendre(() -> jeu.ecran != accueil);
    }

    static void faire(Runnable gestes) throws Exception {
        SwingUtilities.invokeAndWait(gestes);
    }

    /** Laisse les messages arriver des autres postes, cinq secondes au plus. */
    static void attendre(BooleanSupplier condition) throws Exception {
        boolean[] vrai = new boolean[1];
        for (long fin = System.currentTimeMillis() + 5000; !vrai[0] && System.currentTimeMillis() < fin; Thread.sleep(10))
            faire(() -> vrai[0] = condition.getAsBoolean());
        assertTrue(vrai[0], "rien reçu en cinq secondes");
    }
}
