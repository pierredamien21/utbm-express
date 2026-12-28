package utbmexpress.interfacegraphique;

import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import com.formdev.flatlaf.FlatSystemProperties;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.Insets;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import javax.swing.JTextArea;
import javax.swing.UIManager;
import utbmexpress.modele.Couleur;
import utbmexpress.modele.CouleurPion;
import utbmexpress.modele.Site;

/** Les couleurs, les polices et le style des composants, communs à tous les écrans. */
public final class Theme {
    public static final Color ENCRE = new Color(0x1D2732);
    public static final Color ENCRE_DOUCE = new Color(0x4C5A69);
    public static final Color ERREUR = new Color(0xB3261E);
    public static final Color TABLE = new Color(0x121A25);
    public static final Color TABLE_CLAIRE = new Color(0x223044);
    /** Sur la table sombre : les textes, les textes secondaires et les traits. */
    public static final Color CLAIR = new Color(0xF5F7FA);
    public static final Color CLAIR_DOUX = new Color(0xAAB7C7);
    public static final Color FILET = new Color(0x33435A);
    public static final Color BELFORT = new Color(0x2F6FB6);
    public static final Color SEVENANS = new Color(0x2A8147);
    public static final Color MONTBELIARD = new Color(0xBE5337);

    public static final Font TITRE = police("WorkSans-Bold.ttf");
    public static final Font TEXTE = police("InstrumentSans-Regular.ttf");
    public static final Font GRAS = police("InstrumentSans-Bold.ttf");

    private Theme() { }

    /** Habille Swing avec FlatLaf ; à appeler avant de créer le premier composant. */
    public static void installer() {
        // Sans ce réglage, FlatLaf agrandit les marges selon la police, et différemment d'un système à l'autre.
        System.setProperty(FlatSystemProperties.UI_SCALE_ENABLED, "false");
        FlatLaf.setGlobalExtraDefaults(Map.of("@background", "#FFFFFF", "@foreground", "#1D2732", "@accentColor", "#2F6FB6"));
        UIManager.put("defaultFont", TEXTE.deriveFont(15f));

        UIManager.put("Component.borderColor", new Color(0x7F8D9D));
        UIManager.put("Component.focusedBorderColor", BELFORT);
        UIManager.put("Component.innerFocusWidth", 1.4f);
        UIManager.put("TextComponent.arc", 16);
        UIManager.put("TextField.margin", new Insets(8, 12, 8, 12));
        UIManager.put("Button.arc", 20);

        UIManager.put("TabbedPane.font", GRAS.deriveFont(17f));
        UIManager.put("TabbedPane.foreground", new Color(0x5E6C7B));
        UIManager.put("TabbedPane.selectedForeground", ENCRE);
        UIManager.put("TabbedPane.underlineColor", ENCRE);
        UIManager.put("TabbedPane.inactiveUnderlineColor", ENCRE);
        UIManager.put("TabbedPane.showContentSeparator", false);

        UIManager.put("TitlePane.background", new Color(0x0D141D));
        UIManager.put("TitlePane.inactiveBackground", new Color(0x0D141D));   // sinon blanche, à côté d'une autre fenêtre du jeu
        UIManager.put("TitlePane.foreground", Color.WHITE);
        UIManager.put("TitlePane.inactiveForeground", CLAIR_DOUX);
        UIManager.put("TitlePane.buttonHoverBackground", FILET);
        UIManager.put("TitlePane.buttonPressedBackground", new Color(0x4C5A69));
        UIManager.put("TitlePane.unifiedBackground", false);
        UIManager.put("TitlePane.centerTitle", true);
        FlatLightLaf.setup();
    }

    /** La couleur d'un joueur : ses pions, et ce que l'écran lui montre. */
    static Color couleur(CouleurPion pion) {
        return new Color(switch (pion) {
            case ROUGE -> 0xDE1F30;
            case BLEU -> 0x1F57C3;
            case VERT -> 0x137F45;
            case JAUNE -> 0xF7C21A;
            case NOIR -> 0x1D2732;
        });
    }

    /** Un texte ou un dessin posé sur la couleur d'un joueur : blanc, ou sombre sur le jaune. */
    static Color surPion(CouleurPion pion) {
        return pion == CouleurPion.JAUNE ? ENCRE : Color.WHITE;
    }

    /** La couleur d'une ligne, la même que sur le plateau. */
    static Color couleur(Couleur ligne) {
        return new Color(switch (ligne) {
            case OPTYMO_1 -> 0xD3404D;
            case OPTYMO_2 -> 0xE4922A;
            case OPTYMO_3 -> 0x60A3DE;
            case LIGNE_X -> 0x945BB3;
            case THNS_1 -> 0x4CAE31;
            case THNS_2 -> 0x01AEE7;
            case LIGNE_D -> 0xF36E26;
            case TER -> 0x2A2A2A;
            case GRIS -> 0xB4B5B8;
        });
    }

    static Color couleur(Site site) {
        return switch (site) {
            case BELFORT -> BELFORT;
            case SEVENANS -> SEVENANS;
            case MONTBELIARD -> MONTBELIARD;
        };
    }

    /** Ce qui est écrit dans la pastille d'une carte Ligne. */
    static String numero(Couleur ligne) {
        return switch (ligne) {
            case OPTYMO_1 -> "1";
            case OPTYMO_2 -> "2";
            case OPTYMO_3 -> "3";
            case LIGNE_X -> "X";
            case THNS_1 -> "T1";
            case THNS_2 -> "T2";
            case LIGNE_D -> "D";
            case TER -> "TER";
            case GRIS -> "";
        };
    }

    public static String nom(Couleur ligne) {
        return switch (ligne) {
            case OPTYMO_1 -> "Optymo 1";
            case OPTYMO_2 -> "Optymo 2";
            case OPTYMO_3 -> "Optymo 3";
            case LIGNE_X -> "Ligne X";
            case THNS_1 -> "THNS 1";
            case THNS_2 -> "THNS 2";
            case LIGNE_D -> "évolitY D";
            case TER -> "TER";
            case GRIS -> "Route grise";
        };
    }

    /** Un texte sur plusieurs lignes, à lire seulement. */
    static JTextArea texte(Color couleur) {
        JTextArea texte = new JTextArea();
        texte.setForeground(couleur);
        texte.setOpaque(false);
        texte.setEditable(false);
        texte.setFocusable(false);
        texte.setLineWrap(true);
        texte.setWrapStyleWord(true);
        texte.setMargin(new Insets(0, 0, 0, 0));
        return texte;
    }

    /** « 1 point », « 15 points ». En français, 0 est au singulier. */
    static String compter(int nombre, String nom) {
        return nombre(nombre) + " " + nom + (Math.abs(nombre) > 1 ? "s" : "");
    }

    /** Avec le vrai signe moins : le trait d'union est trop court à côté d'un nombre. */
    static String nombre(int nombre) {
        return String.valueOf(nombre).replace('-', '−');
    }

    private static Font police(String fichier) {
        try (InputStream flux = Theme.class.getResourceAsStream("polices/" + fichier)) {
            return Font.createFont(Font.TRUETYPE_FONT, flux);
        } catch (IOException | FontFormatException e) {
            throw new IllegalStateException("Police illisible dans le .jar : " + fichier, e);
        }
    }
}
