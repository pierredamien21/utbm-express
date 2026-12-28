package utbmexpress.modele;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** La pile, sa défausse et le dessous de la pile. */
class PiocheTest {
    private static List<CarteLigne> cartes(int nombre) {
        return IntStream.rangeClosed(1, nombre).mapToObj(id -> new CarteLigne(id, Couleur.TER)).toList();
    }

    private static <T extends Carte> List<T> vider(Pioche<T> pioche) {
        List<T> tirees = new ArrayList<>();
        while (!pioche.estVide()) tirees.add(pioche.piocher());
        return tirees;
    }

    @Test void chaqueCarteSortUneFoisDansUnOrdreMelange() {
        List<CarteLigne> cartes = cartes(72);
        List<CarteLigne> tirees = vider(new Pioche<>(cartes, new Random(1)));

        assertEquals(72, tirees.size());
        assertEquals(Set.copyOf(cartes), Set.copyOf(tirees));
        assertNotEquals(cartes, tirees);
    }

    @Test void laMemeGraineRedonneLeMemeOrdre() {
        List<CarteLigne> cartes = cartes(72);
        assertEquals(vider(new Pioche<>(cartes, new Random(7))), vider(new Pioche<>(cartes, new Random(7))));
        assertNotEquals(vider(new Pioche<>(cartes, new Random(7))), vider(new Pioche<>(cartes, new Random(8))));
    }

    @Test void laDefausseMelangeeFormeUneNouvellePile() {
        Pioche<CarteLigne> pioche = new Pioche<>(cartes(30), new Random(1));
        List<CarteLigne> tirees = vider(pioche);
        assertTrue(pioche.estVide());

        tirees.forEach(pioche::defausser);
        assertFalse(pioche.estVide());
        List<CarteLigne> reprises = vider(pioche);
        assertEquals(30, reprises.size());
        assertEquals(Set.copyOf(tirees), Set.copyOf(reprises));
        assertNotEquals(tirees, reprises);
    }

    @Test void laDefausseAttendQueLaPileSoitVide() {
        Pioche<CarteLigne> pioche = new Pioche<>(cartes(3), new Random(1));
        CarteLigne premiere = pioche.piocher();
        pioche.defausser(premiere);

        assertNotSame(premiere, pioche.piocher());
        assertNotSame(premiere, pioche.piocher());
        assertSame(premiere, pioche.piocher());
        assertTrue(pioche.estVide());
    }

    @Test void uneCarteRemiseDessousSortApresLesAutres() {
        Pioche<CarteLigne> pioche = new Pioche<>(cartes(3), new Random(1));
        CarteLigne premiere = pioche.piocher();
        pioche.remettreDessous(premiere);

        List<CarteLigne> suite = vider(pioche);
        assertEquals(3, suite.size());
        assertSame(premiere, suite.get(2));
    }
}
