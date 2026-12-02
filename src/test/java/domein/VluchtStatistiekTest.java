package domein;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/*
 * Test van de Map-verwerkingen. Geen Mockito nodig: de methoden krijgen gewone lijsten.
 *
 * Testdata:
 *   SN123 BRU->LHR 01/12 09:30  vliegtuig 4 plaatsen   2 boekingen  -> 50 %
 *   SN123 BRU->LHR 02/12 09:30  vliegtuig 4 plaatsen   0 boekingen  ->  0 %
 *   SN501 BRU->JFK 01/12 11:00  vliegtuig 4 plaatsen   1 boeking    -> 25 %
 *   KL100 AMS->BRU 01/12 07:15  vliegtuig 2 plaatsen   0 boekingen  ->  0 %
 */
class VluchtStatistiekTest {

    private Vlucht sn123dag1;
    private Vlucht sn123dag2;
    private Vlucht sn501;
    private Vlucht kl100;
    private List<Vlucht> vluchten;
    private List<Boeking> boekingen;

    @BeforeEach
    void setUp() {
        Luchtvaartmaatschappij sn = new Luchtvaartmaatschappij("Brussels Airlines", "SN");
        Luchtvaartmaatschappij kl = new Luchtvaartmaatschappij("KLM", "KL");
        Vliegtuig snToestel = new Vliegtuig("OO-TST", "Testtoestel", ToestelType.REGIONAAL, 4, sn);
        Vliegtuig klToestel = new Vliegtuig("PH-TST", "Testtoestel", ToestelType.REGIONAAL, 2, kl);
        Luchthaven bru = new Luchthaven("BRU", "Brussels Airport", "Zaventem");
        Luchthaven lhr = new Luchthaven("LHR", "Heathrow", "Londen");
        Luchthaven jfk = new Luchthaven("JFK", "John F. Kennedy", "New York");
        Luchthaven ams = new Luchthaven("AMS", "Schiphol", "Amsterdam");

        // bewust NIET in volgorde van vertrektijd: de verwerkingen moeten zelf sorteren
        sn123dag2 = new Vlucht("SN123", LocalDateTime.of(2026, 12, 2, 9, 30), sn, snToestel, bru, lhr);
        sn501 = new Vlucht("SN501", LocalDateTime.of(2026, 12, 1, 11, 0), sn, snToestel, bru, jfk);
        sn123dag1 = new Vlucht("SN123", LocalDateTime.of(2026, 12, 1, 9, 30), sn, snToestel, bru, lhr);
        kl100 = new Vlucht("KL100", LocalDateTime.of(2026, 12, 1, 7, 15), kl, klToestel, ams, bru);
        vluchten = List.of(sn123dag2, sn501, sn123dag1, kl100);

        Passagier lisa = new Passagier("Lisa Janssens", LocalDate.of(1999, 5, 5), "EP1", "lisa@mail.be");
        Passagier tom = new Passagier("Tom Maes", LocalDate.of(1990, 1, 30), "EP2", "tom@mail.be");
        boekingen = new ArrayList<>();
        boekingen.add(new Boeking(sn123dag1, lisa, "1A", Klasse.ECONOMY, new BigDecimal("129.99")));
        boekingen.add(new Boeking(sn123dag1, tom, "1B", Klasse.BUSINESS, new BigDecimal("349.00")));
        boekingen.add(new Boeking(sn501, lisa, "2A", Klasse.ECONOMY, new BigDecimal("89.50")));
    }

    // ---------- groupingBy + counting ----------

    @Test
    void aantalVluchtenPerMaatschappij() {
        Map<String, Long> resultaat = VluchtStatistiek.aantalVluchtenPerMaatschappij(vluchten);

        // Map.equals vergelijkt de koppels, ongeacht de implementatie (TreeMap vs Map.of)
        assertEquals(Map.of("Brussels Airlines", 3L, "KLM", 1L), resultaat);
        // TreeMap: de sleutels staan alfabetisch
        assertEquals(List.of("Brussels Airlines", "KLM"), new ArrayList<>(resultaat.keySet()));
    }

