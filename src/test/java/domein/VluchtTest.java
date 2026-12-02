package domein;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.beans.PropertyChangeEvent;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/*
 * Unit tests van Vlucht: constructor, sleutel, Observer en boekingsregels.
 * Geen databank nodig: we werken met gewone Java-objecten (JPA doet hier niets).
 */
class VluchtTest {

    private static final LocalDateTime VERTREK = LocalDateTime.of(2026, 12, 1, 9, 30);

    // TEST FIXTURE: in elke @Test nodig, dus private attributen die in @BeforeEach
    // opnieuw aangemaakt worden. Zo is elke test onafhankelijk van de andere.
    private Luchtvaartmaatschappij sn;
    private Vliegtuig klein;
    private Luchthaven bru;
    private Luchthaven lhr;
    private Vlucht vlucht;
    private Passagier lisa;
    private Passagier tom;
    private Passagier jana;
    private Piloot jan;

    @BeforeEach
    void setUp() {
        sn = new Luchtvaartmaatschappij("Brussels Airlines", "SN");
        klein = new Vliegtuig("OO-TST", "Testtoestel", ToestelType.REGIONAAL, 2, sn); // 2 plaatsen!
        bru = new Luchthaven("BRU", "Brussels Airport", "Zaventem");
        lhr = new Luchthaven("LHR", "Heathrow", "Londen");
        vlucht = new Vlucht("SN123", VERTREK, sn, klein, bru, lhr);
        lisa = new Passagier("Lisa Janssens", LocalDate.of(1999, 5, 5), "EP1", "lisa@mail.be");
        tom = new Passagier("Tom Maes", LocalDate.of(1990, 1, 30), "EP2", "tom@mail.be");
        jana = new Passagier("Jana Peeters", LocalDate.of(2001, 9, 12), "EP3", "jana@mail.be");
        jan = new Piloot("Jan Peeters", LocalDate.of(1980, 3, 14), "BE-001", 12000);
    }

    // hulpmethode: vermijdt dubbele code in de testen
    private Boeking boek(Passagier passagier, String stoel) {
        return new Boeking(vlucht, passagier, stoel, Klasse.ECONOMY, new BigDecimal("100.00"));
    }

    // ---------- constructor en sleutel ----------

    @Test
    void nieuweVluchtHeeftStatusGepland() {
        assertEquals(VluchtStatus.GEPLAND, vlucht.getStatus());
    }

    @Test
    void nieuweVluchtStaatInDeLijstVanDeMaatschappij() {
        // controleert dat de inverse side (Maatschappij.vluchten) consistent is
        assertTrue(sn.getVluchten().contains(vlucht));
    }

    @Test
    void sleutelBestaatUitVluchtnummerEnDatum() {
        assertEquals("SN123_2026-12-01", vlucht.getSleutel());
    }

    // null, "" en enkel witruimte: ongeldige Strings (JUNIT.pdf: "Wat te testen (Strings)")
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void ongeldigVluchtnummerGeeftException(String nummer) {
        assertThrows(IllegalArgumentException.class,
                () -> new Vlucht(nummer, VERTREK, sn, klein, bru, lhr));
    }

    @Test
    void zelfdeVertrekEnAankomstGeeftException() {
        assertThrows(IllegalArgumentException.class,
                () -> new Vlucht("SN124", VERTREK, sn, klein, bru, bru));
    }

    @Test
    void vliegtuigVanAndereMaatschappijGeeftException() {
        Luchtvaartmaatschappij kl = new Luchtvaartmaatschappij("KLM", "KL");
        assertThrows(IllegalArgumentException.class,
                () -> new Vlucht("KL100", VERTREK, kl, klein, bru, lhr));
    }

    // ---------- Observer ----------

    @Test
    void geldigeStatuswijzigingVerwittigtDeListener() {
        // De listener is hier een lambda die elk event in een lijst stopt.
        // events::add is een methodereferentie: (evt) -> events.add(evt)
        List<PropertyChangeEvent> events = new ArrayList<>();
        vlucht.addPropertyChangeListener(events::add);

        vlucht.setStatus(VluchtStatus.BOARDING);

        assertEquals(1, events.size());
        assertEquals("status", events.getFirst().getPropertyName());
        assertEquals(VluchtStatus.GEPLAND, events.getFirst().getOldValue());
        assertEquals(VluchtStatus.BOARDING, events.getFirst().getNewValue());
    }

