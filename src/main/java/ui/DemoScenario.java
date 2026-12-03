package ui;

import domein.DomeinController;
import domein.Klasse;
import domein.VluchtStatus;
import jakarta.persistence.EntityManager;
import util.DataSeeder;
import util.JPAUtil;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/*
 * FASE 7: dit was StartUp in fase 4-6. Bewaard als DemoScenario: voert in één keer
 * ALLE functionaliteit uit, zonder invoer. Handig op het mondeling om snel alles te tonen.
 * Het echte programma start nu via StartUp (met het consolemenu).
 *
 * De UI werkt ENKEL via de DomeinController.
 * Geen EntityManager, geen entiteiten (behalve de enums als invoerwaarden).
 * In fase 7 wordt dit een echt consolemenu.
 *
 * JDK 21: klassieke static main en System.out.println.
 */
public class DemoScenario {

    public static void main(String[] args) {
        // 1. testdata wegschrijven met een eigen, tijdelijke EntityManager
        try (EntityManager em = JPAUtil.getENTITY_MANAGER_FACTORY().createEntityManager()) {
            DataSeeder.vulDatabank(em);
        }

        DomeinController dc = new DomeinController();
        try {
            toon("Alle vluchten (READ)");
            dc.geefVluchten().forEach(System.out::println);

            toon("Observer: view registreren en status wijzigen (UPDATE)");
            dc.registreerStatusListener("SN123_2026-12-01", new VluchtStatusConsoleView("SN123_2026-12-01"));
            dc.wijzigStatus("SN123_2026-12-01", VluchtStatus.VERTRAAGD);

            toon("Nieuwe vlucht maken (CREATE)");
            String nieuw = dc.maakVlucht("SN999", LocalDateTime.of(2026, 12, 24, 14, 0),
                    "OO-SNA", "BRU", "AMS");
            System.out.println("aangemaakt: " + nieuw);

            toon("Dubbele vlucht maken: moet mislukken");
            probeer(() -> dc.maakVlucht("SN999", LocalDateTime.of(2026, 12, 24, 18, 0),
                    "OO-SNA", "BRU", "AMS"));

            toon("Boeking maken, stoel wijzigen, boekingen tonen (Boeking CRUD)");
            long id = dc.boekVlucht(nieuw, "EP7654321", "14b", Klasse.ECONOMY, new BigDecimal("75.00"));
            dc.wijzigStoel(id, "15C");
            dc.geefBoekingen(nieuw).forEach(System.out::println);

            toon("Vlucht met boeking verwijderen: moet mislukken");
            probeer(() -> dc.verwijderVlucht(nieuw));

            toon("Boeking annuleren en daarna de vlucht verwijderen (DELETE)");
            dc.annuleerBoeking(id);
            dc.verwijderVlucht(nieuw);
            dc.geefVluchten().forEach(System.out::println);

            toon("Polymorfe zoekopdracht op Persoon");
            dc.zoekPersonen("peeters").forEach(System.out::println);

            // ---------- FASE 6: overzichten ----------
            toon("Aantal vluchten per maatschappij (groupingBy + counting)");
            System.out.println(dc.geefAantalVluchtenPerMaatschappij());

            toon("Vroegste vlucht per vluchtnummer (toMap met merge-functie)");
            System.out.println(dc.geefVroegsteVluchtPerNummer());

            toon("Drukst bezette vlucht (toMap + generieke methode via entrySet)");
            System.out.println(dc.geefDrukstBezetteVlucht());

            toon("Vertrekken per luchthaven (Map -> String)");
            System.out.println(dc.geefVertrekkenPerLuchthaven());

            toon("Omzet per klasse (toMap met BigDecimal::add)");
            System.out.println(dc.geefOmzetPerKlasse());

            toon("Bemanning en passagiers van SN123_2026-12-01 (wildcard)");
            System.out.println("piloten:    " + dc.geefBemanning("SN123_2026-12-01"));
            System.out.println("passagiers: " + dc.geefPassagiers("SN123_2026-12-01"));

            toon("Onbestaande luchthaven: moet mislukken");
            probeer(() -> dc.maakVlucht("SN777", LocalDateTime.of(2026, 12, 30, 8, 0),
                    "OO-SNA", "BRU", "XXX"));
        } finally {
            dc.sluit(); // sluit de gedeelde EntityManager en de factory
        }
    }

    private static void toon(String titel) {
        System.out.printf("%n=== %s ===%n", titel);
    }

    // voert een actie uit waarvan we een fout verwachten en toont de foutmelding
    private static void probeer(Runnable actie) {
        try {
            actie.run();
            System.out.println("!! geen fout, dat was niet verwacht");
        } catch (IllegalArgumentException e) {
            System.out.println("verwachte fout: " + e.getMessage());
        }
    }
}
