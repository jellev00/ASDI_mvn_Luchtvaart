package ui;

import domein.DomeinController;
import domein.Klasse;
import domein.VluchtStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Scanner;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Het consolemenu: leest invoer, controleert ENKEL de vorm (is het een getal,
 * een datum, een geldige enum?), roept de juiste methode van de
 * DomeinController op en toont het resultaat of de foutmelding. De
 * domeinregels (dubbele vlucht, volle vlucht, ...) controleert deze klasse
 * niet: dat doet het domein, en de UI toont gewoon de boodschap van de
 * IllegalArgumentException.
 * Cursusonderwerp: dependency injection. De DomeinController en de Scanner
 * komen via de constructor binnen, zodat ConsoleAppTest een Mockito-mock van
 * de DomeinController en een Scanner op een vaste tekst (in plaats van het
 * toetsenbord) kan meegeven.
 */
public class ConsoleApp {

    private static final DateTimeFormatter DATUM_TIJD = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final DomeinController dc;
    private final Scanner invoer;

    // Set: elke vlucht maar één keer volgen, anders krijg je dubbele meldingen
    private final Set<String> gevolgdeVluchten = new HashSet<>();

    /**
     * Constructor injection: krijgt de controller en de invoerbron van buitenaf.
     */
    public ConsoleApp(DomeinController dc, Scanner invoer) {
        this.dc = dc;
        this.invoer = invoer;
    }

    /**
     * Toont het menu en voert keuzes uit tot de gebruiker "0. Stoppen" kiest.
     * Fouten uit het domein (IllegalArgumentException) en onverwachte fouten
     * worden getoond zonder het programma te stoppen.
     */
    public void start() {
        long keuze;
        do {
            toonMenu();
            keuze = leesGetal("Keuze");
            try {
                voerUit(keuze);
            } catch (IllegalArgumentException e) {
                // fout uit het domein (bv. "vlucht SN999 bestaat al op ...")
                System.out.println("FOUT: " + e.getMessage());
            } catch (RuntimeException e) {
                // vangnet, bv. een probleem met de databank: het programma stopt niet
                System.out.println("ONVERWACHTE FOUT: " + e.getMessage());
            }
        } while (keuze != 0);
    }

    /**
     * Toont het hoofdmenu met alle keuzes.
     */
    private void toonMenu() {
        System.out.println("""

                ========== LUCHTVAART ==========
                 Vluchten
                  1. Alle vluchten tonen
                  2. Nieuwe vlucht
                  3. Status van een vlucht wijzigen
                  4. Vlucht verwijderen
                  5. Vlucht volgen (meldingen bij statuswijziging)
                  6. Details van een vlucht
                 Boekingen
                  7. Vlucht boeken
                  8. Stoel van een boeking wijzigen
                  9. Boeking annuleren
                 Overige
                 10. Personen zoeken
                 11. Overzichten en statistieken
                  0. Stoppen
                ================================""");
    }

    /**
     * Voert de actie uit die bij een menukeuze hoort.
     */
    // switch met pijlen (->): geen break nodig, er "valt" niets door naar de volgende case
    private void voerUit(long keuze) {
        switch ((int) keuze) {
            case 1 -> toonLijst(dc.geefVluchten());
            case 2 -> maakVlucht();
            case 3 -> wijzigStatus();
            case 4 -> verwijderVlucht();
            case 5 -> volgVlucht();
            case 6 -> toonDetails();
            case 7 -> boekVlucht();
            case 8 -> wijzigStoel();
            case 9 -> annuleerBoeking();
            case 10 -> toonLijst(dc.zoekPersonen(leesTekst("Deel van de naam")));
            case 11 -> toonOverzichten();
            case 0 -> System.out.println("Tot ziens!");
            default -> System.out.println("Ongeldige keuze, kies een nummer uit het menu.");
        }
    }

    // ===================== vluchten =====================

