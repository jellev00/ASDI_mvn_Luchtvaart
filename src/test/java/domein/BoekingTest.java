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

class BoekingTest {

    private Vlucht vlucht;
    private Passagier lisa;

    @BeforeEach
    void setUp() {
        Luchtvaartmaatschappij sn = new Luchtvaartmaatschappij("Brussels Airlines", "SN");
        Vliegtuig a320 = new Vliegtuig("OO-SNA", "Airbus A320", ToestelType.SMALLBODY, 180, sn);
        Luchthaven bru = new Luchthaven("BRU", "Brussels Airport", "Zaventem");
        Luchthaven lhr = new Luchthaven("LHR", "Heathrow", "Londen");
        vlucht = new Vlucht("SN123", LocalDateTime.of(2026, 12, 1, 9, 30), sn, a320, bru, lhr);
        lisa = new Passagier("Lisa Janssens", LocalDate.of(1999, 5, 5), "EP1", "lisa@mail.be");
    }

    @Test
    void geldigeBoekingKomtBijDeVluchtEnStoelInHoofdletters() {
        Boeking boeking = new Boeking(vlucht, lisa, "12a", Klasse.BUSINESS, new BigDecimal("349.00"));

        assertEquals("12A", boeking.getStoelnummer());
        assertTrue(vlucht.getBoekingen().contains(boeking));
    }

    /*
     * Grenswaarde 0 en een negatieve waarde, plus null (@NullSource).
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

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" "})
    void ongeldigStoelnummerGeeftException(String stoel) {
        assertThrows(IllegalArgumentException.class,
                () -> new Boeking(vlucht, lisa, stoel, Klasse.ECONOMY, new BigDecimal("100.00")));
    }

    @Test
    void klasseIsVerplicht() {
        assertThrows(IllegalArgumentException.class,
                () -> new Boeking(vlucht, lisa, "12A", null, new BigDecimal("100.00")));
    }
}
