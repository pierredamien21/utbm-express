package utbmexpress.interfacegraphique;

import java.awt.Component;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import javax.swing.JButton;
import utbmexpress.interfacegraphique.Decompte.Etape;
import utbmexpress.modele.CouleurPion;
import utbmexpress.modele.EtatVisible;
import utbmexpress.modele.EtatVisible.JoueurVisible;

/** Le dernier écran : le décompte refait un ticket après l'autre, puis le classement, où un clic sur un joueur remontre ses tickets et son réseau. */
public class EcranClassement extends EcranPlateau {
    /** Même avec beaucoup de tickets, le décompte ne dure pas plus longtemps. */
    private static final int DUREE_MAXIMALE = 30_000;
    /** Le bus du gagnant met ce temps pour aller de sa ligne au titre. */
    private static final int DUREE_ARRIVEE = 900;

    private final Decompte decompte;
    private final List<JoueurVisible> joueurs;
    private final PanneauClassement classement;
    private final PanneauTicketsReveles tickets;
    private final JButton bouton = boutonClair();
    private final Animation animation = new Animation();
    int dureeEtape;
    private int dureeArrivee;
    private boolean termine;
    /** Le joueur dont on revoit les tickets et le réseau, null s'il n'y en a pas. */
    private JoueurVisible choisi;
    private Runnable retour;

    public EcranClassement(PanneauPlateau plateau, EtatVisible fin, Decompte decompte) {
        super(plateau);
        this.decompte = decompte;
        joueurs = fin.joueurs();
        classement = new PanneauClassement(decompte);
        tickets = new PanneauTicketsReveles(!decompte.etapes.isEmpty());
        plateau.afficher(fin);
        plateau.quandChoisi(null);
        classement.quandChoisi(joueur -> choisir(joueur == choisi ? null : joueur));
        tickets.quandSurvole(ticket -> {
            if (termine) plateau.montrer(ticket);
        });
        bouton.setText("Passer le décompte");
        bouton.addActionListener(e -> {
            if (termine) retour.run();
            else passer();
        });
        for (Component c : List.of(classement, tickets, bouton, plateau)) add(c);
    }

    /** Ce que fait le bouton « Retour à l'accueil ». */
    public void quandRevenir(Runnable retour) {
        this.retour = retour;
    }

    // ------------------------------------------------------------------ le décompte

    /** Lance le décompte ; une étape dure ce temps, et 0 va tout de suite au classement. */
    public void commencer(int millisecondes) {
        dureeArrivee = Math.min(millisecondes, DUREE_ARRIVEE);
        if (decompte.etapes.isEmpty()) {
            annoncerLeClassement();
            return;
        }
        dureeEtape = Math.min(millisecondes, DUREE_MAXIMALE / decompte.etapes.size());
        classement.annoncer(List.of(), "Décompte final", "Un ticket réussi ajoute ses points, un ticket manqué les retire.");
        animation.jouer(dureeEtape, avancement -> montrer(0, 0), () -> jouer(0));   // le temps de découvrir l'écran
    }

    private void jouer(int etape) {
        if (etape == decompte.etapes.size()) annoncerLeClassement();
        else animation.jouer(dureeEtape, avancement -> montrer(etape, avancement), () -> jouer(etape + 1));
    }

    /** Les étapes qui restent ne durent plus rien. */
    private void passer() {
        dureeEtape = 0;
        animation.finir();
    }

    /** Une étape, à cet avancement de 0 à 1 : le ticket se retourne, ses points sont comptés, puis les joueurs changent de place. */
    void montrer(int etape, double avancement) {
        Etape enCours = decompte.etapes.get(etape);
        JoueurVisible joueur = enCours.joueur();
        double compte = Animation.part(avancement, .5, .72);
        classement.choisir(joueur);
        classement.placer(etape, compte, Animation.part(avancement, .72, .95));

        plateau.eclairer(joueur.couleur());
        plateau.montrer(avancement > .35 ? enCours.ticket() : null);
        Map<CouleurPion, Double> avant = totaux(etape), apres = totaux(etape + 1);
        avant.replaceAll((couleur, total) -> Animation.entre(total, apres.get(couleur), compte));
        plateau.avancerJetons(avant);

        long dejaRetournes = decompte.etapes.subList(0, etape).stream().filter(faite -> faite.joueur() == joueur && faite.ticket() != null).count();
        tickets.afficher(joueur, enCours.ticket() == null ? dejaRetournes : dejaRetournes + Animation.part(avancement, .2, .5));
    }

    private Map<CouleurPion, Double> totaux(int etapes) {
        return decompte.apres(etapes).stream().collect(Collectors.toMap(ligne -> ligne.joueur().couleur(), ligne -> (double) ligne.total()));
    }

    // ------------------------------------------------------------------ le classement

    private void annoncerLeClassement() {
        termine = true;
        bouton.setText("Retour à l'accueil");
        List<JoueurVisible> gagnants = joueurs.stream().filter(joueur -> decompte.rang(joueur) == 1).toList();
        classement.placer(decompte.etapes.size(), 1, 1);
        classement.annoncer(gagnants, noms(gagnants) + (gagnants.size() > 1 ? " gagnent la partie" : " gagne la partie"), precision(gagnants.size()));
        plateau.montrer(null);
        choisir(gagnants.get(0));
        animation.jouer(dureeArrivee, classement::arriver, () -> { });
    }

    private static String noms(List<JoueurVisible> joueurs) {
        List<String> noms = joueurs.stream().map(JoueurVisible::pseudo).toList();
        int dernier = noms.size() - 1;
        return dernier == 0 ? noms.get(0) : String.join(", ", noms.subList(0, dernier)) + " et " + noms.get(dernier);
    }

    /** Le total des gagnants et, si le suivant a autant de points, ce qui les a départagés. */
    private String precision(int gagnants) {
        if (decompte.etapes.isEmpty()) return "Les autres joueurs ont quitté la partie : il n'y a pas de décompte.";
        JoueurVisible premier = joueurs.get(0), suivant = gagnants < joueurs.size() ? joueurs.get(gagnants) : null;
        String points = "avec " + Theme.compter(premier.score(), "point");
        if (suivant == null || suivant.aQuitte() || suivant.score() < premier.score()) return points;
        return points + ", comme " + suivant.pseudo() + ", mais avec " + (premier.ticketsReussis() > suivant.ticketsReussis() ? "plus de tickets réussis" : "le plus long trajet");
    }

    /** Ses tickets et son réseau ressortent ; null : tous les réseaux se valent. */
    private void choisir(JoueurVisible joueur) {
        choisi = joueur;
        classement.choisir(joueur);
        plateau.eclairer(joueur == null ? null : joueur.couleur());
        tickets.afficher(joueur, joueur == null ? 0 : joueur.tickets().size());
    }

    // ------------------------------------------------------------------ mise en page

    @Override public void doLayout() {
        double e = echelle(), h = classement.hauteur(), y = (720 - h - 58) / 2;
        if (e <= 0) return;
        placer(classement, 28, y, PanneauClassement.LARGEUR, h, 1 / 3., .5);
        placer(bouton, 64, y + h + 14, 220, 44, 1 / 3., .5);
        bouton.setFont(Theme.GRAS.deriveFont((float) (16 * e)));
        placer(plateau, 632, 31, 620, 413.4, 2 / 3., .5);
        placer(tickets, 632 - PanneauTickets.MARGE, 462, PanneauTicketsReveles.LARGEUR_TOTALE, PanneauTicketsReveles.HAUTEUR_TOTALE, 2 / 3., .5);
    }
}
