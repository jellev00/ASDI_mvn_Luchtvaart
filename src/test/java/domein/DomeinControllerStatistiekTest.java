package domein;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests van de overzichtsmethoden in DomeinController, met Mockito-mocks
 * voor de 5 DAO's. Aparte testklasse (in plaats van DomeinControllerTest
 * uitbreiden): één testklasse per onderwerp blijft overzichtelijk. De
 * rekenlogica zelf zit al in VluchtStatistiekTest; hier wordt enkel getest
 * dat de controller de juiste DAO gebruikt en het resultaat juist toont.
 */
@ExtendWith(MockitoExtension.class)
class DomeinControllerStatistiekTest {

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

    @InjectMocks
    private DomeinController dc;

    private Vlucht half;      // 2 plaatsen, 1 boeking -> 50 %
    private Vlucht kwart;     // 4 plaatsen, 1 boeking -> 25 %
    private Boeking economy;
    private Boeking business;

    /**
     * Maakt twee vluchten met gekende bezettingsgraad, hun bemanning en één
     * boeking per vlucht (telkens een andere klasse) aan.
     */
    @BeforeEach
    void setUp() {
        Luchtvaartmaatschappij sn = new Luchtvaartmaatschappij("Brussels Airlines", "SN");
        Vliegtuig klein = new Vliegtuig("OO-AAA", "Klein", ToestelType.REGIONAAL, 2, sn);
        Vliegtuig groter = new Vliegtuig("OO-BBB", "Groter", ToestelType.REGIONAAL, 4, sn);
        Luchthaven bru = new Luchthaven("BRU", "Brussels Airport", "Zaventem");
        Luchthaven lhr = new Luchthaven("LHR", "Heathrow", "Londen");
        half = new Vlucht("SN123", LocalDateTime.of(2026, 12, 1, 9, 30), sn, klein, bru, lhr);
        kwart = new Vlucht("SN501", LocalDateTime.of(2026, 12, 1, 11, 0), sn, groter, bru, lhr);

        half.voegPilootToe(new Piloot("Jan Peeters", LocalDate.of(1980, 3, 14), "BE-001", 12000));
        half.voegPilootToe(new Piloot("An Claes", LocalDate.of(1988, 7, 2), "BE-002", 6500));

        Passagier lisa = new Passagier("Lisa Janssens", LocalDate.of(1999, 5, 5), "EP1", "lisa@mail.be");
        Passagier tom = new Passagier("Tom Maes", LocalDate.of(1990, 1, 30), "EP2", "tom@mail.be");
        economy = new Boeking(half, lisa, "1A", Klasse.ECONOMY, new BigDecimal("129.99"));
        business = new Boeking(kwart, tom, "1A", Klasse.BUSINESS, new BigDecimal("349.00"));
    }

    /**
     * Gegeven twee vluchten met verschillende bezettingsgraad, dan geeft
     * geefDrukstBezetteVlucht de sleutel en het percentage van de drukste terug.
     */
    @Test
    void drukstBezetteVlucht() {
        when(vluchtRepo.findAll()).thenReturn(List.of(kwart, half));

        assertEquals("SN123_2026-12-01 (50%)", dc.geefDrukstBezetteVlucht());
        verify(vluchtRepo).findAll();
    }

    /**
     * Gegeven geen vluchten, dan geeft geefDrukstBezetteVlucht de
     * standaardmelding terug (lege Map -> lege Optional -> orElse(...)).
     */
    @Test
    void drukstBezetteVluchtZonderVluchten() {
        when(vluchtRepo.findAll()).thenReturn(List.of());

        assertEquals("er zijn geen vluchten", dc.geefDrukstBezetteVlucht());
    }

    /**
     * Gegeven boekingen in twee klassen, dan toont geefOmzetPerKlasse de
     * omzet per klasse zonder de vluchten te raadplegen: times(0) bevestigt
     * dat findAll op vluchtRepo nooit opgeroepen werd, de databank wordt niet
     * onnodig bevraagd.
     */
    @Test
    void omzetPerKlasseGebruiktEnkelDeBoekingen() {
        when(boekingRepo.findAll()).thenReturn(List.of(business, economy));

        assertEquals("ECONOMY: 129.99\nBUSINESS: 349.00", dc.geefOmzetPerKlasse());
        verify(vluchtRepo, times(0)).findAll();
    }

    /**
     * Gegeven twee vluchten van dezelfde maatschappij, dan telt
     * geefAantalVluchtenPerMaatschappij ze correct samen.
     */
    @Test
    void aantalVluchtenPerMaatschappij() {
        when(vluchtRepo.findAll()).thenReturn(List.of(half, kwart));

        assertEquals("Brussels Airlines: 2", dc.geefAantalVluchtenPerMaatschappij());
    }

    /**
     * Gegeven een vlucht met bemanning en een boeking, dan geven
     * geefBemanning en geefPassagiers elk de juiste namen terug; times(2)
     * bevestigt dat findAll op vluchtRepo één keer per oproep gebeurt.
     */
    @Test
    void bemanningEnPassagiersVanEenVlucht() {
        when(vluchtRepo.findAll()).thenReturn(List.of(half, kwart));

        assertEquals("Jan Peeters, An Claes", dc.geefBemanning("SN123_2026-12-01"));
        assertEquals("Lisa Janssens", dc.geefPassagiers("SN123_2026-12-01"));
        verify(vluchtRepo, times(2)).findAll();
    }
}
