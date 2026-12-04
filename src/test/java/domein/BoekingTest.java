package domein;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests van Boeking: geldigheidsregels en de koppeling met Vlucht.
 * Zonder Mockito: Vlucht, Boeking en Passagier zijn gewone Java-objecten,
 * geen databank nodig.
 */
class BoekingTest {

    private Vlucht vlucht;
    private Passagier lisa;

    /**
     * Maakt voor elke test een nieuwe vlucht en één passagier aan.
     */
    @BeforeEach
    void setUp() {
        Luchtvaartmaatschappij sn = new Luchtvaartmaatschappij("Brussels Airlines", "SN");
        Vliegtuig a320 = new Vliegtuig("OO-SNA", "Airbus A320", ToestelType.SMALLBODY, 180, sn);
        Luchthaven bru = new Luchthaven("BRU", "Brussels Airport", "Zaventem");
        Luchthaven lhr = new Luchthaven("LHR", "Heathrow", "Londen");
        vlucht = new Vlucht("SN123", LocalDateTime.of(2026, 12, 1, 9, 30), sn, a320, bru, lhr);
        lisa = new Passagier("Lisa Janssens", LocalDate.of(1999, 5, 5), "EP1", "lisa@mail.be");
    }

    /**
     * Gegeven geldige boekingsgegevens, dan wordt het stoelnummer in
     * hoofdletters opgeslagen en staat de boeking bij de vlucht (inverse side consistent).
     */
    @Test
    void geldigeBoekingKomtBijDeVluchtEnStoelInHoofdletters() {
        Boeking boeking = new Boeking(vlucht, lisa, "12a", Klasse.BUSINESS, new BigDecimal("349.00"));

        assertEquals("12A", boeking.getStoelnummer());
        assertTrue(vlucht.getBoekingen().contains(boeking));
    }

    /**
     * Wanneer de prijs null, 0 of negatief is (grenswaarde 0 en een
     * negatieve waarde via @NullSource en @ValueSource), dan gooit de
     * constructor een IllegalArgumentException en blijft de boekingenlijst leeg.
     * JUnit zet de Strings automatisch om naar BigDecimal (het parametertype).
     */
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"0", "0.00", "-10.50"})
    void ongeldigePrijsGeeftException(BigDecimal prijs) {
        assertThrows(IllegalArgumentException.class,
                () -> new Boeking(vlucht, lisa, "12A", Klasse.ECONOMY, prijs));
        assertTrue(vlucht.getBoekingen().isEmpty());
    }

    /**
     * Wanneer het stoelnummer null, leeg of enkel witruimte is, dan gooit de
     * constructor een IllegalArgumentException.
     */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" "})
    void ongeldigStoelnummerGeeftException(String stoel) {
        assertThrows(IllegalArgumentException.class,
                () -> new Boeking(vlucht, lisa, stoel, Klasse.ECONOMY, new BigDecimal("100.00")));
    }

    /**
     * Wanneer de klasse null is, dan gooit de constructor een IllegalArgumentException.
     */
    @Test
    void klasseIsVerplicht() {
        assertThrows(IllegalArgumentException.class,
                () -> new Boeking(vlucht, lisa, "12A", null, new BigDecimal("100.00")));
    }
}
