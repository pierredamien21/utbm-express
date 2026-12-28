package utbmexpress.interfacegraphique;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import utbmexpress.modele.CouleurPion;
import utbmexpress.modele.EtatVisible;
import utbmexpress.modele.EtatVisible.JoueurVisible;
import utbmexpress.modele.EtatVisible.TicketVisible;
import utbmexpress.modele.Partie;
import utbmexpress.modele.Plateau;
import utbmexpress.modele.Route;

/**
 * Le décompte final, étape par étape. Partie a déjà calculé les scores : il les refait sous les yeux des joueurs,
 * un ticket après l'autre, du dernier joueur au premier, puis ajoute le bonus du plus long trajet.
 */
class Decompte {
    /** Un ticket retourné, ou le bonus du plus long trajet quand ticket est null. */
    record Etape(JoueurVisible joueur, TicketVisible ticket, int points) { }

    /** D'où vient le score d'un joueur, à un moment du décompte. */
    record Ligne(JoueurVisible joueur, int routes, int reussis, int manques, int trajet) {
        int total() {
            return routes + reussis - manques + trajet;
        }
    }

    final List<Etape> etapes = new ArrayList<>();
    private final EtatVisible fin;
    private final List<JoueurVisible> classement;
    private final Map<CouleurPion, Integer> routes = new EnumMap<>(CouleurPion.class);

    Decompte(EtatVisible fin, Plateau plateau) {
        this.fin = fin;
        classement = fin.joueurs();
        for (Route route : plateau.getRoutes())
            if (fin.routesPrises().containsKey(route.getIdRoute())) routes.merge(fin.routesPrises().get(route.getIdRoute()), route.points(), Integer::sum);

        List<JoueurVisible> comptes = new ArrayList<>(apres(0).stream().map(Ligne::joueur).filter(joueur -> !joueur.aQuitte()).toList());
        if (comptes.size() == 1) return;   // le dernier joueur présent gagne sans décompte
        Collections.reverse(comptes);
        for (JoueurVisible joueur : comptes)
            for (TicketVisible ticket : joueur.tickets()) etapes.add(new Etape(joueur, ticket, ticket.reussi() ? ticket.points() : -ticket.points()));
        for (JoueurVisible joueur : comptes)
            if (joueur.aPlusLongTrajet()) etapes.add(new Etape(joueur, null, Partie.BONUS_PLUS_LONG_CHEMIN));
    }

    /** La table avant le décompte : les joueurs dans l'ordre où ils ont joué, avec les seuls points de leurs routes, et sans leurs tickets. */
    EtatVisible tableAvant(List<JoueurVisible> ordreDesTours) {
        List<JoueurVisible> joueurs = ordreDesTours.stream().map(joueur -> fin.joueur(joueur.couleur())).map(joueur -> new JoueurVisible(joueur.pseudo(), joueur.couleur(),
                joueur.pions(), routes.getOrDefault(joueur.couleur(), 0), joueur.aQuitte(), 0, false, List.of())).toList();
        return new EtatVisible(fin.numeroSalle(), fin.nbJoueurs(), fin.etat(), joueurs, null, false, fin.routesPrises(), fin.cartesVisibles(),
                fin.moi(), fin.main(), fin.tickets(), List.of());
    }

    /** Le classement après ces premières étapes. À points égaux, l'ordre est celui du classement final. */
    List<Ligne> apres(int nbEtapes) {
        return classement.stream().map(joueur -> ligne(joueur, etapes.subList(0, nbEtapes)))
                .sorted(Comparator.comparing((Ligne ligne) -> ligne.joueur().aQuitte()).thenComparing(Ligne::total, Comparator.reverseOrder())).toList();
    }

    private Ligne ligne(JoueurVisible joueur, List<Etape> faites) {
        int reussis = 0, manques = 0, trajet = 0;
        for (Etape etape : faites) {
            if (etape.joueur() != joueur) continue;
            if (etape.ticket() == null) trajet += etape.points();
            else if (etape.points() > 0) reussis += etape.points();
            else manques -= etape.points();
        }
        return new Ligne(joueur, routes.getOrDefault(joueur.couleur(), 0), reussis, manques, trajet);
    }

    /** Le rang final. Des joueurs que rien ne départage ont le même ; un joueur parti n'en a pas : 0. */
    int rang(JoueurVisible joueur) {
        if (joueur.aQuitte()) return 0;
        return 1 + (int) classement.stream().takeWhile(devant -> devant.score() != joueur.score()
                || devant.ticketsReussis() != joueur.ticketsReussis() || devant.aPlusLongTrajet() != joueur.aPlusLongTrajet()).count();
    }
}
