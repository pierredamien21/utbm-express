package utbmexpress.interfacegraphique;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Component;
import java.awt.event.InputEvent;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import javax.swing.JButton;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import utbmexpress.donnees.ChargeurDonnees;
import utbmexpress.modele.CouleurPion;
import utbmexpress.modele.EtatPartie;
import utbmexpress.modele.EtatVisible;
import utbmexpress.modele.EtatVisible.JoueurVisible;
import utbmexpress.modele.EtatVisible.TicketVisible;
import utbmexpress.modele.Route;
import utbmexpress.modele.Site;
import utbmexpress.modele.TypeSeance;

/** Le dernier écran : le décompte refait sous les yeux des joueurs, puis le classement que l'on consulte. */
@ExtendWith(FilDAffichage.class)
class EcranClassementTest {
    private static final ChargeurDonnees DONNEES = new ChargeurDonnees();

    private final Map<Integer, CouleurPion> routesPrises = new TreeMap<>();
    private final TicketVisible dubail = ticket(1, "Clémenceau", "Dubail", 5, true), fontenelle = ticket(2, "Fontenelle", "Pérouse", 8, true),
            jacquot = ticket(3, "Jacquot", "Dubail", 9, true), donzelot = ticket(4, "Donzelot", "Clémenceau", 12, false);
    // Les points des routes : Koffi 10, Jolie 16.
    private final JoueurVisible koffi = new JoueurVisible("Koffi", CouleurPion.BLEU, 23, 33, false, 2, true, List.of(dubail, fontenelle));
    private final JoueurVisible jolie = new JoueurVisible("Jolie", CouleurPion.ROUGE, 21, 13, false, 1, false, List.of(jacquot, donzelot));
    private int retours;

    @BeforeEach void prendreDesRoutes() {
        prendre(CouleurPion.ROUGE, 6);
        prendre(CouleurPion.ROUGE, 1);
        prendre(CouleurPion.BLEU, 5);
    }

    /** Le premier ticket retourné est celui du joueur alors dernier : Koffi. */
    @Test void lesTicketsSeRetournentUnParUn() {
        EcranClassement ecran = ouvrir(1000, koffi, jolie);
        PanneauTicketsReveles tickets = composant(ecran, PanneauTicketsReveles.class);
        assertEquals("Décompte final", tableau(ecran).titre);
        assertEquals(List.of("Jolie 16", "Koffi 10"), lignes(ecran));
        assertEquals("Tickets de Koffi", tickets.titre);
        assertNull(tickets.sous(milieu(tickets.place(0))), "un ticket de dos ne se lit pas");

        ecran.montrer(0, 1);
        assertEquals(List.of("Jolie 16", "Koffi 15"), lignes(ecran));
        assertEquals(dubail, tickets.sous(milieu(tickets.place(0))));
        assertNull(tickets.sous(milieu(tickets.place(1))));

        ecran.montrer(1, 0);
        assertEquals(dubail, tickets.sous(milieu(tickets.place(0))), "il reste retourné");
        ecran.montrer(1, 1);
        assertEquals(List.of("Koffi 23", "Jolie 16"), lignes(ecran));
        ecran.montrer(2, 0);
        assertEquals("Tickets de Jolie", tickets.titre);
        assertNull(tickets.sous(milieu(tickets.place(0))));
    }

    /** Le ticket d'abord, ses deux lieux ensuite, puis ses points : le total et le jeton avancent ensemble. */
    @Test void lePlateauSuitLeDecompte() {
        EcranClassement ecran = ouvrir(1000, koffi, jolie);
        assertEquals(CouleurPion.BLEU, ecran.plateau.eclaire);
        ecran.montrer(0, .3);
        assertNull(ecran.plateau.ticket);
        ecran.montrer(0, .5);
        assertEquals(dubail, ecran.plateau.ticket);
        assertEquals(10, ecran.plateau.jetons.get(CouleurPion.BLEU));
        int[] avant = MouvementsTest.dessin(tableau(ecran));
        ecran.montrer(0, .61);
        assertEquals(12.5, ecran.plateau.jetons.get(CouleurPion.BLEU), .1);
        assertFalse(Arrays.equals(avant, MouvementsTest.dessin(tableau(ecran))));
        ecran.montrer(2, 0);
        assertEquals(CouleurPion.ROUGE, ecran.plateau.eclaire);
    }

