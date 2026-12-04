package ui;

import domein.DomeinController;
import jakarta.persistence.EntityManager;
import util.DataSeeder;
import util.JPAUtil;

import java.util.Scanner;

/**
 * Het startpunt van de applicatie: vult de databank met testdata (drop-and-create
 * maakt ze bij elke start leeg), maakt de DomeinController met de echte DAO's
 * aan en start het consolemenu (ConsoleApp). In de finally wordt alles netjes
 * afgesloten, ook als er een fout gebeurt. Voor een snelle demo zonder invoer
 * bestaat ui.DemoScenario.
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
