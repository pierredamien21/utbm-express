package utbmexpress.interfacegraphique;

import java.io.IOException;
import java.net.InetAddress;
import java.util.concurrent.ExecutionException;
import javax.swing.SwingWorker;
import utbmexpress.enligne.ActionsDistantes;
import utbmexpress.enligne.Hote;
import utbmexpress.modele.ActionRefuseeException;
import utbmexpress.modele.ActionsJoueur;
import utbmexpress.modele.ActionsLocales;
import utbmexpress.modele.EcouteurPartie;
import utbmexpress.modele.EtatPartie;
import utbmexpress.modele.EtatVisible;
import utbmexpress.modele.Partie;

/** Crée une partie ou rejoint celle d'un autre poste, montre la salle d'attente tant qu'elle n'est pas complète, puis ouvre l'écran de partie. */
public class ControleurAccueil implements EcouteurPartie {
    private final EcranAccueil accueil;
    private final EcranAttente attente = new EcranAttente();
    private final Navigation navigation;
    /** Ce que ce poste voit de la salle, puis de la partie ; null à l'accueil. */
    private EtatVisible etat;
    /** La salle tenue par ce poste ; null s'il n'est pas l'hôte. */
    private Hote hote;
    /** La liaison avec l'hôte ; null si ce poste n'a rejoint personne. */
    private ActionsDistantes liaison;
    /** Par où passeront les actions des joueurs de ce poste. */
    private ActionsJoueur actions;
    /** Celui qui suit la partie, dès qu'elle est lancée ; null avant. */
    private EcouteurPartie partie;
    private SwingWorker<?, ?> recherche;

    public ControleurAccueil(EcranAccueil accueil, Navigation navigation) {
        this.accueil = accueil;
        this.navigation = navigation;
        accueil.quandCreer(e -> creer());
        accueil.quandRejoindre(e -> rejoindre());
        attente.quandOuvrirAutreFenetre(e -> navigation.ouvrirAutreFenetre(etat.numeroSalle()));
        attente.quandNePlusJouer(e -> hote.retirerHote());
        attente.quandQuitter(e -> {
            if (navigation.confirmer(avertissement())) commencer();
        });
    }

    public void commencer() {
        sortir();
        accueil.informer("", false);
        navigation.montrer(accueil, () -> null, this::sortir);
        accueil.placerLeCurseur();
    }

    // ------------------------------------------------------------------ créer ou rejoindre

    /** Partie vérifie le nombre de joueurs et les pseudos : la raison d'un refus vient toujours d'elle. */
    private void creer() {
        try {
            Partie partie = navigation.nouvellePartie();
            partie.initialiserPartie(accueil.getNbJoueurs());
            for (String pseudo : accueil.getPseudos()) partie.ajouterJoueur(pseudo);
            if (accueil.estSurUnSeulPoste()) {
                ActionsLocales ensemble = new ActionsLocales(partie, this);
                actions = ensemble;
                ensemble.commencer();
            } else {
                hote = new Hote(partie, this);
                actions = hote.getActions();
            }
        } catch (ActionRefuseeException refus) {
            accueil.afficherErreur(refus.getMessage());
        } catch (IOException e) {
            accueil.afficherErreur("Une salle est déjà ouverte sur cet ordinateur");
        }
    }

    private void rejoindre() {
        String numeroSalle = accueil.getNumeroSalle(), pseudo = accueil.getPseudo(), adresse = accueil.getAdresse();
        if (numeroSalle.isEmpty() || pseudo.isEmpty()) {
            accueil.afficherErreur(numeroSalle.isEmpty() ? "Numéro de salle incorrect" : "Pseudo refusé ou manquant");
            return;
        }
        accueil.informer("Recherche de la salle sur le réseau…", true);
        recherche = new SwingWorker<ActionsDistantes, Void>() {
            @Override protected ActionsDistantes doInBackground() throws IOException {
                InetAddress hote = adresse.isEmpty() ? ActionsDistantes.chercherHote(numeroSalle) : InetAddress.getByName(adresse);
                return hote == null ? null : new ActionsDistantes(hote, ControleurAccueil.this, ControleurAccueil.this::revenir);
            }

            @Override protected void done() {
                try {
                    liaison = get();
                    actions = liaison;
                    if (recherche != this) {
                        sortir();   // la fenêtre s'est fermée pendant la recherche : personne n'entre dans la salle
                    } else if (liaison != null) {
                        liaison.ajouterJoueur(numeroSalle, pseudo);
                    } else {
                        accueil.demanderAdresse();
                        accueil.afficherErreur("Numéro de salle incorrect\nVérifiez-le, ou saisissez l'adresse affichée chez l'hôte.");
                    }
                } catch (ExecutionException | InterruptedException e) {
                    accueil.afficherErreur("Connexion à l'hôte impossible");
                }
            }
        };
        recherche.execute();
    }

    // ------------------------------------------------------------------ dans la salle

    /** La salle d'attente jusqu'à l'arrivée du dernier joueur ; ensuite, la partie. */
    @Override public void etatRecu(EtatVisible nouveau) {
        boolean arrivee = etat == null;
        etat = nouveau;
        if (partie == null && etat.etat() != EtatPartie.CREEE) partie = navigation.jouer(actions, this::avertissement, this::sortir);
        if (partie != null) {
            partie.etatRecu(etat);
            return;
        }
        attente.afficher(etat, hote == null ? null : Hote.adresse());
        if (arrivee) navigation.montrer(attente, this::avertissement, this::sortir);
    }

    /** Refusé pendant la partie, le joueur choisit une autre action ; refusé à l'entrée de la salle, il recommence. */
    @Override public void actionRefusee(String raison) {
        if (partie != null) partie.actionRefusee(raison);
        else revenir(raison);
    }

    /** Le joueur n'est plus relié à l'hôte : il est de nouveau à l'accueil. */
    private void revenir(String raison) {
        if (etat != null) commencer();
        else sortir();
        accueil.afficherErreur(raison);
    }

    /** Ce que fermer ferait perdre ; null s'il n'y a rien à demander. */
    private String avertissement() {
        if (etat.etat() == EtatPartie.TERMINEE) return null;
        if (etat.numeroSalle() == null) return "Fermer le jeu ?\nLa partie en cours sera perdue pour tous les joueurs de cet ordinateur.";
        boolean lancee = etat.etat() != EtatPartie.CREEE;
        if (hote == null) return lancee ? "Quitter la partie ?\nVos pions restent sur le plateau et vous ne pourrez pas revenir." : null;
        return "Fermer la salle " + etat.numeroSalle() + " ?\nLa partie se trouve sur cet ordinateur : "
                + (lancee ? "elle s'arrêtera pour tous les joueurs." : "personne ne pourra plus la rejoindre.");
    }

    /** Ferme la salle de l'hôte, ou libère la place du joueur. */
    private void sortir() {
        if (hote != null) hote.close();
        if (liaison != null) liaison.close();
        recherche = null;
        hote = null;
        liaison = null;
        actions = null;
        partie = null;
        etat = null;
    }
}