    /** Personne n'a de route : la dernière étape est un ticket, et non le bonus. */
    @Test void aucunLieuNeResteEntoureALaFin() {
        JoueurVisible seul = new JoueurVisible("Koffi", CouleurPion.BLEU, 45, 5, false, 1, false, List.of(dubail));
        assertNull(ouvrir(0, seul, new JoueurVisible("Jolie", CouleurPion.ROUGE, 45, 0, false, 0, false, List.of())).plateau.ticket);
    }

    @Test void leDecomptePeutSePasser() {
        EcranClassement ecran = ouvrir(1000, koffi, jolie);
        cliquer(ecran, "Passer le décompte");
        assertEquals("Koffi gagne la partie", tableau(ecran).titre);
        assertEquals("avec 33 points", tableau(ecran).precision);
        assertEquals(List.of("Koffi 33", "Jolie 13"), lignes(ecran));
        assertEquals(0, retours);
        cliquer(ecran, "Retour à l'accueil");
        assertEquals(1, retours);
    }

    /** Même quand on passe le décompte, le gagnant a son arrivée : son bus quitte sa ligne et s'arrête à côté du titre. */
    @Test void leBusDuGagnantVientSArreterACoteDuTitre() {
        EcranClassement ecran = ouvrir(1000, koffi, jolie);
        cliquer(ecran, "Passer le décompte");
        PanneauClassement tableau = tableau(ecran);
        assertFalse(estACoteDuTitre(koffi, 0, tableau), "il part de sa ligne");
        tableau.arriver(1);
        assertTrue(estACoteDuTitre(koffi, 0, tableau));
        assertTrue(estACoteDuTitre(koffi, 0, tableau(ouvrir(0, koffi, jolie))), "sans mouvement, il y est déjà");
    }

    /** Rien ne les départage : chacun part de sa ligne et a sa place à côté du titre. */
    @Test void deuxGagnantsArriventCoteACote() {
        JoueurVisible mafor = new JoueurVisible("Mafor", CouleurPion.VERT, 45, 33, false, 2, true, List.of());
        PanneauClassement tableau = tableau(ouvrir(0, koffi, mafor));
        assertTrue(estACoteDuTitre(koffi, 0, tableau));
        assertTrue(estACoteDuTitre(mafor, 1, tableau));
        tableau.arriver(0);
        assertTrue(estLa(koffi, tableau, 71, tableau.place(0).getCenterY(), 22));
        assertTrue(estLa(mafor, tableau, 71, tableau.place(1).getCenterY(), 22));
    }

    private static boolean estACoteDuTitre(JoueurVisible gagnant, int rang, PanneauClassement tableau) {
        return estLa(gagnant, tableau, 65 + 70 * rang, 34, 29);
    }

    /** Vrai si l'on voit là le disque de son bus, à gauche du bus lui-même. */
    private static boolean estLa(JoueurVisible joueur, PanneauClassement tableau, double x, double y, double rayon) {
        return couleurs(tableau, (int) (x - .74 * rayon), (int) y - 2, 4, 4).boxed().toList().equals(List.of(Theme.couleur(joueur.couleur()).getRGB()));
    }

    @Test void unClicSurUnJoueurMontreSesTickets() {
        EcranClassement ecran = ouvrir(0, koffi, jolie);
        PanneauTicketsReveles tickets = composant(ecran, PanneauTicketsReveles.class);
        assertEquals("Tickets de Koffi", tickets.titre);
        cliquerSurLeJoueur(ecran, 1);
        assertEquals("Tickets de Jolie", tickets.titre);
        assertEquals(donzelot, tickets.sous(milieu(tickets.place(1))));
        assertEquals(List.of(Theme.SEVENANS, Theme.ERREUR), Stream.of(0, 1).map(i -> talon(tickets, i)).toList(), "l'un est réussi, l'autre non");
        cliquerSurLeJoueur(ecran, 1);
        assertEquals("", tickets.titre, "un second clic rend tous les réseaux visibles");
        assertNull(tickets.sous(milieu(tickets.place(0))));
    }

    /** Pendant le décompte, les cercles suivent le ticket qui se retourne, où que soit la souris. */
    @Test void survolerUnTicketEntoureSesDeuxLieux() {
        EcranClassement ecran = ouvrir(1000, koffi, jolie);
        PanneauTicketsReveles tickets = composant(ecran, PanneauTicketsReveles.class);
        ecran.montrer(1, 1);
        survoler(tickets, 0);
        assertEquals(fontenelle, ecran.plateau.ticket);
        survoler(tickets, 4);
        cliquer(ecran, "Passer le décompte");
        assertNull(ecran.plateau.ticket);
        survoler(tickets, 0);
        assertEquals(dubail, ecran.plateau.ticket);
        survoler(tickets, 4);
        assertNull(ecran.plateau.ticket);
    }