    @Test
    void ongeldigeStatuswijzigingVerwittigtNiemandEnWijzigtNiets() {
        List<PropertyChangeEvent> events = new ArrayList<>();
        vlucht.addPropertyChangeListener(events::add);

        assertThrows(IllegalArgumentException.class, () -> vlucht.setStatus(VluchtStatus.GELAND));

        assertTrue(events.isEmpty());
        assertEquals(VluchtStatus.GEPLAND, vlucht.getStatus());
    }

    // ---------- boekingsregels ----------

    /*
     * @MethodSource: de testgevallen komen uit een static methode die een
     * Stream<Arguments> teruggeeft. Elk Arguments-object is één testgeval en mag
     * OBJECTEN bevatten (hier een List), wat met @CsvSource niet kan.
     * Elk pad is een geldige reeks statuswijzigingen naar een NIET-boekbare status.
     */
    private static Stream<Arguments> padenNaarNietBoekbareStatus() {
        return Stream.of(
                Arguments.of(List.of(VluchtStatus.BOARDING)),
                Arguments.of(List.of(VluchtStatus.BOARDING, VluchtStatus.VERTROKKEN)),
                Arguments.of(List.of(VluchtStatus.BOARDING, VluchtStatus.VERTROKKEN, VluchtStatus.GELAND)),
                Arguments.of(List.of(VluchtStatus.GEANNULEERD)),
                Arguments.of(List.of(VluchtStatus.VERTRAAGD, VluchtStatus.GEANNULEERD))
        );
    }

    @ParameterizedTest
    @MethodSource("padenNaarNietBoekbareStatus")
    void boekenOpNietBoekbareVluchtKanNiet(List<VluchtStatus> pad) {
        pad.forEach(vlucht::setStatus);

        assertThrows(IllegalArgumentException.class, () -> boek(lisa, "1A"));
        assertTrue(vlucht.getBoekingen().isEmpty());
    }

    @ParameterizedTest
    @EnumSource(value = VluchtStatus.class, names = {"GEPLAND", "VERTRAAGD"})
    void boekenOpBoekbareVluchtLukt(VluchtStatus status) {
        if (status != VluchtStatus.GEPLAND) {
            vlucht.setStatus(status);
        }

        Boeking boeking = boek(lisa, "1A");

        assertEquals(1, vlucht.getBoekingen().size());
        assertTrue(vlucht.getBoekingen().contains(boeking)); // inverse side consistent
    }

    @Test
    void volleVluchtKanNietMeerGeboektWorden() {
        boek(lisa, "1A");
        boek(tom, "1B"); // capaciteit 2 bereikt (grenswaarde)

        assertThrows(IllegalArgumentException.class, () -> boek(jana, "1C"));
        assertEquals(2, vlucht.getBoekingen().size());
    }

    // ook kleine letters en spaties moeten als dezelfde stoel herkend worden
    @ParameterizedTest
    @ValueSource(strings = {"1A", "1a", " 1A "})
    void bezetteStoelKanNietOpnieuwGeboektWorden(String stoel) {
        boek(lisa, "1A");

        assertThrows(IllegalArgumentException.class, () -> boek(tom, stoel));
    }

    @Test
    void stoelWijzigenNaarBezetteStoelKanNiet() {
        boek(lisa, "1A");
        Boeking vanTom = boek(tom, "1B");

        assertThrows(IllegalArgumentException.class, () -> vanTom.wijzigStoelnummer("1A"));
        assertEquals("1B", vanTom.getStoelnummer());
    }

    @Test
    void stoelWijzigenNaarVrijeStoelLukt() {
        Boeking vanLisa = boek(lisa, "1A");

        vanLisa.wijzigStoelnummer("2c");

        assertEquals("2C", vanLisa.getStoelnummer());
    }

    // ---------- bemanning ----------

    @Test
    void dezelfdePilootTweeKeerToevoegenKanNiet() {
        vlucht.voegPilootToe(jan);

        assertThrows(IllegalArgumentException.class, () -> vlucht.voegPilootToe(jan));
        assertEquals(1, vlucht.getPiloten().size());
    }
}
