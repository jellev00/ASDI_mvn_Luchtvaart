package domein;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import repository.BoekingDao;
import repository.LuchthavenDao;
import repository.PersoonDao;
import repository.VliegtuigDao;
import repository.VluchtDao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/*
 * Test van de DomeinController ZONDER databank.
 * De 5 DAO's zijn mocks: wij bepalen wat ze teruggeven (when/thenReturn) en we
 * controleren achteraf welke methoden opgeroepen werden (verify).
 *
 * Elke test volgt de 4 stappen uit info_Mockito.pdf:
 *   1. mock trainen   2. echte methode oproepen   3. assertions   4. verify
 */
@ExtendWith(MockitoExtension.class) // JUnit uitbreiden met Mockito: maakt de mocks aan
class DomeinControllerTest {

    @Mock
    private VluchtDao vluchtRepo;
    @Mock
    private BoekingDao boekingRepo;
    @Mock
    private VliegtuigDao vliegtuigRepo;
    @Mock
    private LuchthavenDao luchthavenRepo;
    @Mock
    private PersoonDao persoonRepo;

    // Het ECHTE object dat we testen. Mockito roept de grootste constructor op
    // (constructor injection) en geeft daar de 5 mocks aan mee, elk op type.
    @InjectMocks
    private DomeinController dc;

    private static final LocalDateTime VERTREK = LocalDateTime.of(2026, 12, 1, 9, 30);
    private static final String SLEUTEL = "SN123_2026-12-01";

    // echte domeinobjecten: die geven de mocks terug
    private Luchtvaartmaatschappij sn;
    private Vliegtuig a320;
    private Luchthaven bru;
    private Luchthaven lhr;
    private Vlucht vlucht;
    private Passagier lisa;

    @BeforeEach
    void setUp() {
        sn = new Luchtvaartmaatschappij("Brussels Airlines", "SN");
        a320 = new Vliegtuig("OO-SNA", "Airbus A320", ToestelType.SMALLBODY, 180, sn);
        bru = new Luchthaven("BRU", "Brussels Airport", "Zaventem");
        lhr = new Luchthaven("LHR", "Heathrow", "Londen");
        vlucht = new Vlucht("SN123", VERTREK, sn, a320, bru, lhr);
        lisa = new Passagier("Lisa Janssens", LocalDate.of(1999, 5, 5), "EP1234567", "lisa@mail.be");
    }

    // =================== CRUD Vlucht ===================

    @Test
    void maakVluchtLukt() {
        // 1. mock trainen
        when(vluchtRepo.geefVluchtenMetNummer("SN999")).thenReturn(List.of()); // nog geen SN999
        when(vliegtuigRepo.geefVliegtuig("OO-SNA")).thenReturn(a320);
        when(luchthavenRepo.geefLuchthaven("BRU")).thenReturn(bru);
        when(luchthavenRepo.geefLuchthaven("LHR")).thenReturn(lhr);

        // 2. echte methode (met spaties en kleine letters: moet genormaliseerd worden)
        String sleutel = dc.maakVlucht(" sn999 ", LocalDateTime.of(2026, 12, 24, 14, 0),
                "OO-SNA", "BRU", "LHR");

        // 3. assertions
        assertEquals("SN999_2026-12-24", sleutel);

        // 4. verify. any(Vlucht.class): het nieuwe Vlucht-object wordt IN de methode
        // gemaakt, de test kent die referentie dus niet. any aanvaardt elke Vlucht.
        verify(vluchtRepo).insert(any(Vlucht.class));
        verify(vluchtRepo).commitTransaction();
    }

