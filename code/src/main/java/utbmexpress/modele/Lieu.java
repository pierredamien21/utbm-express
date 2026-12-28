package utbmexpress.modele;

/** Un arrêt ou un bâtiment du plateau. */
public class Lieu {
    private final String id;
    private final String nom;
    private final Site site;
    private final String role;

    /** Le site est null pour un arrêt situé hors de l'UTBM. */
    public Lieu(String id, String nom, Site site, String role) {
        this.id = id;
        this.nom = nom;
        this.site = site;
        this.role = role;
    }

    public String getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public Site getSite() {
        return site;
    }

    /** Ce que l'on trouve dans un bâtiment, ou les lignes qui desservent un arrêt. */
    public String getRole() {
        return role;
    }
}
