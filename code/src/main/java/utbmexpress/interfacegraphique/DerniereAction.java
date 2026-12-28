package utbmexpress.interfacegraphique;

import java.util.ArrayList;
import java.util.List;
import utbmexpress.modele.CouleurPion;
import utbmexpress.modele.EtatPartie;
import utbmexpress.modele.EtatVisible;
import utbmexpress.modele.EtatVisible.CarteVisible;
import utbmexpress.modele.EtatVisible.JoueurVisible;
import utbmexpress.modele.Plateau;
import utbmexpress.modele.Route;

/**
 * Ce qui vient de se passer, déduit de deux états successifs : chaque poste le retrouve seul, sans rien apprendre de plus que les autres.
 * shortcut: la toute dernière carte Ligne du jeu, tirée cachée, passe pour des tickets ; si cela se produit, mettre l'action dans EtatVisible.
 *
 * @param auteur  celui qui a joué, ou qui est parti ; null avant le premier tour
 * @param prise   ce qu'il a pris à ce tour ; vide tant que son tour continue
 * @param route   la route prise, null s'il a pris autre chose
 * @param place   d'où part la carte Ligne prise, parmi les cartes visibles ou PanneauPioches.PIOCHE ; -1 sans carte, ou si l'on ne sait pas laquelle
 * @param bloques ceux dont le tour a été passé parce qu'ils ne pouvaient rien faire
 * @param finie   vrai si la partie s'arrête parce que plus personne ne peut agir
 */
record DerniereAction(JoueurVisible auteur, String prise, Route route, int place, List<JoueurVisible> bloques, boolean finie) {

    static DerniereAction entre(EtatVisible avant, EtatVisible apres, Plateau plateau) {
        for (JoueurVisible joueur : avant.joueurs())
            if (!joueur.aQuitte() && apres.joueur(joueur.couleur()).aQuitte())
                return new DerniereAction(apres.joueur(joueur.couleur()), "", null, -1, joueur.couleur() == avant.joueurCourant() ? bloques(avant, apres) : List.of(), false);
        if (avant.joueurCourant() == null) return new DerniereAction(null, "", null, -1, List.of(), false);

        JoueurVisible auteur = apres.joueur(avant.joueurCourant());
        boolean finie = apres.etat() == EtatPartie.TERMINEE && avant.etat() != EtatPartie.DERNIER_TOUR;
        for (Route route : plateau.getRoutes())
            if (apres.routesPrises().containsKey(route.getIdRoute()) && !avant.routesPrises().containsKey(route.getIdRoute()))
                return new DerniereAction(auteur, "la route " + nom(route), route, -1, bloques(avant, apres), finie);

        List<CarteVisible> parties = avant.cartesVisibles().stream().filter(carte -> !apres.cartesVisibles().contains(carte)).toList();
        int place = parties.size() == 1 ? avant.cartesVisibles().indexOf(parties.get(0))
                : parties.isEmpty() && avant.deuxiemeCarte() != apres.deuxiemeCarte() ? PanneauPioches.PIOCHE : -1;
        if (apres.deuxiemeCarte() || !avant.deuxiemeCarte() && parties.isEmpty() && avant.joueurCourant() == apres.joueurCourant())
            return new DerniereAction(auteur, "", null, place, List.of(), false);
        String prise = avant.deuxiemeCarte() ? "deux cartes Ligne" : parties.isEmpty() ? "des tickets mission"
                : parties.size() == 1 && parties.get(0).couleur() != null ? "une carte Ligne" : "un Pass visible";
        return new DerniereAction(auteur, prise, null, place, bloques(avant, apres), finie);
    }

    /** Ceux qui auraient dû jouer entre les deux joueurs courants. */
    private static List<JoueurVisible> bloques(EtatVisible avant, EtatVisible apres) {
        List<JoueurVisible> bloques = new ArrayList<>(), joueurs = apres.joueurs();
        if (apres.joueurCourant() == null) return bloques;
        int rang = joueurs.indexOf(apres.joueur(avant.joueurCourant()));
        for (int i = 1; joueurs.get((rang + i) % joueurs.size()).couleur() != apres.joueurCourant(); i++) {
            JoueurVisible saute = joueurs.get((rang + i) % joueurs.size());
            if (!saute.aQuitte()) bloques.add(saute);
        }
        return bloques;
    }

    static String nom(Route route) {
        return route.getDepart().getNom() + " – " + route.getArrivee().getNom();
    }

    /** Faux quand le tour continue : la carte bouge à l'écran, mais il est trop tôt pour en parler. */
    boolean seRaconte() {
        return auteur != null && (auteur.aQuitte() || !prise.isEmpty());
    }

    /** En quelques mots, sous le nom du joueur. */
    String resume() {
        return route != null ? nom(route) : prise.substring(0, 1).toUpperCase() + prise.substring(1);
    }

    /** Une phrase pour ce lecteur, à qui l'on dit « vous » s'il s'agit de lui. */
    String recit(CouleurPion lecteur) {
        if (!seRaconte()) return "";
        String recit = (auteur.couleur() == lecteur ? "Vous avez " : auteur.pseudo() + " a ") + (auteur.aQuitte() ? "quitté la partie." : "pris " + prise + ".");
        if (!bloques.isEmpty()) {
            String noms = String.join(", ", bloques.stream().map(joueur -> joueur.couleur() == lecteur ? "vous" : joueur.pseudo()).toList());
            recit += " Aucune action possible pour " + noms.replaceFirst(", (?=[^,]*$)", " et ") + " : tour passé.";
        }
        return finie ? recit + " Plus aucun joueur ne peut agir." : recit;
    }
}