    /** Pendant le décompte, un clic interromprait le compte d'un autre joueur. */
    @Test void onNeChoisitPasUnJoueurPendantLeDecompte() {
        EcranClassement ecran = ouvrir(1000, koffi, jolie);
        cliquerSurLeJoueur(ecran, 0);
        assertEquals("Tickets de Koffi", composant(ecran, PanneauTicketsReveles.class).titre);
    }

    @Test void uneEgaliteEstExpliquee() {
        JoueurVisible troisieme = new JoueurVisible("Mafor", CouleurPion.VERT, 45, 33, false, 1, false, List.of());
        assertEquals("avec 33 points, comme Mafor, mais avec plus de tickets réussis", tableau(ouvrir(0, koffi, troisieme)).precision);
        JoueurVisible memesTickets = new JoueurVisible("Mafor", CouleurPion.VERT, 45, 33, false, 2, false, List.of());
        assertEquals("avec 33 points, comme Mafor, mais avec le plus long trajet", tableau(ouvrir(0, koffi, memesTickets)).precision);
        JoueurVisible exAequo = new JoueurVisible("Mafor", CouleurPion.VERT, 45, 33, false, 2, true, List.of());
        PanneauClassement tableau = tableau(ouvrir(0, koffi, exAequo));
        assertEquals("Koffi et Mafor gagnent la partie", tableau.titre);
        assertEquals("avec 33 points", tableau.precision);
        JoueurVisible parti = new JoueurVisible("Pierre", CouleurPion.JAUNE, 45, 33, true, 0, false, List.of());
        assertEquals("avec 33 points", tableau(ouvrir(0, koffi, exAequo, parti)).precision, "un joueur parti ne départage personne");
    }

    @Test void leDernierJoueurPresentGagneSansDecompte() {
        JoueurVisible parti = new JoueurVisible("Koffi", CouleurPion.BLEU, 23, 10, true, 0, false, List.of(dubail));
        JoueurVisible seule = new JoueurVisible("Jolie", CouleurPion.ROUGE, 21, 16, false, 0, false, List.of(donzelot));
        EcranClassement ecran = ouvrir(1000, seule, parti);
        assertFalse(estACoteDuTitre(seule, 0, tableau(ecran)), "son bus aussi part de sa ligne");
        assertEquals("Jolie gagne la partie", tableau(ecran).titre);
        assertEquals("Les autres joueurs ont quitté la partie : il n'y a pas de décompte.", tableau(ecran).precision);
        assertEquals(List.of("Jolie 16", "Koffi 10"), lignes(ecran));
        assertEquals("Tickets de Jolie, non comptés", composant(ecran, PanneauTicketsReveles.class).titre);
        Rectangle2D gagnante = tableau(ecran).place(0);
        assertEquals(1, couleurs(tableau(ecran), 305, (int) gagnante.getCenterY() - 7, 20, 5).count(), "un tiret bas, et non un 0 : ses tickets ne sont pas comptés");
        cliquerSurLeJoueur(ecran, 1);
        assertEquals("Tickets de Koffi, non comptés", composant(ecran, PanneauTicketsReveles.class).titre);
        Rectangle2D place = tableau(ecran).place(1);
        assertTrue(couleurs(tableau(ecran), (int) place.getX() + 67, (int) place.getCenterY() + 7, 50, 9).count() > 1, "« a quitté » sous son pseudo");
    }

    /** À deux, un joueur peut finir avec beaucoup de tickets : ils se resserrent, mais aucun ne sort de l'écran. */
    @Test void tousLesTicketsTiennentAlEcran() {
        List<TicketVisible> beaucoup = new ArrayList<>();
        for (int i = 0; i < 28; i++) beaucoup.add(ticket(10 + i, "Clémenceau", "Dubail", 5, true));
        EcranClassement ecran = ouvrir(1400, new JoueurVisible("Koffi", CouleurPion.BLEU, 23, 150, false, 28, false, beaucoup), jolie);
        assertEquals(1000, ecran.dureeEtape, "trente tickets en trente secondes, pas plus");
        cliquer(ecran, "Passer le décompte");
        PanneauTicketsReveles tickets = composant(ecran, PanneauTicketsReveles.class);
        for (int i = 0; i < 28; i++) {
            Rectangle2D place = tickets.versFenetre().createTransformedShape(tickets.place(i)).getBounds2D();
            assertTrue(new Rectangle2D.Double(0, 0, tickets.getWidth(), tickets.getHeight()).contains(place), "ticket " + i);
        }
    }

