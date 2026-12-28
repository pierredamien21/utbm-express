package utbmexpress.modele;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;

/** Une partie : ses joueurs, ses pioches, l'ordre des tours et toutes les règles. */
public class Partie {
    public static final int JOUEURS_MIN = 2;
    public static final int JOUEURS_MAX = 5;
    public static final int CARTES_DEPART = 4;
    public static final int CARTES_VISIBLES = 5;
    public static final int SEUIL_PASS_VISIBLES = 3;
    public static final int TICKETS_PROPOSES = 3;
    public static final int TICKETS_MIN_DEPART = 2;
    public static final int TICKETS_MIN_EN_JEU = 1;
    public static final int SEUIL_DERNIER_TOUR = 2;
    public static final int BONUS_PLUS_LONG_CHEMIN = 10;

    private final Plateau plateau;
    private final Pioche<CarteLigne> piocheLignes;
    private final Pioche<TicketMission> piocheTickets;
    /** Dans l'ordre d'arrivée dans la salle, qui est aussi celui des tours. */
    private final List<Joueur> joueurs = new ArrayList<>();
    private final List<CarteLigne> visibles = new ArrayList<>();
    private Joueur hote;
    private String numeroSalle;
    private int nbJoueurs;
    private EtatPartie etat = EtatPartie.CREEE;
    private int indexJoueurCourant;
    private int cartesLignePiochees;
    private int toursRestants;

    /** La graine fixe tous les mélanges : la même graine redonne la même partie. */
    public Partie(Plateau plateau, List<CarteLigne> cartesLigne, List<TicketMission> ticketsMission, long graine) {
        Random hasard = new Random(graine);
        this.plateau = plateau;
        this.piocheLignes = new Pioche<>(cartesLigne, hasard);
        this.piocheTickets = new Pioche<>(ticketsMission, hasard);
    }

    // ------------------------------------------------------------------ la salle

    public void initialiserPartie(int nbJoueurs) throws ActionRefuseeException {
        if (nbJoueurs < JOUEURS_MIN || nbJoueurs > JOUEURS_MAX) throw new ActionRefuseeException("Nombre de joueurs invalide");
        this.nbJoueurs = nbJoueurs;
    }

    /** Quatre chiffres, tirés sans la graine : connaître le numéro n'apprend rien sur les cartes. */
    public String genererNumeroSalle() {
        numeroSalle = String.valueOf(1000 + new Random().nextInt(9000));
        return numeroSalle;
    }

    public boolean verifierNumeroSalle(String numeroSalle) {
        return this.numeroSalle != null && this.numeroSalle.equals(numeroSalle);
    }

    /** Vrai si ce pseudo peut entrer dans la salle : il n'est ni vide, ni déjà pris, même avec d'autres majuscules. */
    public boolean verifierPseudo(String pseudo) {
        return !pseudo.isBlank() && joueurs.stream().noneMatch(joueur -> joueur.getPseudo().equalsIgnoreCase(pseudo.strip()));
    }

    /** Le joueur reçoit une couleur libre. Dès que la salle est complète, la partie se lance seule. */
    public Joueur ajouterJoueur(String pseudo) throws ActionRefuseeException {
        if (pseudo.isBlank()) throw new ActionRefuseeException("Pseudo refusé ou manquant");
        if (!verifierPseudo(pseudo)) throw new ActionRefuseeException("Pseudo déjà pris");
        if (etat != EtatPartie.CREEE || joueurs.size() == nbJoueurs) throw new ActionRefuseeException("Partie complète ou déjà démarrée");

        List<CouleurPion> couleurs = new ArrayList<>(List.of(CouleurPion.values()));
        joueurs.forEach(joueur -> couleurs.remove(joueur.getCouleurPions()));
        Joueur joueur = new Joueur(couleurs.get(0).ordinal() + 1, pseudo.strip(), couleurs.get(0));
        joueurs.add(joueur);
        if (numeroSalle == null) hote = joueur;   // sans numéro de salle, personne d'autre ne peut encore entrer
        if (joueurs.size() == nbJoueurs) demarrer();
        return joueur;
    }

    /** Avant le lancement, sa place est libérée ; après, il est marqué comme parti et son tour est sauté. */
    public void retirerJoueur(Joueur joueur) {
        if (etat == EtatPartie.CREEE) {
            joueurs.remove(joueur);
            if (joueur == hote) transmettreRoleHote();
        } else if (etat != EtatPartie.TERMINEE) {
            joueur.quitter();
            joueur.garderTickets(List.of()).forEach(piocheTickets::remettreDessous);
            if (joueursPresents().size() == 1) etat = EtatPartie.TERMINEE;   // le dernier gagne, sans décompte
            else if (etat == EtatPartie.MISE_EN_PLACE) commencerSiTousOntChoisi();
            else if (joueur == getJoueurCourant()) passerAuJoueurSuivant();
        }
    }

