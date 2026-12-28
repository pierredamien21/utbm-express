package utbmexpress.interfacegraphique;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import javax.swing.Timer;
import utbmexpress.modele.ActionsJoueur;
import utbmexpress.modele.Couleur;
import utbmexpress.modele.CouleurPion;
import utbmexpress.modele.EcouteurPartie;
import utbmexpress.modele.EtatPartie;
import utbmexpress.modele.EtatVisible;
import utbmexpress.modele.EtatVisible.CarteVisible;
import utbmexpress.modele.EtatVisible.TicketVisible;
import utbmexpress.modele.Plateau;
import utbmexpress.modele.Route;

/**
 * Suit la partie jusqu'au classement : les gestes du joueur deviennent des actions, et chaque nouvel état est affiché.
 * Il ignore si la partie est sur ce poste ou chez l'hôte : ActionsJoueur et EcouteurPartie sont les mêmes.
 */
public class ControleurPartie implements EcouteurPartie, EcouteurEcran {
    private final EcranPartie ecran;
    private final Plateau plateau;
    private final Navigation navigation;
    /** Le temps laissé au joueur pour voir ce que son action a donné, avant de cacher sa main au suivant ou d'ouvrir le classement. */
    private final Timer pause;
    private Runnable apresPause;
    private ActionsJoueur actions;
    /** Ce que l'écran montre. */
    private EtatVisible etat;
    /** La vue du joueur suivant, quand ils sont plusieurs sur ce poste : elle attend qu'il prenne la place. */
    private EtatVisible suivant;
    /** Une action est partie et sa réponse n'est pas encore là : les clics sont ignorés. */
    private boolean enAttente;
    /** La dernière action qui se raconte ; null au début de la partie. */
    private DerniereAction derniereAction;
    /** Ce que le joueur est en train de choisir ou de confirmer, à reprendre tel quel si un autre agit entre-temps ; null s'il n'a rien commencé. */
    private Runnable geste;
    private Paiement paiement;
    private final Set<Integer> ticketsGardes = new LinkedHashSet<>();
    /** Ce que font les deux boutons en ce moment ; null quand ils sont absents. */
    private Runnable validation;
    private Runnable annulation;

    public ControleurPartie(EcranPartie ecran, Plateau plateau, int millisecondesDePause, Navigation navigation) {
        this.ecran = ecran;
        this.plateau = plateau;
        this.navigation = navigation;
        pause = new Timer(millisecondesDePause, e -> apresPause.run());
        pause.setRepeats(false);
        ecran.limiterLesMouvements(millisecondesDePause);
        ecran.ecouter(this);
    }

    /** Par où passent les actions du joueur ; à donner avant le premier geste. */
    public void agirPar(ActionsJoueur actions) {
        this.actions = actions;
    }

    /** La fenêtre se ferme : le classement ne doit plus s'y ouvrir. */
    public void arreter() {
        pause.stop();
    }

    // ------------------------------------------------------------------ ce que la partie répond

    @Override public void etatRecu(EtatVisible nouveau) {
        if (nouveau.etat() == EtatPartie.TERMINEE) {
            finir(nouveau);
        } else if (etat == null || nouveau.moi() == etat.moi() || nouveau.moi() == null) {
            afficher(nouveau);
        } else {
            suivant = nouveau;   // un autre joueur vient à ce poste
            if (etat.moi() == null) passerLaMain();
            else patienter(this::passerLaMain);
        }
    }

    private void patienter(Runnable suite) {
        apresPause = suite;
        if (pause.getInitialDelay() == 0) suite.run();
        else pause.start();
    }

    /** Le dernier geste reste un instant à l'écran, avec les scores d'avant le décompte ; puis le classement s'ouvre. */
    private void finir(EtatVisible fin) {
        Decompte decompte = new Decompte(fin, plateau);
        afficher(decompte.tableAvant(etat.joueurs()));
        patienter(() -> {
            EcranClassement classement = new EcranClassement(ecran.cederLePlateau(), fin, decompte);
            classement.quandRevenir(navigation::accueillir);
            navigation.montrer(classement, () -> null, () -> { });
            classement.commencer(pause.getInitialDelay() * 7 / 10);
        });
    }

    @Override public void actionRefusee(String raison) {
        enAttente = false;
        ecran.afficherRefus(raison);
    }

