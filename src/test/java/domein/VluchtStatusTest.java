package domein;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/*
 * Pure unit test van de enum: geen dependencies, dus geen Mockito nodig.
 */
class VluchtStatusTest {

    /*
     * @CsvSource: elke regel is één testgeval met 3 waarden.
     * JUnit zet de tekst automatisch om naar het type van de parameter:
     * "GEPLAND" -> VluchtStatus.GEPLAND, "true" -> boolean.
     * We testen zowel toegelaten (true) als verboden (false) overgangen.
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

    // @EnumSource met names: enkel deze constanten worden gebruikt
    @ParameterizedTest
    @EnumSource(value = VluchtStatus.class, names = {"GELAND", "GEANNULEERD"})
    void eindstatusKanNaarGeenEnkeleStatusMeer(VluchtStatus eindstatus) {
        assertTrue(Arrays.stream(VluchtStatus.values()).noneMatch(eindstatus::kanOvergaanNaar));
    }

    // mode = EXCLUDE: ALLE constanten BEHALVE deze twee
    @ParameterizedTest
    @EnumSource(value = VluchtStatus.class, names = {"GEPLAND", "VERTRAAGD"},
            mode = EnumSource.Mode.EXCLUDE)
    void enkelGeplandEnVertraagdZijnBoekbaar(VluchtStatus status) {
        assertFalse(status.isBoekbaar());
    }

    // grenswaarde (technisch): null is nooit een geldige nieuwe status
    @Test
    void nullIsGeenGeldigeOvergang() {
        assertFalse(VluchtStatus.GEPLAND.kanOvergaanNaar(null));
    }
}
