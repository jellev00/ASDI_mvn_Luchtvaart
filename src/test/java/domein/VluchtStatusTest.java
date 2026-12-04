package domein;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pure unit test van de enum VluchtStatus: geen dependencies, dus geen
 * Mockito nodig.
 */
class VluchtStatusTest {

    /**
     * Gegeven een paar (van, naar), dan geeft kanOvergaanNaar het verwachte
     * resultaat terug. @CsvSource: elke regel is één testgeval met 3 waarden;
     * JUnit zet de tekst automatisch om naar het type van de parameter
     * ("GEPLAND" -> VluchtStatus.GEPLAND, "true" -> boolean). De tabel test
     * zowel toegelaten (true) als verboden (false) overgangen.
     */
    @ParameterizedTest
    @CsvSource({
            "GEPLAND,    BOARDING,    true",
            "GEPLAND,    VERTRAAGD,   true",
            "GEPLAND,    GEANNULEERD, true",
            "GEPLAND,    VERTROKKEN,  false",
            "GEPLAND,    GELAND,      false",
            "VERTRAAGD,  VERTRAAGD,   true",
            "VERTRAAGD,  BOARDING,    true",
            "BOARDING,   VERTROKKEN,  true",
            "BOARDING,   GEPLAND,     false",
            "VERTROKKEN, GELAND,      true",
            "VERTROKKEN, GEANNULEERD, false",
            "GELAND,     GEPLAND,     false"
    })
    void statusovergang(VluchtStatus van, VluchtStatus naar, boolean verwacht) {
        assertEquals(verwacht, van.kanOvergaanNaar(naar));
    }

    /**
     * Gegeven een eindstatus (GELAND of GEANNULEERD), dan kan die naar geen
     * enkele andere status meer overgaan. @EnumSource met names: enkel deze
     * twee constanten worden als testgeval gebruikt.
     */
    @ParameterizedTest
    @EnumSource(value = VluchtStatus.class, names = {"GELAND", "GEANNULEERD"})
    void eindstatusKanNaarGeenEnkeleStatusMeer(VluchtStatus eindstatus) {
        assertTrue(Arrays.stream(VluchtStatus.values()).noneMatch(eindstatus::kanOvergaanNaar));
    }

    /**
     * Gegeven elke status behalve GEPLAND en VERTRAAGD, dan is isBoekbaar()
     * false. mode = EXCLUDE: alle constanten BEHALVE deze twee worden als testgeval gebruikt.
     */
    @ParameterizedTest
    @EnumSource(value = VluchtStatus.class, names = {"GEPLAND", "VERTRAAGD"},
            mode = EnumSource.Mode.EXCLUDE)
    void enkelGeplandEnVertraagdZijnBoekbaar(VluchtStatus status) {
        assertFalse(status.isBoekbaar());
    }

    /**
     * Grenswaarde: null is nooit een geldige nieuwe status, ook niet vanuit GEPLAND.
     */
    @Test
    void nullIsGeenGeldigeOvergang() {
        assertFalse(VluchtStatus.GEPLAND.kanOvergaanNaar(null));
    }
}
