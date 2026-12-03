package ui;

import domein.DomeinController;
import jakarta.persistence.EntityManager;
import util.DataSeeder;
import util.JPAUtil;

import java.util.Scanner;

/*
 * FASE 7: het startpunt van de applicatie.
 *  1. testdata wegschrijven (drop-and-create maakt de databank bij elke start leeg)
 *  2. de DomeinController aanmaken (met de echte DAO's)
 *  3. het consolemenu starten
 *  4. alles netjes afsluiten, ook als er een fout gebeurt (finally)
 *
 * Een snelle demo zonder invoer: voer ui.DemoScenario uit.
 * JDK 21: klassieke static main.
 */
public class StartUp {

    public static void main(String[] args) {
        try (EntityManager em = JPAUtil.getENTITY_MANAGER_FACTORY().createEntityManager()) {
            DataSeeder.vulDatabank(em);
        }

        DomeinController dc = new DomeinController();
        // try-with-resources: de Scanner wordt op het einde automatisch gesloten
        try (Scanner invoer = new Scanner(System.in)) {
            new ConsoleApp(dc, invoer).start();
        } finally {
            dc.sluit(); // sluit de gedeelde EntityManager en de factory
        }
    }
}
