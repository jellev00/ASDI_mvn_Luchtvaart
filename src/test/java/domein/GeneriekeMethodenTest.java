package domein;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeneriekeMethodenTest {

    // ---------- sleutelMetHoogsteWaarde: <K, V extends Comparable<V>> ----------

    /*
     * Drie tests met telkens ANDERE types: dezelfde generieke methode werkt voor
     * Integer, Double en BigDecimal als waarde, en voor String en enum als sleutel.
     * Dat is het hele punt van generics: één methode, veel types, en de compiler
     * controleert telkens dat V Comparable is.
     */
    @Test
    void hoogsteWaardeMetIntegers() {
        Map<String, Integer> map = Map.of("a", 1, "b", 7, "c", 3);

        assertEquals(Optional.of("b"), GeneriekeMethoden.sleutelMetHoogsteWaarde(map));
    }

    @Test
    void hoogsteWaardeMetDoubles() {
        Map<String, Double> map = Map.of("SN123_2026-12-01", 0.5, "SN501_2026-12-01", 0.25);

        assertEquals(Optional.of("SN123_2026-12-01"), GeneriekeMethoden.sleutelMetHoogsteWaarde(map));
    }

    @Test
    void hoogsteWaardeMetEnumSleutelEnBigDecimal() {
        Map<Klasse, BigDecimal> map = Map.of(
                Klasse.ECONOMY, new BigDecimal("219.49"),
                Klasse.FIRST, new BigDecimal("2450.00"));

        assertEquals(Optional.of(Klasse.FIRST), GeneriekeMethoden.sleutelMetHoogsteWaarde(map));
    }

    // grenswaarde: één element, en dan nog negatief
    @Test
    void mapMetEénElement() {
        assertEquals(Optional.of("enige"), GeneriekeMethoden.sleutelMetHoogsteWaarde(Map.of("enige", -5)));
    }

    @Test
    void legeMapGeeftLegeOptional() {
        assertTrue(GeneriekeMethoden.sleutelMetHoogsteWaarde(new HashMap<String, Long>()).isEmpty());
    }

    @Test
    void nullMapGeeftException() {
        assertThrows(IllegalArgumentException.class,
                () -> GeneriekeMethoden.sleutelMetHoogsteWaarde((Map<String, Integer>) null));
    }

    // ---------- toonNamen: List<? extends Persoon> ----------

    @Test
    void toonNamenWerktMetLijstVanPiloten() {
        // List<Piloot>: zou NIET compileren als de parameter List<Persoon> was
        List<Piloot> piloten = List.of(
                new Piloot("Jan Peeters", LocalDate.of(1980, 3, 14), "BE-001", 12000),
                new Piloot("An Claes", LocalDate.of(1988, 7, 2), "BE-002", 6500));

        assertEquals("Jan Peeters, An Claes", GeneriekeMethoden.toonNamen(piloten));
    }

    @Test
    void toonNamenWerktMetLijstVanPassagiers() {
        List<Passagier> passagiers = List.of(
                new Passagier("Lisa Janssens", LocalDate.of(1999, 5, 5), "EP1", "lisa@mail.be"));

        assertEquals("Lisa Janssens", GeneriekeMethoden.toonNamen(passagiers));
    }

    @Test
    void toonNamenVanLegeLijstGeeftLegeString() {
        assertEquals("", GeneriekeMethoden.toonNamen(List.of()));
    }

    // ---------- mapNaarString: Map<?, ?> ----------

    @Test
    void mapNaarStringVolgtDeVolgordeVanDeTreeMap() {
        Map<String, Long> map = new TreeMap<>(Map.of("KLM", 1L, "Brussels Airlines", 3L));

        assertEquals("Brussels Airlines: 3\nKLM: 1", GeneriekeMethoden.mapNaarString(map));
    }

    @Test
    void legeMapGeeftLegeString() {
        assertEquals("", GeneriekeMethoden.mapNaarString(Map.of()));
    }
}
