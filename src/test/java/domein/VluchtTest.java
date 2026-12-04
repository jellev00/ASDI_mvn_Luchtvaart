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

/**
 * Unit tests van Vlucht: constructor, sleutel, Observer en boekingsregels.
 * Zonder Mockito: Vlucht, Boeking, Piloot, ... zijn gewone Java-objecten, geen
 * databank nodig, dus geen mocks om te trainen.
 */
class VluchtTest {

    private static final LocalDateTime VERTREK = LocalDateTime.of(2026, 12, 1, 9, 30);

    // test fixture: in elke @Test nodig, dus private attributen die in @BeforeEach
    // opnieuw aangemaakt worden, zodat elke test onafhankelijk van de andere is
    private Luchtvaartmaatschappij sn;
    private Vliegtuig klein;
    private Luchthaven bru;
    private Luchthaven lhr;
    private Vlucht vlucht;
    private Passagier lisa;
    private Passagier tom;
    private Passagier jana;
    private Piloot jan;

    /**
     * Maakt voor elke test een nieuwe maatschappij, een klein vliegtuig (2
     * plaatsen, voor de volle-vlucht-tests), twee luchthavens, een geplande
     * vlucht en drie passagiers plus één piloot aan.
     */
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

    /**
     * Boekt een stoel voor passagier op de testvlucht; vermijdt dubbele code
     * in de testen hieronder.
     */
    private Boeking boek(Passagier passagier, String stoel) {
        return new Boeking(vlucht, passagier, stoel, Klasse.ECONOMY, new BigDecimal("100.00"));
    }

    // ---------- constructor en sleutel ----------

    /**
     * Gegeven een nieuwe vlucht, dan is haar status GEPLAND.
     */
    @Test
    void nieuweVluchtHeeftStatusGepland() {
        assertEquals(VluchtStatus.GEPLAND, vlucht.getStatus());
    }

    /**
     * Gegeven een nieuwe vlucht, dan staat ze ook in de lijst van haar
     * maatschappij: de inverse side (Maatschappij.vluchten) is consistent.
     */
    @Test
    void nieuweVluchtStaatInDeLijstVanDeMaatschappij() {
        assertTrue(sn.getVluchten().contains(vlucht));
    }

    /**
     * Gegeven een vlucht, dan bestaat haar sleutel uit vluchtnummer en datum.
     */
    @Test
    void sleutelBestaatUitVluchtnummerEnDatum() {
        assertEquals("SN123_2026-12-01", vlucht.getSleutel());
    }

    /**
     * Wanneer het vluchtnummer null, leeg of enkel witruimte is, dan gooit de
     * constructor een IllegalArgumentException.
     */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void ongeldigVluchtnummerGeeftException(String nummer) {
        assertThrows(IllegalArgumentException.class,
                () -> new Vlucht(nummer, VERTREK, sn, klein, bru, lhr));
    }

    /**
     * Wanneer vertrek- en aankomstluchthaven dezelfde luchthaven zijn, dan
     * gooit de constructor een IllegalArgumentException.
     */
    @Test
    void zelfdeVertrekEnAankomstGeeftException() {
        assertThrows(IllegalArgumentException.class,
                () -> new Vlucht("SN124", VERTREK, sn, klein, bru, bru));
    }

    /**
     * Wanneer het vliegtuig bij een andere maatschappij hoort dan de
     * opgegeven maatschappij, dan gooit de constructor een IllegalArgumentException.
     */
    @Test
    void vliegtuigVanAndereMaatschappijGeeftException() {
        Luchtvaartmaatschappij kl = new Luchtvaartmaatschappij("KLM", "KL");
        assertThrows(IllegalArgumentException.class,
                () -> new Vlucht("KL100", VERTREK, kl, klein, bru, lhr));
    }

    // ---------- Observer ----------

    /**
     * Wanneer de status geldig wijzigt, dan verwittigt de Observer de
     * geregistreerde listener met de property "status" en de oude en nieuwe waarde.
     * De listener is hier een methodereferentie events::add, die elk event in
     * een lijst stopt.
     */
    @Test
    void geldigeStatuswijzigingVerwittigtDeListener() {
        List<PropertyChangeEvent> events = new ArrayList<>();
        vlucht.addPropertyChangeListener(events::add);

        vlucht.setStatus(VluchtStatus.BOARDING);

        assertEquals(1, events.size());
        assertEquals("status", events.getFirst().getPropertyName());
        assertEquals(VluchtStatus.GEPLAND, events.getFirst().getOldValue());
        assertEquals(VluchtStatus.BOARDING, events.getFirst().getNewValue());
    }