    // ------------------------------------------------------------------ outils

    /** La souris passe au milieu de cette place ; il peut n'y avoir aucun ticket. */
    private static void survoler(PanneauTicketsReveles tickets, int place) {
        Point2D p = tickets.versFenetre().transform(milieu(tickets.place(place)), null);
        tickets.dispatchEvent(new MouseEvent(tickets, MouseEvent.MOUSE_MOVED, 0, 0, (int) p.getX(), (int) p.getY(), 0, false));
    }

    /** La couleur du talon d'un ticket, à droite de ses points. */
    private static Color talon(PanneauTicketsReveles tickets, int i) {
        Point2D p = tickets.versFenetre().transform(new Point2D.Double(tickets.place(i).getMaxX() - 6, tickets.place(i).getCenterY()), null);
        return new Color(couleurs(tickets, (int) p.getX(), (int) p.getY(), 1, 1).findFirst().orElseThrow());
    }

    /** Les couleurs différentes de cette partie d'un panneau. */
    private static IntStream couleurs(Component panneau, int x, int y, int l, int h) {
        int[] vue = MouvementsTest.dessin(panneau);
        return IntStream.range(0, l * h).map(i -> vue[(y + i / l) * panneau.getWidth() + x + i % l]).distinct();
    }

    private void prendre(CouleurPion joueur, int longueur) {
        routesPrises.put(DONNEES.getPlateau().getRoutes().stream().filter(route -> route.getLongueur() == longueur && !routesPrises.containsKey(route.getIdRoute()))
                .mapToInt(Route::getIdRoute).findFirst().orElseThrow(), joueur);
    }

    private static TicketVisible ticket(int id, String depart, String arrivee, int points, boolean reussi) {
        return new TicketVisible(id, TypeSeance.TD, depart, arrivee, Site.BELFORT, "Salle", points, reussi);
    }

    /** L'écran juste après la partie ; une étape du décompte dure ce temps, et 0 va tout de suite au classement. */
    private EcranClassement ouvrir(int millisecondes, JoueurVisible... classement) {
        EtatVisible fin = new EtatVisible(null, classement.length, EtatPartie.TERMINEE, Arrays.asList(classement), null, false, routesPrises, List.of(), null, List.of(), List.of(), List.of());
        EcranClassement ecran = new EcranClassement(new PanneauPlateau(DONNEES.getPlateau(), DONNEES.getPositions(), DONNEES.getCotes()), fin, new Decompte(fin, DONNEES.getPlateau()));
        ecran.quandRevenir(() -> retours++);
        ecran.setSize(1280, 720);
        ecran.doLayout();
        ecran.commencer(millisecondes);
        return ecran;
    }

    private static PanneauClassement tableau(EcranClassement ecran) {
        return composant(ecran, PanneauClassement.class);
    }

    /** Les joueurs de haut en bas, avec leur total du moment. */
    static List<String> lignes(EcranClassement ecran) {
        return tableau(ecran).lignes().stream().map(ligne -> ligne.joueur().pseudo() + " " + ligne.total()).toList();
    }

    private static void cliquerSurLeJoueur(EcranClassement ecran, int rang) {
        PanneauClassement tableau = tableau(ecran);
        Point2D p = tableau.versFenetre().transform(milieu(tableau.place(rang)), null);
        for (Component c : ecran.getComponents()) {
            int x = (int) p.getX() + tableau.getX(), y = (int) p.getY() + tableau.getY();
            if (!c.getBounds().contains(x, y)) continue;
            c.dispatchEvent(new MouseEvent(c, MouseEvent.MOUSE_PRESSED, 0, InputEvent.BUTTON1_DOWN_MASK, x - c.getX(), y - c.getY(), 1, false, MouseEvent.BUTTON1));
            return;
        }
    }

    private static void cliquer(EcranClassement ecran, String bouton) {
        JButton trouve = composant(ecran, JButton.class);
        assertEquals(bouton, trouve.getText());
        trouve.doClick(0);
    }

    private static Point2D milieu(Rectangle2D place) {
        return new Point2D.Double(place.getCenterX(), place.getCenterY());
    }

    private static <T> T composant(EcranClassement ecran, Class<T> type) {
        return Arrays.stream(ecran.getComponents()).filter(type::isInstance).map(type::cast).findFirst().orElseThrow();
    }
}