    private void afficher(EtatVisible nouveau) {
        boolean rienDeNeuf = etat != null && estUneActionDUnAutre(etat, nouveau);
        List<CarteVisible> recues = etat == null || etat.moi() != nouveau.moi() ? List.of() : nouveau.cartesRecuesDepuis(etat);
        DerniereAction action = etat == null ? null : DerniereAction.entre(etat, nouveau, plateau);
        if (action != null && action.seRaconte()) derniereAction = action;
        if (nouveau.estAttendu() && (etat == null || !etat.estAttendu())) navigation.signaler();
        etat = nouveau;
        ecran.afficher(etat, recues, action);
        if (etat.moi() == null) annoncer(etat.joueurCourant());
        if (rienDeNeuf && geste != null) {
            geste.run();
            return;
        }
        if (!rienDeNeuf) enAttente = false;
        paiement = null;
        ticketsGardes.clear();
        inviter(recues.isEmpty() ? "" : "Vous avez pris " + (recues.get(0).couleur() == null ? "un Pass." : "une carte " + Theme.nom(recues.get(0).couleur()) + "."));
    }

    /** Vrai si rien ne change pour ce joueur : ni sa main, ni les tickets qu'on lui propose, ni son tour. */
    private static boolean estUneActionDUnAutre(EtatVisible avant, EtatVisible apres) {
        return avant.moi() == apres.moi() && avant.main().equals(apres.main())
                && avant.ticketsProposes().equals(apres.ticketsProposes()) && avant.aMonTour() == apres.aMonTour();
    }

    /** À la place d'une main que cet écran ne doit pas montrer : le joueur attendu, et ce qui vient de se passer, lisible par tous. */
    private void annoncer(CouleurPion joueur) {
        ecran.annoncer(joueur, joueur == null ? "Choix des tickets de départ" : "Au tour de " + etat.joueur(joueur).pseudo(),
                recit(null) + (etat.etat() == EtatPartie.DERNIER_TOUR ? " C'est le dernier tour." : ""));
    }

    private String recit(CouleurPion lecteur) {
        return derniereAction == null ? "" : derniereAction.recit(lecteur);
    }

    /** Plus rien de privé à l'écran : le joueur suivant s'installe, puis demande à voir sa main. */
    private void passerLaMain() {
        etat = suivant.sansMain();
        ecran.afficher(etat, List.of(), null);
        annoncer(suivant.moi());
        inviter("", "", "", "Voir ma main", () -> {
            EtatVisible vue = suivant;
            suivant = null;
            afficher(vue);
        }, "", null);
    }

    // ------------------------------------------------------------------ ce que l'écran propose au joueur

    private void inviter(String titre, String sujet, String detail, String validation, Runnable siValide, String annulation, Runnable siAnnule) {
        this.validation = siValide;
        this.annulation = siAnnule;
        ecran.inviter(titre, sujet, detail, validation, annulation);
    }

    /** Une invite sans rien à confirmer : le joueur agit sur le plateau et les pioches, attend son tour, ou s'en va. */
    private void inviter(String titre, String sujet, String detail) {
        // Sur un poste partagé, celui qui vient de jouer laisse la place au suivant : lui seul peut alors partir.
        boolean peutPartir = etat.estAttendu() || etat.numeroSalle() != null;
        inviter(titre, sujet, detail, "", null, peutPartir ? "Quitter la partie" : "", peutPartir ? () -> commencer(this::proposerDeQuitter) : null);
    }

    /** Ce que le joueur peut faire maintenant, après ce qu'il vient de prendre. */
    private void inviter(String prise) {
        geste = null;
        String recit = recit(etat.moi());
        if (etat.etat() == EtatPartie.TERMINEE) {
            inviter("Partie terminée", recit, "", "", null, "", null);
        } else if (etat.moi() == null) {
            // Personne ne touche plus à cet ordinateur, et sa mise en veille arrêterait la partie des autres.
            inviter("Vous suivez la partie", "", "Elle se trouve sur cet ordinateur : laissez cette fenêtre ouverte et évitez la mise en veille.",
                    "", null, "Fermer la salle", () -> commencer(this::proposerDeFermerLaSalle));
        } else if (!etat.ticketsProposes().isEmpty()) {
            commencer(this::inviterAGarderDesTickets);
        } else if (etat.joueurCourant() == null) {
            inviter("Tickets choisis", "", "La partie commence dès que chacun a choisi les siens.");
        } else if (!etat.aMonTour()) {
            inviter("Au tour de " + etat.joueur(etat.joueurCourant()).pseudo(), prise.isEmpty() ? recit : prise, etat.etat() == EtatPartie.DERNIER_TOUR ? "C'est le dernier tour." : "");
        } else if (etat.deuxiemeCarte()) {
            inviter("Encore une carte", prise, "Prenez la deuxième, visible ou cachée.");
        } else {
            inviter(etat.etat() == EtatPartie.DERNIER_TOUR ? "Votre dernier tour" : "À vous de jouer", recit, "Prenez deux cartes Ligne, une route ou des tickets mission.");
        }
    }