    public void retirerHote() {
        if (hote != null) retirerJoueur(hote);
        else if (etat == EtatPartie.CREEE) transmettreRoleHote();
    }

    /** Distribue les cartes et propose à chacun ses tickets de départ. Appelée par ajouterJoueur quand la salle est complète. */
    public void demarrer() {
        if (etat != EtatPartie.CREEE || joueurs.size() < nbJoueurs) throw new IllegalStateException("La partie se lance seule, quand la salle est complète");
        etat = EtatPartie.MISE_EN_PLACE;
        for (Joueur joueur : joueurs) {
            for (int i = 0; i < CARTES_DEPART; i++) joueur.getMain().ajouterCarteLigne(piocheLignes.piocher());
            joueur.proposerTickets(tirerTickets());
        }
        completerCartesVisibles();
        commencerSiTousOntChoisi();
    }

    public void choisirTicketsDeDepart(Joueur joueur, List<TicketMission> gardes) throws ActionRefuseeException {
        if (etat != EtatPartie.MISE_EN_PLACE || joueur.getTicketsProposes().isEmpty()) throw new ActionRefuseeException("Vos tickets de départ sont déjà choisis");
        garderTickets(joueur, gardes, TICKETS_MIN_DEPART);
        commencerSiTousOntChoisi();
    }

    // ------------------------------------------------------------------ le tour du joueur courant

    private void verifierEnCours() throws ActionRefuseeException {
        if (etat != EtatPartie.EN_COURS && etat != EtatPartie.DERNIER_TOUR) {
            throw new ActionRefuseeException(etat == EtatPartie.MISE_EN_PLACE ? "Les tickets de départ ne sont pas encore tous choisis" : "La partie n'est pas en cours");
        }
    }

    private void verifierTour() throws ActionRefuseeException {
        verifierEnCours();
        if (!getJoueurCourant().getTicketsProposes().isEmpty()) throw new ActionRefuseeException("Choisissez d'abord vos tickets mission");
    }

    /** Prendre une route ou des tickets n'est plus possible après une première carte Ligne. */
    private void verifierNouvelleAction() throws ActionRefuseeException {
        verifierTour();
        if (cartesLignePiochees > 0) throw new ActionRefuseeException("Prenez d'abord votre deuxième carte");
    }

    /** Vrai s'il a assez de pions, et assez de cartes d'une même couleur en les complétant par ses Pass. */
    private static boolean peutPayer(Joueur joueur, Route route) {
        Couleur[] couleurs = route.getCouleur().estUneLigne() ? new Couleur[]{route.getCouleur()} : Couleur.values();
        int plusDeCartes = Arrays.stream(couleurs).mapToInt(joueur.getMain()::compterCartes).max().getAsInt();
        return joueur.getPions() >= route.getLongueur() && plusDeCartes + joueur.getMain().compterCartes(null) >= route.getLongueur();
    }

    private boolean aLAutreVoie(Joueur joueur, Route route) {
        return plateau.getRoutesDe(joueur).stream().anyMatch(r -> r.touche(route.getDepart()) && r.touche(route.getArrivee()));
    }

    private void recevoirCarte(CarteLigne carte, int valeur) {
        getJoueurCourant().getMain().ajouterCarteLigne(carte);
        cartesLignePiochees += valeur;
        completerCartesVisibles();
        boolean autreCartePossible = !piocheLignes.estVide() || nbPassVisibles() < visibles.size();
        if (cartesLignePiochees >= 2 || !autreCartePossible) finirAction();
    }

    /** Avec 2 pions ou moins, le joueur courant lance le dernier tour, qu'il jouera lui aussi. */
    private void finirAction() {
        if (etat == EtatPartie.EN_COURS && getJoueurCourant().getPions() <= SEUIL_DERNIER_TOUR) {
            etat = EtatPartie.DERNIER_TOUR;
            toursRestants = joueurs.size();   // un joueur parti compte aussi : son tour sera sauté
        }
        passerAuJoueurSuivant();
    }

    private long nbPassVisibles() {
        return visibles.stream().filter(CarteLigne::estUnPass).count();
    }

    /** Vrai s'il lui reste au moins une action possible : piocher une carte, prendre une route ou piocher des tickets. */
    public boolean peutAgir(Joueur joueur) {
        return !visibles.isEmpty() || !piocheLignes.estVide() || !piocheTickets.estVide()
                || plateau.getRoutesLibres(nbJoueurs).stream().anyMatch(route -> !aLAutreVoie(joueur, route) && peutPayer(joueur, route));
    }