    @Test
    void legeLijstGeeftLegeMap() {
        assertTrue(VluchtStatistiek.aantalVluchtenPerMaatschappij(List.of()).isEmpty());
    }

    // ---------- toMap met merge-functie ----------

    @Test
    void vroegsteVluchtPerNummerHoudtDeVroegsteBijDubbels() {
        Map<String, Vlucht> resultaat = VluchtStatistiek.vroegsteVluchtPerNummer(vluchten);

        assertEquals(3, resultaat.size()); // SN123 komt maar één keer voor als sleutel
        // assertSame: precies HETZELFDE object (niet enkel equals)
        assertSame(sn123dag1, resultaat.get("SN123"));
        assertSame(sn501, resultaat.get("SN501"));
        assertSame(kl100, resultaat.get("KL100"));
    }

    // ---------- toMap zonder merge-functie ----------

    @Test
    void bezettingsgraadPerVlucht() {
        Map<String, Double> resultaat = VluchtStatistiek.bezettingsgraadPerVlucht(vluchten);

        assertEquals(4, resultaat.size()); // sleutel met datum is uniek: geen botsing
        // doubles vergelijk je met een delta (maximaal toegelaten verschil)
        assertEquals(0.50, resultaat.get("SN123_2026-12-01"), 0.0001);
        assertEquals(0.00, resultaat.get("SN123_2026-12-02"), 0.0001);
        assertEquals(0.25, resultaat.get("SN501_2026-12-01"), 0.0001);
        assertEquals(0.00, resultaat.get("KL100_2026-12-01"), 0.0001);
    }

    // Vlucht.getBezettingsgraad met grenswaarden: leeg (0) en vol (1)
    @ParameterizedTest
    @CsvSource({"0, 0.0", "1, 0.5", "2, 1.0"})
    void bezettingsgraadVanEenVlucht(int aantalBoekingen, double verwacht) {
        for (int i = 0; i < aantalBoekingen; i++) {
            Passagier p = new Passagier("Passagier " + i, LocalDate.of(2000, 1, 1), "P" + i, "p" + i + "@mail.be");
            new Boeking(kl100, p, "1" + (char) ('A' + i), Klasse.ECONOMY, new BigDecimal("50.00"));
        }

        assertEquals(verwacht, kl100.getBezettingsgraad(), 0.0001); // kl100 heeft 2 plaatsen
    }

    // ---------- toMap met BigDecimal::add ----------

    @Test
    void omzetPerKlasseTeltPrijzenVanDezelfdeKlasseOp() {
        Map<Klasse, BigDecimal> resultaat = VluchtStatistiek.omzetPerKlasse(boekingen);

        assertEquals(new BigDecimal("219.49"), resultaat.get(Klasse.ECONOMY)); // 129.99 + 89.50
        assertEquals(new BigDecimal("349.00"), resultaat.get(Klasse.BUSINESS));
        assertEquals(2, resultaat.size()); // FIRST komt niet voor
        // TreeMap met enum: volgorde van declaratie, niet alfabetisch
        assertEquals(List.of(Klasse.ECONOMY, Klasse.BUSINESS), new ArrayList<>(resultaat.keySet()));
    }

    // ---------- groupingBy + entrySet -> String ----------

    @Test
    void vertrekkenPerLuchthavenAlsTekst() {
        String verwacht = """
                AMS: KL100
                BRU: SN123, SN501, SN123""";

        assertEquals(verwacht, VluchtStatistiek.vertrekkenPerLuchthaven(vluchten));
    }

    @Test
    void vertrekkenVanLegeLijstGeeftLegeString() {
        assertEquals("", VluchtStatistiek.vertrekkenPerLuchthaven(List.of()));
    }
}