    @Test
    void dubbeleVluchtWordtNietAangemaakt() {
        when(vluchtRepo.geefVluchtenMetNummer("SN123")).thenReturn(List.of(vlucht));
        /*
         * lenient (Mockito.pdf, slide 17-18): we trainen deze methode, maar in dit
         * scenario mag ze NIET opgeroepen worden. Zonder lenient klaagt Mockito over
         * een "unnecessary stubbing". Hieronder controleren we met times(0) dat de
         * controller het vliegtuig niet eens opzoekt als de vlucht al bestaat.
         */
        lenient().when(vliegtuigRepo.geefVliegtuig("OO-SNA")).thenReturn(a320);

        assertThrows(IllegalArgumentException.class,
                () -> dc.maakVlucht("SN123", VERTREK.plusHours(5), "OO-SNA", "BRU", "LHR"));

        verify(vliegtuigRepo, times(0)).geefVliegtuig("OO-SNA");
        verify(vluchtRepo, times(0)).startTransaction();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" "})
    void ongeldigeSleutelRaadpleegtDeDatabankNiet(String sleutel) {
        assertThrows(IllegalArgumentException.class, () -> dc.verwijderVlucht(sleutel));

        verify(vluchtRepo, times(0)).findAll();
    }

    @Test
    void vluchtZonderBoekingenWordtVerwijderd() {
        when(vluchtRepo.findAll()).thenReturn(List.of(vlucht));

        dc.verwijderVlucht(SLEUTEL);

        verify(vluchtRepo).delete(vlucht);
        verify(vluchtRepo).commitTransaction();
        assertFalse(sn.getVluchten().contains(vlucht)); // inverse side bijgewerkt
    }

    @Test
    void vluchtMetBoekingenWordtNietVerwijderd() {
        new Boeking(vlucht, lisa, "12A", Klasse.ECONOMY, new BigDecimal("129.99"));
        when(vluchtRepo.findAll()).thenReturn(List.of(vlucht));

        assertThrows(IllegalArgumentException.class, () -> dc.verwijderVlucht(SLEUTEL));

        // het belangrijkste: delete werd NOOIT opgeroepen
        verify(vluchtRepo, times(0)).delete(vlucht);
        verify(vluchtRepo, times(0)).startTransaction();
    }

    @Test
    void onbestaandeVluchtVerwijderenGeeftException() {
        when(vluchtRepo.findAll()).thenReturn(List.of(vlucht));

        assertThrows(IllegalArgumentException.class, () -> dc.verwijderVlucht("XX000_2026-01-01"));

        verify(vluchtRepo, times(0)).delete(vlucht);
    }

    @ParameterizedTest
    @EnumSource(value = VluchtStatus.class, names = {"BOARDING", "VERTRAAGD", "GEANNULEERD"})
    void geldigeStatuswijzigingWordtBewaard(VluchtStatus nieuweStatus) {
        when(vluchtRepo.findAll()).thenReturn(List.of(vlucht));

        dc.wijzigStatus(SLEUTEL, nieuweStatus);

        assertEquals(nieuweStatus, vlucht.getStatus());
        verify(vluchtRepo).commitTransaction();
        verify(vluchtRepo, times(0)).rollbackTransaction();
    }

    @Test
    void ongeldigeStatuswijzigingGeeftRollback() {
        when(vluchtRepo.findAll()).thenReturn(List.of(vlucht));

        assertThrows(IllegalArgumentException.class, () -> dc.wijzigStatus(SLEUTEL, VluchtStatus.GELAND));

        // test van inTransactie: start, fout, rollback - en GEEN commit
        verify(vluchtRepo).startTransaction();
        verify(vluchtRepo).rollbackTransaction();
        verify(vluchtRepo, times(0)).commitTransaction();
        assertEquals(VluchtStatus.GEPLAND, vlucht.getStatus());
    }

    // =================== CRUD Boeking ===================

    @Test
    void boekenLukt() {
        when(vluchtRepo.findAll()).thenReturn(List.of(vlucht));
        when(persoonRepo.geefPassagier("EP1234567")).thenReturn(lisa);

        dc.boekVlucht(SLEUTEL, "EP1234567", "12A", Klasse.ECONOMY, new BigDecimal("129.99"));

        assertEquals(1, vlucht.getBoekingen().size());
        // hier kennen we de nieuwe boeking wel: ze zit in de lijst van de vlucht
        verify(boekingRepo).insert(vlucht.getBoekingen().getFirst());
        verify(vluchtRepo).commitTransaction();
    }

    @Test
    void boekenOpGeannuleerdeVluchtSchrijftNietsWeg() {
        vlucht.setStatus(VluchtStatus.GEANNULEERD);
        when(vluchtRepo.findAll()).thenReturn(List.of(vlucht));
        when(persoonRepo.geefPassagier("EP1234567")).thenReturn(lisa);

        assertThrows(IllegalArgumentException.class,
                () -> dc.boekVlucht(SLEUTEL, "EP1234567", "12A", Klasse.ECONOMY, new BigDecimal("129.99")));

        assertTrue(vlucht.getBoekingen().isEmpty());
        verify(vluchtRepo, times(0)).startTransaction(); // er werd zelfs geen transactie gestart
    }

    @Test
    void boekingAnnulerenVerwijdertZeOveral() {
        Boeking boeking = new Boeking(vlucht, lisa, "12A", Klasse.ECONOMY, new BigDecimal("129.99"));
        when(boekingRepo.get(1L)).thenReturn(boeking);

        dc.annuleerBoeking(1L);

        verify(boekingRepo).delete(boeking);
        verify(vluchtRepo).commitTransaction();
        assertTrue(vlucht.getBoekingen().isEmpty()); // inverse side bijgewerkt
    }

    @Test
    void onbestaandeBoekingAnnulerenGeeftException() {
        when(boekingRepo.get(99L)).thenReturn(null); // em.find geeft null als niets gevonden

        assertThrows(IllegalArgumentException.class, () -> dc.annuleerBoeking(99L));

        verify(vluchtRepo, times(0)).startTransaction();
    }

    // =================== overige ===================

    @Test
    void zoekPersonenGeeftPilotenEnPassagiers() {
        Piloot jan = new Piloot("Jan Peeters", LocalDate.of(1980, 3, 14), "BE-001", 12000);
        Passagier jana = new Passagier("Jana Peeters", LocalDate.of(2001, 9, 12), "EP3", "jana@mail.be");
        when(persoonRepo.zoekOpNaam("peeters")).thenReturn(List.of(jan, jana));

        List<String> resultaat = dc.zoekPersonen("  peeters ");

        assertEquals(List.of("Jan Peeters (Piloot)", "Jana Peeters (Passagier)"), resultaat);
        verify(persoonRepo).zoekOpNaam("peeters"); // spaties werden eerst weggehaald
    }
}