    /** Une première ou une deuxième carte ; un Pass visible compte pour les deux. */
    public void prendreCarteVisible(int indice) throws ActionRefuseeException {
        verifierTour();
        if (indice < 0 || indice >= visibles.size()) throw new ActionRefuseeException("Cette carte n'est pas visible");
        CarteLigne carte = visibles.get(indice);
        if (carte.estUnPass() && cartesLignePiochees > 0) throw new ActionRefuseeException("Pass visible interdit en 2e carte");

        visibles.set(indice, null);   // la carte suivante prendra cette place ; les autres ne bougent pas
        recevoirCarte(carte, carte.estUnPass() ? 2 : 1);
    }

    /** Une première ou une deuxième carte, sur le dessus de la pioche. */
    public void prendreCarteCachee() throws ActionRefuseeException {
        verifierTour();
        if (piocheLignes.estVide()) throw new ActionRefuseeException("Il ne reste aucune carte Ligne");
        recevoirCarte(piocheLignes.piocher(), 1);
    }

    /** Le joueur choisit les cartes qu'il joue : la couleur d'une route grise, et ses Pass. */
    public void prendreRoute(Route route, List<CarteLigne> cartesJouees) throws ActionRefuseeException {
        verifierNouvelleAction();
        Joueur joueur = getJoueurCourant();
        List<CarteLigne> cartes = List.copyOf(cartesJouees);   // la liste reçue peut être la main elle-même, que l'on va vider
        if (!route.estLibre()) throw new ActionRefuseeException("Route refusée : elle est déjà prise");
        if (aLAutreVoie(joueur, route)) throw new ActionRefuseeException("Route refusée : vous avez déjà l'autre voie");
        if (!plateau.getRoutesLibres(nbJoueurs).contains(route)) throw new ActionRefuseeException("Route refusée : à 2 ou 3 joueurs, une seule des deux voies peut être prise");
        if (joueur.getPions() < route.getLongueur()) throw new ActionRefuseeException("Route refusée : pas assez de pions");
        if (!joueur.peutPrendre(route, cartes)) {
            throw new ActionRefuseeException("Route refusée : il faut une carte " + (route.getCouleur().estUneLigne() ? "de sa couleur" : "d'une même couleur") + " ou un Pass par case");
        }

        route.attribuer(joueur);
        joueur.retirerPions(route.getLongueur());
        joueur.getMain().retirerCartesLigne(cartes);
        cartes.forEach(piocheLignes::defausser);
        joueur.ajouterPoints(route.points());
        completerCartesVisibles();   // utile quand la pioche était vide : la défausse vient de se remplir
        finirAction();
    }

    /** Les tickets proposés au joueur courant, qui rend ensuite sa réponse à validerTickets. */
    public List<TicketMission> piocherTickets() throws ActionRefuseeException {
        verifierNouvelleAction();
        if (piocheTickets.estVide()) throw new ActionRefuseeException("Il ne reste aucun ticket mission");
        List<TicketMission> tickets = tirerTickets();
        getJoueurCourant().proposerTickets(tickets);
        return tickets;
    }

    public void validerTickets(List<TicketMission> gardes) throws ActionRefuseeException {
        verifierEnCours();
        if (getJoueurCourant().getTicketsProposes().isEmpty()) throw new ActionRefuseeException("Aucun ticket ne vous est proposé");
        garderTickets(getJoueurCourant(), gardes, TICKETS_MIN_EN_JEU);
        finirAction();
    }

    // ------------------------------------------------------------------ ce que l'on peut consulter

    public EtatPartie getEtat() {
        return etat;
    }

    public List<Joueur> getJoueurs() {
        return Collections.unmodifiableList(joueurs);
    }

    public Joueur getJoueurCourant() {
        return joueurs.get(indexJoueurCourant);
    }

    // Pour EtatVisible et ActionsLocales, qui montrent la partie et y agissent : rien n'en sort du paquetage.

    /** Les cartes Ligne que le joueur courant a déjà prises pendant ce tour. */
    int getCartesLignePiochees() {
        return cartesLignePiochees;
    }

    Plateau getPlateau() {
        return plateau;
    }

    /** Null quand tous les joueurs sont sur le même poste : ils n'ont pas besoin de salle. */
    String getNumeroSalle() {
        return numeroSalle;
    }

    int getNbJoueurs() {
        return nbJoueurs;
    }

    public List<CarteLigne> getCartesVisibles() {
        return Collections.unmodifiableList(visibles);
    }

