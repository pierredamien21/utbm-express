package utbmexpress;

import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Les flèches du diagramme de paquetages : chacun n'utilise que ceux qu'il a le droit de connaître. */
class PaquetagesTest {
    @ParameterizedTest
    @CsvSource({
        "modele, utbmexpress.donnees utbmexpress.enligne utbmexpress.interfacegraphique javax.swing java.awt java.net com.google com.formdev",
        "donnees, utbmexpress.enligne utbmexpress.interfacegraphique javax.swing java.net com.formdev",
        "enligne, utbmexpress.donnees utbmexpress.interfacegraphique java.awt com.formdev"
    })
    void unPaquetageRespecteLeDiagramme(String paquetage, String interdits) throws IOException {
        List<Path> fichiers;
        try (Stream<Path> tous = Files.walk(Path.of("src/main/java/utbmexpress", paquetage))) {
            fichiers = tous.filter(f -> f.toString().endsWith(".java")).toList();
        }
        for (Path fichier : fichiers) {
            String code = Files.readString(fichier);
            for (String interdit : interdits.split(" "))
                assertFalse(code.contains(interdit + "."), fichier + " ne doit pas utiliser " + interdit);
        }
    }
}