    /**
     * Leest de gegevens van een nieuwe vlucht in en maakt ze aan via de controller.
     */
    private void maakVlucht() {
        String nummer = leesTekst("Vluchtnummer (bv. SN999)");
        LocalDateTime vertrek = leesDatumTijd("Vertrek");
        String registratie = leesCode("Registratie vliegtuig (bv. OO-SNA)");
        String van = leesCode("Vertrekluchthaven (IATA, bv. BRU)");
        String naar = leesCode("Aankomstluchthaven (IATA, bv. LHR)");

        String sleutel = dc.maakVlucht(nummer, vertrek, registratie, van, naar);
        System.out.println("Vlucht aangemaakt: " + sleutel);
    }

    /**
     * Leest een vluchtsleutel en de nieuwe status in en past ze toe.
     */
    private void wijzigStatus() {
        String sleutel = leesSleutel();
        VluchtStatus status = leesKeuze("Nieuwe status", VluchtStatus.class);
        dc.wijzigStatus(sleutel, status);
        System.out.println("Status gewijzigd.");
    }

    /**
     * Verwijdert de opgegeven vlucht.
     */
    private void verwijderVlucht() {
        dc.verwijderVlucht(leesSleutel());
        System.out.println("Vlucht verwijderd.");
    }

    /**
     * Registreert een nieuwe statuslistener voor een vlucht, als die nog niet
     * gevolgd wordt.
     */
    private void volgVlucht() {
        String sleutel = leesSleutel().toUpperCase();
        if (gevolgdeVluchten.contains(sleutel)) {
            System.out.println("Je volgt deze vlucht al.");
            return;
        }
        // eerst registreren: bestaat de vlucht niet, dan gooit de controller een
        // exception en komt de sleutel dus ook niet in de Set
        dc.registreerStatusListener(sleutel, new VluchtStatusConsoleView(sleutel));
        gevolgdeVluchten.add(sleutel);
        System.out.println("Je krijgt nu een melding bij elke statuswijziging van " + sleutel);
    }

    /**
     * Toont bemanning, passagiers en boekingen van een vlucht.
     */
    private void toonDetails() {
        String sleutel = leesSleutel();
        System.out.println("Bemanning:  " + dc.geefBemanning(sleutel));
        System.out.println("Passagiers: " + dc.geefPassagiers(sleutel));
        System.out.println("Boekingen:");
        toonLijst(dc.geefBoekingen(sleutel));
    }

    // ===================== boekingen =====================

    /**
     * Leest de gegevens van een nieuwe boeking in en maakt ze aan via de controller.
     */
    private void boekVlucht() {
        String sleutel = leesSleutel();
        String paspoort = leesCode("Paspoortnummer passagier (bv. EP7654321)");
        String stoel = leesTekst("Stoelnummer (bv. 12A)");
        Klasse klasse = leesKeuze("Klasse", Klasse.class);
        BigDecimal prijs = leesBedrag("Prijs");

        Long id = dc.boekVlucht(sleutel, paspoort, stoel, klasse, prijs);
        System.out.println("Geboekt, boekingsnummer #" + id);
    }

    /**
     * Wijzigt het stoelnummer van een boeking.
     */
    private void wijzigStoel() {
        long id = leesGetal("Boekingsnummer");
        dc.wijzigStoel(id, leesTekst("Nieuw stoelnummer"));
        System.out.println("Stoel gewijzigd.");
    }

    /**
     * Annuleert een boeking.
     */
    private void annuleerBoeking() {
        dc.annuleerBoeking(leesGetal("Boekingsnummer"));
        System.out.println("Boeking geannuleerd.");
    }

    // ===================== overzichten =====================

    /**
     * Toont alle statistiekoverzichten na elkaar.
     */
    private void toonOverzichten() {
        toonTitel("Aantal vluchten per maatschappij");
        System.out.println(dc.geefAantalVluchtenPerMaatschappij());
        toonTitel("Vroegste vlucht per vluchtnummer");
        System.out.println(dc.geefVroegsteVluchtPerNummer());
        toonTitel("Drukst bezette vlucht");
        System.out.println(dc.geefDrukstBezetteVlucht());
        toonTitel("Vertrekken per luchthaven");
        System.out.println(dc.geefVertrekkenPerLuchthaven());
        toonTitel("Omzet per klasse");
        System.out.println(dc.geefOmzetPerKlasse());
    }