    /** Du premier au dernier ; à égalité de points, d'abord le plus de tickets réussis, puis le plus long trajet. Les joueurs partis sont en bas. */
    public List<Joueur> getClassement() {
        return joueurs.stream().sorted(Comparator.comparing(Joueur::aQuitte)
                .thenComparing(Joueur::getScore, Comparator.reverseOrder())
                .thenComparing(Joueur::getTicketsReussis, Comparator.reverseOrder())
                .thenComparing(Joueur::aPlusLongTrajet, Comparator.reverseOrder())).toList();
    }

    // ------------------------------------------------------------------ le déroulement, que la partie décide seule

    private void transmettreRoleHote() {
        hote = joueurs.isEmpty() ? null : joueurs.get(0);
    }

    /** Les tickets du dessus de la pioche : trois, ou ceux qui restent. */
    private List<TicketMission> tirerTickets() {
        List<TicketMission> tickets = new ArrayList<>();
        while (tickets.size() < TICKETS_PROPOSES && !piocheTickets.estVide()) tickets.add(piocheTickets.piocher());
        return tickets;
    }

    /** Le joueur garde ces tickets ; les autres retournent sous la pioche. */
    private void garderTickets(Joueur joueur, List<TicketMission> gardes, int minimum) throws ActionRefuseeException {
        List<TicketMission> choisis = gardes.stream().distinct().toList();
        if (choisis.size() < minimum) throw new ActionRefuseeException("Garder au moins " + minimum + (minimum > 1 ? " tickets" : " ticket"));
        if (!joueur.getTicketsProposes().containsAll(choisis)) throw new ActionRefuseeException("Ces tickets ne vous sont pas proposés");
        joueur.garderTickets(choisis).forEach(piocheTickets::remettreDessous);
    }

    /** Le premier tour attend le choix de tous les joueurs présents. */
    private void commencerSiTousOntChoisi() {
        if (!joueurs.stream().allMatch(joueur -> joueur.getTicketsProposes().isEmpty())) return;
        etat = EtatPartie.EN_COURS;
        indexJoueurCourant = joueurs.size() - 1;   // le suivant est le premier arrivé
        passerAuJoueurSuivant();
    }

    private List<Joueur> joueursPresents() {
        return joueurs.stream().filter(joueur -> !joueur.aQuitte()).toList();
    }

    /** Saute les joueurs partis ou bloqués. Après le dernier tour, ou si plus personne ne peut agir, c'est le décompte final. */
    private void passerAuJoueurSuivant() {
        cartesLignePiochees = 0;
        for (int i = 0; i < joueurs.size(); i++) {
            if (etat == EtatPartie.DERNIER_TOUR && toursRestants-- == 0) break;
            indexJoueurCourant = (indexJoueurCourant + 1) % joueurs.size();
            if (!getJoueurCourant().aQuitte() && peutAgir(getJoueurCourant())) return;
        }
        calculerScoresFinaux();
    }

    /** Pose une carte à chaque place vide. Si trois Pass sont alors visibles, les cinq cartes changent. */
    private void completerCartesVisibles() {
        for (int essai = 0; ; essai++) {
            while (visibles.size() < CARTES_VISIBLES) visibles.add(null);
            visibles.replaceAll(carte -> carte != null || piocheLignes.estVide() ? carte : piocheLignes.piocher());
            visibles.removeIf(Objects::isNull);
            // Si les joueurs ont presque toutes les couleurs en main, il ne reste que des Pass à poser : on s'arrête là.
            if (visibles.size() < CARTES_VISIBLES || nbPassVisibles() < SEUIL_PASS_VISIBLES || essai == 1000) return;
            visibles.forEach(piocheLignes::defausser);
            visibles.clear();
        }
    }

    /** Un joueur parti garde les points qu'il avait : seuls les joueurs encore là sont comptés. */
    private void calculerScoresFinaux() {
        Map<Joueur, Integer> trajets = new HashMap<>();
        for (Joueur joueur : joueursPresents()) {
            for (TicketMission ticket : joueur.getMain().getTickets()) {
                if (plateau.sontRelies(joueur, ticket.getDepart(), ticket.getArrivee())) {
                    joueur.ajouterPoints(ticket.getPoints());
                    joueur.ajouterTicketReussi();
                } else {
                    joueur.ajouterPoints(-ticket.getPoints());
                }
            }
            trajets.put(joueur, plateau.plusLongChemin(joueur));
        }
        int plusLong = Collections.max(trajets.values());
        trajets.forEach((joueur, longueur) -> {
            if (longueur == 0 || longueur < plusLong) return;
            joueur.marquerPlusLongTrajet();
            joueur.ajouterPoints(BONUS_PLUS_LONG_CHEMIN);
        });
        etat = EtatPartie.TERMINEE;
    }
}
