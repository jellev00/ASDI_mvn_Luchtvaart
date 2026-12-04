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

/**
 * Unit tests van DomeinController, met Mockito: de 5 DAO's zijn mocks, zodat
 * de CRUD-logica getest wordt zonder echte databank. Wij bepalen wat elke
 * mock teruggeeft (when/thenReturn) en controleren achteraf welke methoden
 * erop opgeroepen werden (verify).
 * Elke test volgt dezelfde vier stappen: mock trainen, de echte methode
 * oproepen, assertions, en verify.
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

    // het ECHTE object dat getest wordt: Mockito roept de grootste constructor
    // op (constructor injection) en geeft daar de 5 mocks aan mee, elk op type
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

    /**
     * Maakt de echte domeinobjecten aan die de mocks in de tests teruggeven.
     */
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

    /**
     * Gegeven een nog onbestaand vluchtnummer, geschreven met spaties en
     * kleine letters, dan maakt maakVlucht de vlucht aan met een genormaliseerde
     * sleutel en wordt ze via insert weggeschreven binnen een gecommit te
     * transactie. any(Vlucht.class): het nieuwe Vlucht-object wordt IN de
     * methode gemaakt, de test kent die referentie dus niet; any aanvaardt elke Vlucht.
     */
    @Test
    void maakVluchtLukt() {
        // 1. mock trainen
        when(vluchtRepo.geefVluchtenMetNummer("SN999")).thenReturn(List.of()); // nog geen SN999
        when(vliegtuigRepo.geefVliegtuig("OO-SNA")).thenReturn(a320);
        when(luchthavenRepo.geefLuchthaven("BRU")).thenReturn(bru);
        when(luchthavenRepo.geefLuchthaven("LHR")).thenReturn(lhr);

        // 2. echte methode
        String sleutel = dc.maakVlucht(" sn999 ", LocalDateTime.of(2026, 12, 24, 14, 0),
                "OO-SNA", "BRU", "LHR");

        // 3. assertions
        assertEquals("SN999_2026-12-24", sleutel);

        // 4. verify
        verify(vluchtRepo).insert(any(Vlucht.class));
        verify(vluchtRepo).commitTransaction();
    }

    /**
     * Gegeven een vluchtnummer dat op deze datum al bestaat, dan gooit
     * maakVlucht een exception en wordt het vliegtuig niet eens opgezocht,
     * laat staan dat er een transactie start. lenient(): we trainen
     * vliegtuigRepo wel, maar in dit scenario mag die niet opgeroepen worden;
     * zonder lenient zou Mockito klagen over een "unnecessary stubbing".
     * times(0) controleert net dat die oproep nooit gebeurde.
     */
    @Test
    void dubbeleVluchtWordtNietAangemaakt() {
        when(vluchtRepo.geefVluchtenMetNummer("SN123")).thenReturn(List.of(vlucht));
        lenient().when(vliegtuigRepo.geefVliegtuig("OO-SNA")).thenReturn(a320);

        assertThrows(IllegalArgumentException.class,
                () -> dc.maakVlucht("SN123", VERTREK.plusHours(5), "OO-SNA", "BRU", "LHR"));

        verify(vliegtuigRepo, times(0)).geefVliegtuig("OO-SNA");
        verify(vluchtRepo, times(0)).startTransaction();
    }

    /**
     * Wanneer de sleutel null, leeg of enkel witruimte is, dan gooit
     * verwijderVlucht een exception zonder de databank te raadplegen
     * (findAll wordt nooit opgeroepen, times(0)).
     */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" "})
    void ongeldigeSleutelRaadpleegtDeDatabankNiet(String sleutel) {
        assertThrows(IllegalArgumentException.class, () -> dc.verwijderVlucht(sleutel));

        verify(vluchtRepo, times(0)).findAll();
    }

    /**
     * Gegeven een vlucht zonder boekingen, dan verwijdert verwijderVlucht ze
     * en wordt ook de inverse side (Maatschappij.vluchten) bijgewerkt.
     */
    @Test
    void vluchtZonderBoekingenWordtVerwijderd() {
        when(vluchtRepo.findAll()).thenReturn(List.of(vlucht));

        dc.verwijderVlucht(SLEUTEL);

        verify(vluchtRepo).delete(vlucht);
        verify(vluchtRepo).commitTransaction();
        assertFalse(sn.getVluchten().contains(vlucht));
    }

    /**
     * Gegeven een vlucht met een boeking, dan gooit verwijderVlucht een
     * exception en wordt delete nooit opgeroepen, noch een transactie gestart.
     */
    @Test
    void vluchtMetBoekingenWordtNietVerwijderd() {
        new Boeking(vlucht, lisa, "12A", Klasse.ECONOMY, new BigDecimal("129.99"));
        when(vluchtRepo.findAll()).thenReturn(List.of(vlucht));

        assertThrows(IllegalArgumentException.class, () -> dc.verwijderVlucht(SLEUTEL));

        verify(vluchtRepo, times(0)).delete(vlucht);
        verify(vluchtRepo, times(0)).startTransaction();
    }

    /**
     * Gegeven een sleutel die niet bij een bestaande vlucht hoort, dan gooit
     * verwijderVlucht een exception en wordt delete niet opgeroepen.
     */
    @Test
    void onbestaandeVluchtVerwijderenGeeftException() {
        when(vluchtRepo.findAll()).thenReturn(List.of(vlucht));

        assertThrows(IllegalArgumentException.class, () -> dc.verwijderVlucht("XX000_2026-01-01"));

        verify(vluchtRepo, times(0)).delete(vlucht);
    }

    /**
     * Gegeven een toegelaten nieuwe status (BOARDING, VERTRAAGD of
     * GEANNULEERD), dan past wijzigStatus de status toe en committeert de
     * transactie zonder rollback.
     */
    @ParameterizedTest
    @EnumSource(value = VluchtStatus.class, names = {"BOARDING", "VERTRAAGD", "GEANNULEERD"})
    void geldigeStatuswijzigingWordtBewaard(VluchtStatus nieuweStatus) {
        when(vluchtRepo.findAll()).thenReturn(List.of(vlucht));

        dc.wijzigStatus(SLEUTEL, nieuweStatus);

        assertEquals(nieuweStatus, vlucht.getStatus());
        verify(vluchtRepo).commitTransaction();
        verify(vluchtRepo, times(0)).rollbackTransaction();
    }

    /**
     * Gegeven een ongeldige statusovergang (GEPLAND naar GELAND), dan start
     * de transactie wel, maar wordt ze teruggedraaid (rollback) en nooit
     * gecommit, en blijft de status ongewijzigd: dit test inTransactie zelf.
     */
    @Test
    void ongeldigeStatuswijzigingGeeftRollback() {
        when(vluchtRepo.findAll()).thenReturn(List.of(vlucht));

        assertThrows(IllegalArgumentException.class, () -> dc.wijzigStatus(SLEUTEL, VluchtStatus.GELAND));

        verify(vluchtRepo).startTransaction();
        verify(vluchtRepo).rollbackTransaction();
        verify(vluchtRepo, times(0)).commitTransaction();
        assertEquals(VluchtStatus.GEPLAND, vlucht.getStatus());
    }

    // =================== CRUD Boeking ===================

    /**
     * Gegeven een boekbare vlucht en een bestaande passagier, dan maakt
     * boekVlucht de boeking aan, voegt ze toe aan de vlucht en schrijft ze
     * weg binnen een gecommit te transactie.
     */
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

    /**
     * Gegeven een geannuleerde vlucht, dan gooit boekVlucht een exception
     * voordat er zelfs een transactie gestart wordt, en blijft de
     * boekingenlijst van de vlucht leeg.
     */
    @Test
    void boekenOpGeannuleerdeVluchtSchrijftNietsWeg() {
        vlucht.setStatus(VluchtStatus.GEANNULEERD);
        when(vluchtRepo.findAll()).thenReturn(List.of(vlucht));
        when(persoonRepo.geefPassagier("EP1234567")).thenReturn(lisa);

        assertThrows(IllegalArgumentException.class,
                () -> dc.boekVlucht(SLEUTEL, "EP1234567", "12A", Klasse.ECONOMY, new BigDecimal("129.99")));

        assertTrue(vlucht.getBoekingen().isEmpty());
        verify(vluchtRepo, times(0)).startTransaction();
    }

    /**
     * Gegeven een bestaande boeking, dan verwijdert annuleerBoeking ze zowel
     * uit de databank als uit de boekingenlijst van haar vlucht (inverse side bijgewerkt).
     */
    @Test
    void boekingAnnulerenVerwijdertZeOveral() {
        Boeking boeking = new Boeking(vlucht, lisa, "12A", Klasse.ECONOMY, new BigDecimal("129.99"));
        when(boekingRepo.get(1L)).thenReturn(boeking);

        dc.annuleerBoeking(1L);

        verify(boekingRepo).delete(boeking);
        verify(vluchtRepo).commitTransaction();
        assertTrue(vlucht.getBoekingen().isEmpty());
    }

    /**
     * Gegeven een boekingsnummer dat niet bestaat (get geeft null, zoals
     * em.find bij een onbestaande sleutel), dan gooit annuleerBoeking een
     * exception zonder een transactie te starten.
     */
    @Test
    void onbestaandeBoekingAnnulerenGeeftException() {
        when(boekingRepo.get(99L)).thenReturn(null);

        assertThrows(IllegalArgumentException.class, () -> dc.annuleerBoeking(99L));

        verify(vluchtRepo, times(0)).startTransaction();
    }

    // =================== overige ===================

    /**
     * Gegeven een naam met spaties errond, dan haalt zoekPersonen zowel
     * piloten als passagiers op (polymorfe zoekopdracht) en geeft de
     * doorgegeven naam aan de DAO zonder de omringende spaties.
     */
    @Test
    void zoekPersonenGeeftPilotenEnPassagiers() {
        Piloot jan = new Piloot("Jan Peeters", LocalDate.of(1980, 3, 14), "BE-001", 12000);
        Passagier jana = new Passagier("Jana Peeters", LocalDate.of(2001, 9, 12), "EP3", "jana@mail.be");
        when(persoonRepo.zoekOpNaam("peeters")).thenReturn(List.of(jan, jana));

        List<String> resultaat = dc.zoekPersonen("  peeters ");

        assertEquals(List.of("Jan Peeters (Piloot)", "Jana Peeters (Passagier)"), resultaat);
        verify(persoonRepo).zoekOpNaam("peeters");
    }
}