    // ===================== hulpmethoden: uitvoer =====================

    /**
     * Toont een lijst van regels, of een melding als de lijst leeg is.
     */
    private void toonLijst(List<String> lijst) {
        if (lijst.isEmpty()) {
            System.out.println("(niets gevonden)");
        } else {
            lijst.forEach(System.out::println);
        }
    }

    /**
     * Toont een titelregel binnen het overzichtenmenu.
     */
    private void toonTitel(String titel) {
        System.out.printf("%n--- %s ---%n", titel);
    }

    // ===================== hulpmethoden: invoer =====================
    // Elke methode blijft vragen tot de VORM klopt. Zo komt er nooit een
    // NumberFormatException of DateTimeParseException tot in het menu.

    /**
     * Leest één regel vrije tekst in.
     */
    private String leesTekst(String vraag) {
        System.out.print(vraag + ": ");
        return invoer.nextLine();
    }

    /**
     * Leest een code in en zet ze om naar hoofdletters.
     */
    // codes (IATA, registratie, paspoort) staan in hoofdletters in de databank
    private String leesCode(String vraag) {
        return leesTekst(vraag).trim().toUpperCase();
    }

    /**
     * Leest een vluchtsleutel in.
     */
    private String leesSleutel() {
        return leesTekst("Vlucht (sleutel, bv. SN123_2026-12-01)").trim();
    }

    /**
     * Blijft vragen tot een geldig geheel getal ingevoerd wordt.
     */
    private long leesGetal(String vraag) {
        while (true) {
            try {
                return Long.parseLong(leesTekst(vraag).trim());
            } catch (NumberFormatException e) {
                System.out.println("Geef een geheel getal.");
            }
        }
    }

    /**
     * Blijft vragen tot een geldige datum en tijd ingevoerd wordt.
     */
    private LocalDateTime leesDatumTijd(String vraag) {
        while (true) {
            try {
                return LocalDateTime.parse(leesTekst(vraag + " (jjjj-mm-dd uu:mm)").trim(), DATUM_TIJD);
            } catch (DateTimeParseException e) {
                System.out.println("Ongeldige datum, gebruik bv. 2026-12-24 14:00");
            }
        }
    }

    /**
     * Blijft vragen tot een geldig bedrag ingevoerd wordt.
     */
    private BigDecimal leesBedrag(String vraag) {
        while (true) {
            try {
                // komma of punt: "129,99" en "129.99" worden allebei aanvaard
                return new BigDecimal(leesTekst(vraag).trim().replace(',', '.'));
            } catch (NumberFormatException e) {
                System.out.println("Geef een bedrag, bv. 129.99");
            }
        }
    }

    /**
     * Leest eender welke enum in (VluchtStatus, Klasse, ...) en blijft vragen
     * tot de invoer een geldige constante is.
     * {@code <E extends Enum<E>>} is een upper bound, net zoals
     * {@code <T extends Comparable<T>>} uit de cursus: zo weet de compiler dat
     * E een enum is en kunnen Enum.valueOf en name() gebruikt worden.
     * Class&lt;E&gt; type is nodig om door type erasure toch de constanten van
     * E te kunnen opvragen (hetzelfde idee als Class&lt;T&gt; in GenericDaoJpa).
     */
    private <E extends Enum<E>> E leesKeuze(String vraag, Class<E> type) {
        String opties = Arrays.stream(type.getEnumConstants())
                .map(Enum::name)
                .collect(Collectors.joining("/"));
        while (true) {
            String antwoord = leesTekst("%s (%s)".formatted(vraag, opties)).trim().toUpperCase();
            try {
                return Enum.valueOf(type, antwoord);
            } catch (IllegalArgumentException e) {
                System.out.println("Kies een van: " + opties);
            }
        }
    }
}
