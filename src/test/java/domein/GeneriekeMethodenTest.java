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

/**
 * Unit tests van GeneriekeMethoden: zonder Mockito, de methoden werken op
 * gewone Map's en List's, geen databank nodig.
 */
class GeneriekeMethodenTest {

    // ---------- sleutelMetHoogsteWaarde: <K, V extends Comparable<V>> ----------

    /**
     * Gegeven een Map&lt;String, Integer&gt;, dan geeft sleutelMetHoogsteWaarde
     * de sleutel met de grootste waarde terug. Drie tests hieronder gebruiken
     * telkens andere types (Integer, Double, BigDecimal als waarde; String en
     * enum als sleutel): dezelfde generieke methode werkt voor elk type dat
     * Comparable is, en de compiler controleert dat telkens.
     */
    @Test
    void hoogsteWaardeMetIntegers() {
        Map<String, Integer> map = Map.of("a", 1, "b", 7, "c", 3);

        assertEquals(Optional.of("b"), GeneriekeMethoden.sleutelMetHoogsteWaarde(map));
    }

    /**
     * Gegeven een Map&lt;String, Double&gt; (bv. bezettingsgraden), dan geeft
     * sleutelMetHoogsteWaarde de sleutel met de grootste waarde terug.
     */
    @Test
    void hoogsteWaardeMetDoubles() {
        Map<String, Double> map = Map.of("SN123_2026-12-01", 0.5, "SN501_2026-12-01", 0.25);

        assertEquals(Optional.of("SN123_2026-12-01"), GeneriekeMethoden.sleutelMetHoogsteWaarde(map));
    }

    /**
     * Gegeven een Map&lt;Klasse, BigDecimal&gt;, dan geeft sleutelMetHoogsteWaarde
     * de sleutel met de grootste waarde terug.
     */
    @Test
    void hoogsteWaardeMetEnumSleutelEnBigDecimal() {
        Map<Klasse, BigDecimal> map = Map.of(
                Klasse.ECONOMY, new BigDecimal("219.49"),
                Klasse.FIRST, new BigDecimal("2450.00"));

        assertEquals(Optional.of(Klasse.FIRST), GeneriekeMethoden.sleutelMetHoogsteWaarde(map));
    }

    /**
     * Grenswaarde: gegeven een Map met één (negatief) element, dan is dat
     * element meteen ook het maximum.
     */
    @Test
    void mapMetEénElement() {
        assertEquals(Optional.of("enige"), GeneriekeMethoden.sleutelMetHoogsteWaarde(Map.of("enige", -5)));
    }

    /**
     * Gegeven een lege Map, dan geeft sleutelMetHoogsteWaarde een lege Optional terug.
     */
    @Test
    void legeMapGeeftLegeOptional() {
        assertTrue(GeneriekeMethoden.sleutelMetHoogsteWaarde(new HashMap<String, Long>()).isEmpty());
    }

    /**
     * Wanneer de Map null is, dan gooit sleutelMetHoogsteWaarde een IllegalArgumentException.
     */
    @Test
    void nullMapGeeftException() {
        assertThrows(IllegalArgumentException.class,
                () -> GeneriekeMethoden.sleutelMetHoogsteWaarde((Map<String, Integer>) null));
    }

    // ---------- toonNamen: List<? extends Persoon> ----------

    /**
     * Gegeven een {@code List<Piloot>}, dan geeft toonNamen de namen
     * gescheiden door een komma terug. Dit zou niet compileren met een
     * parameter van het type {@code List<Persoon>}, enkel dankzij de upper
     * bounded wildcard {@code List<? extends Persoon>}.
     */
    @Test
    void toonNamenWerktMetLijstVanPiloten() {
        List<Piloot> piloten = List.of(
                new Piloot("Jan Peeters", LocalDate.of(1980, 3, 14), "BE-001", 12000),
                new Piloot("An Claes", LocalDate.of(1988, 7, 2), "BE-002", 6500));

        assertEquals("Jan Peeters, An Claes", GeneriekeMethoden.toonNamen(piloten));
    }

    /**
     * Gegeven een {@code List<Passagier>}, dan geeft toonNamen dezelfde
     * generieke methode toegepast op een ander subtype van Persoon.
     */
    @Test
    void toonNamenWerktMetLijstVanPassagiers() {
        List<Passagier> passagiers = List.of(
                new Passagier("Lisa Janssens", LocalDate.of(1999, 5, 5), "EP1", "lisa@mail.be"));

        assertEquals("Lisa Janssens", GeneriekeMethoden.toonNamen(passagiers));
    }

    /**
     * Gegeven een lege lijst, dan geeft toonNamen een lege String terug.
     */
    @Test
    void toonNamenVanLegeLijstGeeftLegeString() {
        assertEquals("", GeneriekeMethoden.toonNamen(List.of()));
    }

    // ---------- mapNaarString: Map<?, ?> ----------

    /**
     * Gegeven een TreeMap, dan toont mapNaarString de koppels in de volgorde
     * van de Map (hier alfabetisch).
     */
    @Test
    void mapNaarStringVolgtDeVolgordeVanDeTreeMap() {
        Map<String, Long> map = new TreeMap<>(Map.of("KLM", 1L, "Brussels Airlines", 3L));

        assertEquals("Brussels Airlines: 3\nKLM: 1", GeneriekeMethoden.mapNaarString(map));
    }

    /**
     * Gegeven een lege Map, dan geeft mapNaarString een lege String terug.
     */
    @Test
    void legeMapGeeftLegeString() {
        assertEquals("", GeneriekeMethoden.mapNaarString(Map.of()));
    }
}
