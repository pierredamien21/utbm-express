package utbmexpress.modele;

/** Une action contraire aux règles. Rien n'a changé dans la partie ; le message donne au joueur la raison du refus. */
public class ActionRefuseeException extends Exception {
    private static final long serialVersionUID = 1L;

    public ActionRefuseeException(String raison) {
        super(raison);
    }
}
