package utbmexpress.modele;

/** Un objectif : relier deux lieux pour arriver à une séance. */
public class TicketMission extends Carte {
    private final Lieu depart;
    private final Lieu arrivee;
    private final TypeSeance type;
    private final String salleDeCours;
    private final int points;

    public TicketMission(int idCarte, Lieu depart, Lieu arrivee, TypeSeance type, String salleDeCours, int points) {
        super(idCarte);
        this.depart = depart;
        this.arrivee = arrivee;
        this.type = type;
        this.salleDeCours = salleDeCours;
        this.points = points;
    }

    public Lieu getDepart() {
        return depart;
    }

    public Lieu getArrivee() {
        return arrivee;
    }

    /** Le site où a lieu la séance. */
    public Site getSite() {
        return arrivee.getSite();
    }

    public TypeSeance getType() {
        return type;
    }

    public String getSalleDeCours() {
        return salleDeCours;
    }

    public int getPoints() {
        return points;
    }
}
