package util;

import domein.Boeking;
import domein.Klasse;
import domein.Luchthaven;
import domein.Luchtvaartmaatschappij;
import domein.Passagier;
import domein.Piloot;
import domein.ToestelType;
import domein.Vliegtuig;
import domein.Vlucht;
import jakarta.persistence.EntityManager;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Vult de (na drop-and-create lege) databank met testdata voor een demo. Zit
 * boven de repository-laag: werkt rechtstreeks met een EntityManager in plaats
 * van met DAO's.
 * Alles gebeurt in één transactie: lukt één persist niet, dan wordt niets
 * bewaard. Er staat geen cascade op de relaties, dus moet elk object apart
 * ge-persist worden, in de juiste volgorde: eerst de objecten waarnaar
 * verwezen wordt (maatschappij, luchthaven, ...), daarna de objecten met de
 * foreign keys ernaar.
 */
public final class DataSeeder {

    private DataSeeder() {
    }

    /**
     * Maakt een vaste set maatschappijen, luchthavens, vliegtuigen, personen,
     * vluchten en boekingen aan en schrijft ze in één transactie weg.
     */
    public static void vulDatabank(EntityManager em) {
        // ---- maatschappijen ----
        Luchtvaartmaatschappij sn = new Luchtvaartmaatschappij("Brussels Airlines", "SN");
        Luchtvaartmaatschappij kl = new Luchtvaartmaatschappij("KLM", "KL");

        // ---- luchthavens ----
        Luchthaven bru = new Luchthaven("BRU", "Brussels Airport", "Zaventem");
        Luchthaven ams = new Luchthaven("AMS", "Schiphol", "Amsterdam");
        Luchthaven lhr = new Luchthaven("LHR", "Heathrow", "Londen");
        Luchthaven jfk = new Luchthaven("JFK", "John F. Kennedy", "New York");

        // ---- vliegtuigen ----
        Vliegtuig a320 = new Vliegtuig("OO-SNA", "Airbus A320", ToestelType.SMALLBODY, 180, sn);
        Vliegtuig a330 = new Vliegtuig("OO-SFB", "Airbus A330", ToestelType.WIDEBODY, 280, sn);
        Vliegtuig e190 = new Vliegtuig("PH-EZA", "Embraer 190", ToestelType.REGIONAAL, 100, kl);

        // ---- personen (overerving) ----
        Piloot jan = new Piloot("Jan Peeters", LocalDate.of(1980, 3, 14), "BE-ATPL-001", 12000);
        Piloot an = new Piloot("An Claes", LocalDate.of(1988, 7, 2), "BE-ATPL-002", 6500);
        Piloot pieter = new Piloot("Pieter de Vries", LocalDate.of(1975, 11, 20), "NL-ATPL-010", 15000);
        Passagier lisa = new Passagier("Lisa Janssens", LocalDate.of(1999, 5, 5), "EP1234567", "lisa@mail.be");
        Passagier tom = new Passagier("Tom Maes", LocalDate.of(1990, 1, 30), "EP7654321", "tom@mail.be");
        Passagier jana = new Passagier("Jana Peeters", LocalDate.of(2001, 9, 12), "EP1112223", "jana@mail.be");

        // ---- vluchten (SN123 op twee dagen: vluchtnummer is niet uniek!) ----
        Vlucht sn123a = new Vlucht("SN123", LocalDateTime.of(2026, 12, 1, 9, 30), sn, a320, bru, lhr);
        Vlucht sn123b = new Vlucht("SN123", LocalDateTime.of(2026, 12, 2, 9, 30), sn, a320, bru, lhr);
        Vlucht sn501 = new Vlucht("SN501", LocalDateTime.of(2026, 12, 1, 11, 0), sn, a330, bru, jfk);
        Vlucht kl1724 = new Vlucht("KL1724", LocalDateTime.of(2026, 12, 1, 7, 15), kl, e190, ams, bru);

        sn123a.voegPilootToe(jan);
        sn123a.voegPilootToe(an);
        sn501.voegPilootToe(jan);
        kl1724.voegPilootToe(pieter);

        // ---- boekingen ----
        Boeking b1 = new Boeking(sn123a, lisa, "12A", Klasse.ECONOMY, new BigDecimal("129.99"));
        Boeking b2 = new Boeking(sn123a, tom, "2C", Klasse.BUSINESS, new BigDecimal("349.00"));
        Boeking b3 = new Boeking(sn501, jana, "1A", Klasse.FIRST, new BigDecimal("2450.00"));
        Boeking b4 = new Boeking(kl1724, lisa, "8F", Klasse.ECONOMY, new BigDecimal("89.50"));

        em.getTransaction().begin();
        em.persist(sn);
        em.persist(kl);
        em.persist(bru);
        em.persist(ams);
        em.persist(lhr);
        em.persist(jfk);
        em.persist(a320);
        em.persist(a330);
        em.persist(e190);
        em.persist(jan);
        em.persist(an);
        em.persist(pieter);
        em.persist(lisa);
        em.persist(tom);
        em.persist(jana);
        em.persist(sn123a);
        em.persist(sn123b);
        em.persist(sn501);
        em.persist(kl1724);
        em.persist(b1);
        em.persist(b2);
        em.persist(b3);
        em.persist(b4);
        em.getTransaction().commit();
    }
}
