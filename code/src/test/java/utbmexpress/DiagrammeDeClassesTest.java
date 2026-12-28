package utbmexpress;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Member;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/**
 * Le code et le diagramme de classes du rapport ont les mêmes attributs, associations, opérations et héritages.
 * Seule liberté laissée au code : des méthodes de plus qui restent dans la classe ou le paquetage, que le diagramme n'a pas à montrer.
 */
class DiagrammeDeClassesTest {
    private static final Path DIAGRAMME = Path.of("../uml/3_classes/UTBM_Express_DC.drawio");

    @Test void leCodeEtLeDiagrammeDisentLaMemeChose() throws Exception {
        assumeTrue(Files.exists(DIAGRAMME), "Le diagramme n'est pas à côté du dossier code");
        Map<String, Set<String>> diagramme = lireLeDiagramme();
        assertEquals(16, diagramme.size(), diagramme.keySet().toString());

        for (String nom : diagramme.keySet()) {
            Class<?> classe = Class.forName("utbmexpress.modele." + nom);
            Set<String> attendus = diagramme.get(nom), presents = lireLeCode(classe);
            Set<String> enTrop = new TreeSet<>(presents);
            enTrop.removeAll(attendus);
            enTrop.removeIf(membre -> membre.matches("[-~] .*\\(.*"));
            attendus.removeAll(presents);
            assertEquals("{}", Map.of("manque dans le code", attendus, "absent du diagramme", enTrop).entrySet().stream()
                    .filter(e -> !e.getValue().isEmpty()).collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue)).toString(), nom);
        }
    }

    // ------------------------------------------------------------------ le diagramme

    private static Map<String, Set<String>> lireLeDiagramme() throws Exception {
        NodeList cellules = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(DIAGRAMME.toFile()).getElementsByTagName("mxCell");
        Map<String, Element> parIdentifiant = new TreeMap<>();
        for (int i = 0; i < cellules.getLength(); i++) {
            Element cellule = (Element) cellules.item(i);
            parIdentifiant.put(cellule.getAttribute("id"), cellule);
        }
        Map<String, Set<String>> classes = new TreeMap<>();
        for (Element cellule : parIdentifiant.values())
            if (cellule.getAttribute("style").startsWith("swimlane")) classes.put(nom(cellule), new TreeSet<>());
        for (Element cellule : parIdentifiant.values()) {
            String style = cellule.getAttribute("style");
            if (style.startsWith("swimlane") && style.contains("fontStyle=3")) classes.get(nom(cellule)).add("abstraite");   // nom en italique
            if (style.contains("endArrow=block")) classes.get(nom(classeDe(parIdentifiant, cellule.getAttribute("source"))))
                    .add("hérite de " + nom(classeDe(parIdentifiant, cellule.getAttribute("target"))));
        }

        for (Element cellule : parIdentifiant.values()) {
            Element parent = parIdentifiant.get(cellule.getAttribute("parent"));
            if (parent == null) continue;
            if (parent.getAttribute("style").startsWith("swimlane")) {
                texte(cellule).lines().filter(ligne -> !ligne.isBlank()).map(DiagrammeDeClassesTest::membre)
                        .forEach(classes.get(nom(parent))::add);
            } else if (parent.getAttribute("edge").equals("1") && texte(cellule).matches("[a-z].*")) {
                // Le nom d'une association est écrit près de la classe visée : c'est un attribut de la classe de départ.
                classes.get(nom(classeDe(parIdentifiant, parent.getAttribute("source")))).add("→ " + texte(cellule).split(" ")[0]);
            }
        }
        return classes;
    }

    /** Une liaison peut partir d'une case de la classe, ou du cadre qui l'entoure : on remonte ou on descend jusqu'à son nom. */
    private static Element classeDe(Map<String, Element> cellules, String identifiant) {
        for (Element e = cellules.get(identifiant); e != null; e = cellules.get(e.getAttribute("parent")))
            if (e.getAttribute("style").startsWith("swimlane")) return e;
        return cellules.values().stream().filter(e -> e.getAttribute("parent").equals(identifiant))
                .filter(e -> e.getAttribute("style").startsWith("swimlane")).findFirst().orElseThrow();
    }

    private static String nom(Element classe) {
        String[] lignes = texte(classe).split("\n");
        return lignes[lignes.length - 1].strip();
    }

    private static String texte(Element cellule) {
        return cellule.getAttribute("value").replace("<br>", "\n").replaceAll("<[^>]*>", "")
                .replace("&lt;", "<").replace("&gt;", ">").replace("&nbsp;", " ").replaceAll("\n +", " ");
    }

    /** « + touche(lieu : Lieu) : boolean » devient « + touche(Lieu) : boolean » ; multiplicités et contraintes sont retirées. */
    private static String membre(String ligne) {
        String net = ligne.replaceAll(" \\[0\\.\\.1]", "").replaceAll(" \\{(?!\\d+,).*}$", "").strip();
        int ouvrante = net.indexOf('(');
        if (ouvrante < 0) return net;
        String parametres = Arrays.stream(net.substring(ouvrante + 1, net.indexOf(')')).split(","))
                .map(p -> p.replaceAll(".* : ", "").strip()).collect(Collectors.joining(", "));
        return net.substring(0, ouvrante) + "(" + parametres + net.substring(net.indexOf(')'));
    }

    // ------------------------------------------------------------------ le code

    private static Set<String> lireLeCode(Class<?> classe) throws IllegalAccessException {
        Set<String> membres = new TreeSet<>();
        if (Modifier.isAbstract(classe.getModifiers())) membres.add("abstraite");
        if (classe.getSuperclass().getPackage().equals(classe.getPackage())) membres.add("hérite de " + classe.getSuperclass().getSimpleName());
        for (Field champ : classe.getDeclaredFields()) {
            champ.setAccessible(true);
            if (champ.isEnumConstant()) membres.add(champ.getName());
            else if (champ.isSynthetic()) continue;
            else if (Modifier.isStatic(champ.getModifiers())) membres.add(visibilite(champ) + champ.getName() + " : " + type(champ.getGenericType()) + " = " + valeur(champ.get(null)));
            else if (estUneAssociation(champ)) membres.add("→ " + champ.getName());
            else membres.add(visibilite(champ) + champ.getName() + " : " + type(champ.getGenericType()));
        }
        if (!classe.isEnum())
            for (Constructor<?> c : classe.getDeclaredConstructors())
                membres.add(visibilite(c) + classe.getSimpleName() + types(c.getGenericParameterTypes()));
        for (Method m : classe.getDeclaredMethods())
            if (!m.isSynthetic() && !(classe.isEnum() && Modifier.isStatic(m.getModifiers())))
                membres.add(visibilite(m) + m.getName() + types(m.getGenericParameterTypes()) + " : " + type(m.getGenericReturnType()));
        return membres;
    }

    /** Un champ dont le type est une classe du jeu, ou une collection de ces classes ; les énumérations restent des attributs. */
    private static boolean estUneAssociation(Field champ) {
        return Stream.of("Lieu", "Route", "Joueur", "Main", "Plateau", "CarteLigne", "TicketMission")
                .anyMatch(classe -> type(champ.getGenericType()).matches("(.*\\W)?" + classe + "(\\W.*)?"));
    }

    private static String visibilite(Member membre) {
        int m = membre.getModifiers();
        return Modifier.isPublic(m) ? "+ " : Modifier.isProtected(m) ? "# " : Modifier.isPrivate(m) ? "- " : "~ ";
    }

    private static String valeur(Object valeur) {
        return valeur instanceof int[] liste ? Arrays.toString(liste).replace('[', '{').replace(']', '}') : String.valueOf(valeur);
    }

    private static String types(Type[] parametres) {
        return Arrays.stream(parametres).map(DiagrammeDeClassesTest::type).collect(Collectors.joining(", ", "(", ")"));
    }

    private static String type(Type type) {
        return type.getTypeName().replaceAll("[a-z]+\\.", "");
    }
}