    private void commencer(Runnable geste) {
        this.geste = geste;
        geste.run();
    }

    private void inviterAGarderDesTickets() {
        int gardes = ticketsGardes.size();
        ecran.cocher(ticketsGardes);
        inviter("Vos tickets mission", "", etat.etat() == EtatPartie.MISE_EN_PLACE ? "Gardez-en au moins deux." : "Gardez-en au moins un.",
                gardes == 0 ? "Garder ces tickets" : "Garder " + Theme.compter(gardes, "ticket"), this::garderLesTickets,
                "Quitter la partie", () -> commencer(this::proposerDeQuitter));
    }

    private void inviterAPayer() {
        ecran.payer(paiement);
        String cartes = Theme.compter(paiement.getRoute().getLongueur(), "carte");
        inviter("", DerniereAction.nom(paiement.getRoute()), paiement.estComplet() ? paiement.toString() : "Choisissez une pile de votre main : il faut " + cartes + ".",
                paiement.estComplet() ? "Prendre la route" : "", paiement.estComplet() ? this::prendreLaRoute : null, "Annuler", this::renoncer);
    }

    private void renoncer() {
        paiement = null;
        ecran.payer(null);
        inviter("");
    }

    private void proposerDeQuitter() {
        inviter("Quitter la partie ?", "", "Vos pions restent sur le plateau et vous ne pourrez pas revenir.",
                "Quitter", () -> envoyer(actions::quitter), "Continuer à jouer", this::renoncer);
    }

    /** L'hôte ne joue pas, ou plus : la partie des autres s'arrête s'il s'en va. */
    private void proposerDeFermerLaSalle() {
        inviter("Fermer la salle ?", "", "La partie s'arrêtera pour tous les joueurs.", "Fermer", navigation::accueillir, "Continuer à suivre", this::renoncer);
    }

    /** Des tickets tirés ne se rendent pas tous : le joueur confirme avant de les voir. */
    private void proposerDesTickets() {
        inviter("Tickets mission", "", "Vous en gardez au moins un sur trois. Manqué, un ticket retire ses points.",
                "Piocher des tickets", () -> envoyer(actions::piocherTickets), "Annuler", this::renoncer);
    }

    // ------------------------------------------------------------------ les gestes du joueur

    private void envoyer(Runnable action) {
        enAttente = true;
        action.run();
    }

    /** Pendant l'attente d'une réponse, comme pendant le tour d'un autre, aucun geste ne compte. */
    private boolean peutAgir() {
        return !enAttente && etat.estAttendu();
    }

    /** Une route impossible est demandée quand même, sans carte : la partie donne la raison du refus. */
    @Override public void routeChoisie(Route route) {
        if (!peutAgir()) return;
        Paiement essai = new Paiement(route, etat, plateau);
        if (!etat.aMonTour() || etat.deuxiemeCarte() || !essai.estPossible()) {
            envoyer(() -> actions.prendreRoute(route.getIdRoute(), List.of()));
            return;
        }
        paiement = essai;
        commencer(this::inviterAPayer);
    }

    @Override public void pileChoisie(Couleur couleur) {
        if (!peutAgir()) return;
        paiement.choisir(couleur);
        inviterAPayer();
    }

    @Override public void carteVisibleChoisie(int indice) {
        if (peutAgir()) envoyer(() -> actions.prendreCarteVisible(indice));
    }

    @Override public void carteCacheeChoisie() {
        if (peutAgir()) envoyer(actions::prendreCarteCachee);
    }

    @Override public void ticketsDemandes() {
        if (!peutAgir()) return;
        if (!etat.aMonTour() || etat.deuxiemeCarte()) {
            envoyer(actions::piocherTickets);
            return;
        }
        renoncer();
        commencer(this::proposerDesTickets);
    }

    @Override public void ticketChoisi(TicketVisible ticket) {
        if (!peutAgir()) return;
        if (!ticketsGardes.remove(ticket.idCarte())) ticketsGardes.add(ticket.idCarte());
        commencer(this::inviterAGarderDesTickets);
    }

    private void prendreLaRoute() {
        envoyer(() -> actions.prendreRoute(paiement.getRoute().getIdRoute(), paiement.idCartes()));
    }

    private void garderLesTickets() {
        List<Integer> gardes = List.copyOf(ticketsGardes);
        envoyer(() -> {
            if (etat.etat() == EtatPartie.MISE_EN_PLACE) actions.choisirTicketsDeDepart(gardes);
            else actions.validerTickets(gardes);
        });
    }

    @Override public void validationDemandee() {
        if (!enAttente && validation != null) validation.run();
    }

    @Override public void annulationDemandee() {
        if (!enAttente && annulation != null) annulation.run();
    }
}