    /**
     * Wanneer de statuswijziging ongeldig is, dan gooit setStatus een
     * exception VOOR de status wijzigt: de listener wordt niet verwittigd en
     * de status blijft ongewijzigd.
     */
    @Test
    void ongeldigeStatuswijzigingVerwittigtNiemandEnWijzigtNiets() {
        List<PropertyChangeEvent> events = new ArrayList<>();
        vlucht.addPropertyChangeListener(events::add);

        assertThrows(IllegalArgumentException.class, () -> vlucht.setStatus(VluchtStatus.GELAND));

        assertTrue(events.isEmpty());
        assertEquals(VluchtStatus.GEPLAND, vlucht.getStatus());
    }

    // ---------- boekingsregels ----------

    /**
     * Levert reeksen statuswijzigingen die elk uitkomen op een status waarop
     * niet meer geboekt kan worden. @MethodSource laat toe dat elk testgeval
     * (een Arguments-object) een List als argument bevat, wat met @CsvSource niet kan.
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

    /**
     * Gegeven een vlucht die via pad naar een niet-boekbare status overgaat,
     * dan gooit een nieuwe boeking een IllegalArgumentException en blijft de
     * boekingenlijst leeg.
     */
    @ParameterizedTest
    @MethodSource("padenNaarNietBoekbareStatus")
    void boekenOpNietBoekbareVluchtKanNiet(List<VluchtStatus> pad) {
        pad.forEach(vlucht::setStatus);

        assertThrows(IllegalArgumentException.class, () -> boek(lisa, "1A"));
        assertTrue(vlucht.getBoekingen().isEmpty());
    }

    /**
     * Gegeven een vlucht met status GEPLAND of VERTRAAGD, dan lukt een
     * nieuwe boeking en staat ze in de boekingenlijst van de vlucht (inverse side consistent).
     */
    @ParameterizedTest
    @EnumSource(value = VluchtStatus.class, names = {"GEPLAND", "VERTRAAGD"})
    void boekenOpBoekbareVluchtLukt(VluchtStatus status) {
        if (status != VluchtStatus.GEPLAND) {
            vlucht.setStatus(status);
        }

        Boeking boeking = boek(lisa, "1A");

        assertEquals(1, vlucht.getBoekingen().size());
        assertTrue(vlucht.getBoekingen().contains(boeking));
    }

    /**
     * Gegeven een vlucht met capaciteit 2 waarop al 2 boekingen staan
     * (grenswaarde), dan gooit een derde boeking een IllegalArgumentException.
     */
    @Test
    void volleVluchtKanNietMeerGeboektWorden() {
        boek(lisa, "1A");
        boek(tom, "1B");

        assertThrows(IllegalArgumentException.class, () -> boek(jana, "1C"));
        assertEquals(2, vlucht.getBoekingen().size());
    }

    /**
     * Gegeven een bezette stoel "1A", dan gooit een nieuwe boeking op
     * dezelfde stoel (ook in kleine letters of met spaties) een IllegalArgumentException.
     */
    @ParameterizedTest
    @ValueSource(strings = {"1A", "1a", " 1A "})
    void bezetteStoelKanNietOpnieuwGeboektWorden(String stoel) {
        boek(lisa, "1A");

        assertThrows(IllegalArgumentException.class, () -> boek(tom, stoel));
    }

    /**
     * Gegeven twee boekingen op stoel "1A" en "1B", dan gooit het wijzigen
     * van de tweede boeking naar de al bezette stoel "1A" een
     * IllegalArgumentException en blijft haar stoelnummer ongewijzigd.
     */
    @Test
    void stoelWijzigenNaarBezetteStoelKanNiet() {
        boek(lisa, "1A");
        Boeking vanTom = boek(tom, "1B");

        assertThrows(IllegalArgumentException.class, () -> vanTom.wijzigStoelnummer("1A"));
        assertEquals("1B", vanTom.getStoelnummer());
    }

    /**
     * Gegeven een boeking op stoel "1A", dan lukt het wijzigen naar de vrije
     * stoel "2c" en wordt het stoelnummer in hoofdletters opgeslagen.
     */
    @Test
    void stoelWijzigenNaarVrijeStoelLukt() {
        Boeking vanLisa = boek(lisa, "1A");

        vanLisa.wijzigStoelnummer("2c");

        assertEquals("2C", vanLisa.getStoelnummer());
    }

    // ---------- bemanning ----------

    /**
     * Gegeven een piloot die al in de bemanning zit, dan gooit een tweede
     * voegPilootToe voor dezelfde piloot een IllegalArgumentException en
     * blijft de bemanning op 1 piloot staan.
     */
    @Test
    void dezelfdePilootTweeKeerToevoegenKanNiet() {
        vlucht.voegPilootToe(jan);

        assertThrows(IllegalArgumentException.class, () -> vlucht.voegPilootToe(jan));
        assertEquals(1, vlucht.getPiloten().size());
    }
}
