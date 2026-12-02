package domein;

import repository.BoekingDao;
import repository.BoekingDaoJpa;
import repository.LuchthavenDao;
import repository.LuchthavenDaoJpa;
import repository.PersoonDao;
import repository.PersoonDaoJpa;
import repository.VliegtuigDao;
import repository.VliegtuigDaoJpa;
import repository.VluchtDao;
import repository.VluchtDaoJpa;

import java.beans.PropertyChangeListener;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/*
 * Het enige aanspreekpunt van de UI. De UI krijgt GEEN entiteiten terug, enkel
 * Strings (of later records/Maps): zo kent de UI het domein niet rechtstreeks (MVC).
 *
 * Staat in package "domein": zo kan de controller de package-private methoden
 * (zoals Vlucht.verwijderBoeking) gebruiken, die de buitenwereld niet ziet.
 *
 * DEPENDENCY INJECTION (Mock.pdf / Mockito.pdf, de 4 stappen):
 *  1. elke dependency (DAO) is een attribuut, getypeerd als INTERFACE;
 *  2. de echte applicatie blijft werken: de no-arg constructor maakt de echte DAO's;
 *  3. constructor injection: de tweede constructor krijgt de DAO's van buitenaf
 *     (vanuit de test: Mockito-mocks via @InjectMocks);
 *  4. in de methoden wordt NOOIT "new VluchtDaoJpa()" gedaan, anders wordt de mock
 *     vervangen door een echt object.
 *
 * CRUD 1 = Vlucht   : maakVlucht / geefVluchten / wijzigStatus / verwijderVlucht
 * CRUD 2 = Boeking  : boekVlucht / geefBoekingen / wijzigStoel / annuleerBoeking
 */
public class DomeinController {

    private final VluchtDao vluchtRepo;
    private final BoekingDao boekingRepo;
    private final VliegtuigDao vliegtuigRepo;
    private final LuchthavenDao luchthavenRepo;
    private final PersoonDao persoonRepo;

    // stap 2: echte uitvoering
    public DomeinController() {
        this(new VluchtDaoJpa(), new BoekingDaoJpa(), new VliegtuigDaoJpa(),
                new LuchthavenDaoJpa(), new PersoonDaoJpa());
    }

    // stap 3: constructor injection
    public DomeinController(VluchtDao vluchtRepo, BoekingDao boekingRepo, VliegtuigDao vliegtuigRepo,
                            LuchthavenDao luchthavenRepo, PersoonDao persoonRepo) {
        this.vluchtRepo = vluchtRepo;
        this.boekingRepo = boekingRepo;
        this.vliegtuigRepo = vliegtuigRepo;
        this.luchthavenRepo = luchthavenRepo;
        this.persoonRepo = persoonRepo;
    }

    // =====================================================================
    // CRUD 1: VLUCHT
    // =====================================================================

    // CREATE - geeft de sleutel van de nieuwe vlucht terug (bv. "SN999_2026-12-24")
    public String maakVlucht(String vluchtnummer, LocalDateTime vertrekTijd, String registratie,
                             String vertrekIata, String aankomstIata) {
        if (vluchtnummer == null || vluchtnummer.isBlank() || vertrekTijd == null) {
            throw new IllegalArgumentException("vluchtnummer en vertrektijd zijn verplicht");
        }
        String nummer = vluchtnummer.trim().toUpperCase();

        // Eerst controleren, DAN pas het object maken: de constructor van Vlucht voegt
        // de vlucht al toe aan de lijst van de maatschappij.
        boolean bestaatAl = vluchtRepo.geefVluchtenMetNummer(nummer).stream()
                .anyMatch(v -> v.getVertrekTijd().toLocalDate().equals(vertrekTijd.toLocalDate()));
        if (bestaatAl) {
            throw new IllegalArgumentException("vlucht %s bestaat al op %s"
                    .formatted(nummer, vertrekTijd.toLocalDate()));
        }

        Vliegtuig vliegtuig = vliegtuigRepo.geefVliegtuig(registratie);
        Luchthaven vertrek = luchthavenRepo.geefLuchthaven(vertrekIata);
        Luchthaven aankomst = luchthavenRepo.geefLuchthaven(aankomstIata);

        // de maatschappij volgt uit het vliegtuig
        Vlucht vlucht = new Vlucht(nummer, vertrekTijd, vliegtuig.getMaatschappij(),
                vliegtuig, vertrek, aankomst);

        inTransactie(() -> vluchtRepo.insert(vlucht));
        return vlucht.getSleutel();
    }

    // READ
    public List<String> geefVluchten() {
        return vluchtRepo.findAll().stream()
                .sorted(Comparator.comparing(Vlucht::getVertrekTijd))
                .map(v -> "%-18s %s".formatted(v.getSleutel(), v))
                .toList();
    }

    // UPDATE - de Observer verwittigt automatisch alle listeners van deze vlucht
    public void wijzigStatus(String sleutel, VluchtStatus nieuweStatus) {
        Vlucht vlucht = zoekVlucht(sleutel);
        // vlucht is MANAGED (komt uit de persistence context van de gedeelde em):
        // de wijziging gaat bij de commit vanzelf naar de databank, zonder merge.
        inTransactie(() -> vlucht.setStatus(nieuweStatus));
    }

    // DELETE - domeinregel: een vlucht met boekingen verwijder je niet, die annuleer je
    public void verwijderVlucht(String sleutel) {
        Vlucht vlucht = zoekVlucht(sleutel);
        if (!vlucht.getBoekingen().isEmpty()) {
            throw new IllegalArgumentException(
                    "vlucht %s heeft boekingen: annuleer de vlucht in plaats van ze te verwijderen"
                            .formatted(sleutel));
        }
        inTransactie(() -> {
            vlucht.ontkoppel();          // uit de lijst van de maatschappij (inverse side)
            vluchtRepo.delete(vlucht);   // rijen in tussentabel vlucht_piloot verdwijnen mee
        });
    }

    // =====================================================================
    // CRUD 2: BOEKING
    // =====================================================================

    // CREATE - geeft het id van de nieuwe boeking terug
    // De boekingsregels (status, volzet, bezette stoel) zitten in Vlucht.voegBoekingToe.
    // FASE 5: returntype Long i.p.v. long. In een Mockito-test schrijft niemand de
    // boeking echt weg, dus blijft het id null: met long gaf dat een NullPointerException
    // (unboxing). Die fout kwam pas aan het licht door de test.
    public Long boekVlucht(String sleutel, String paspoortnummer, String stoelnummer,
                           Klasse klasse, BigDecimal prijs) {
        Vlucht vlucht = zoekVlucht(sleutel);
        Passagier passagier = persoonRepo.geefPassagier(paspoortnummer);
        Boeking boeking = new Boeking(vlucht, passagier, stoelnummer, klasse, prijs);

        inTransactie(() -> boekingRepo.insert(boeking));
        // IDENTITY: de databank vult het id in bij het wegschrijven (uiterlijk bij commit)
        return boeking.getId();
    }

    // READ
    public List<String> geefBoekingen(String sleutel) {
        return zoekVlucht(sleutel).getBoekingen().stream()
                .map(b -> "#%d %s".formatted(b.getId(), b))
                .toList();
    }

    // UPDATE
    public void wijzigStoel(long boekingId, String nieuwStoelnummer) {
        Boeking boeking = zoekBoeking(boekingId);
        inTransactie(() -> boeking.wijzigStoelnummer(nieuwStoelnummer));
    }

    // DELETE
    public void annuleerBoeking(long boekingId) {
        Boeking boeking = zoekBoeking(boekingId);
        inTransactie(() -> {
            boeking.getVlucht().verwijderBoeking(boeking); // inverse side consistent houden
            boekingRepo.delete(boeking);
        });
    }

    // =====================================================================
    // FASE 6: OVERZICHTEN (Map-verwerkingen en generieke methoden)
    // De DomeinController haalt de lijsten op via de DAO's, laat VluchtStatistiek
    // het eigenlijke werk doen en geeft de UI enkel Strings terug.
    // =====================================================================

    public String geefAantalVluchtenPerMaatschappij() {
        return GeneriekeMethoden.mapNaarString(
                VluchtStatistiek.aantalVluchtenPerMaatschappij(vluchtRepo.findAll()));
    }

    public String geefVroegsteVluchtPerNummer() {
        return GeneriekeMethoden.mapNaarString(
                VluchtStatistiek.vroegsteVluchtPerNummer(vluchtRepo.findAll()));
    }

    // Map<String, Double> + de generieke methode met upper bound (Double is Comparable)
    public String geefDrukstBezetteVlucht() {
        Map<String, Double> bezetting = VluchtStatistiek.bezettingsgraadPerVlucht(vluchtRepo.findAll());
        // %d met Math.round: een geheel percentage, zonder decimaal teken.
        // (%.1f zou "50,0" tonen bij Belgische en "50.0" bij Engelse instellingen.)
        return GeneriekeMethoden.sleutelMetHoogsteWaarde(bezetting)
                .map(sleutel -> "%s (%d%%)".formatted(sleutel, Math.round(bezetting.get(sleutel) * 100)))
                .orElse("er zijn geen vluchten");
    }

    public String geefVertrekkenPerLuchthaven() {
        return VluchtStatistiek.vertrekkenPerLuchthaven(vluchtRepo.findAll());
    }

    public String geefOmzetPerKlasse() {
        return GeneriekeMethoden.mapNaarString(
                VluchtStatistiek.omzetPerKlasse(boekingRepo.findAll()));
    }

    // List<Piloot> -> werkt dankzij List<? extends Persoon> in toonNamen
    public String geefBemanning(String sleutel) {
        return GeneriekeMethoden.toonNamen(zoekVlucht(sleutel).getPiloten());
    }

    // List<Passagier> -> dezelfde generieke methode
    public String geefPassagiers(String sleutel) {
        List<Passagier> passagiers = zoekVlucht(sleutel).getBoekingen().stream()
                .map(Boeking::getPassagier)
                .toList();
        return GeneriekeMethoden.toonNamen(passagiers);
    }

    // =====================================================================
    // OVERIGE
    // =====================================================================

    // polymorfe zoekopdracht: piloten en passagiers samen
    public List<String> zoekPersonen(String deelVanNaam) {
        if (deelVanNaam == null || deelVanNaam.isBlank()) {
            throw new IllegalArgumentException("geef een (deel van een) naam op");
        }
        return persoonRepo.zoekOpNaam(deelVanNaam.trim()).stream()
                .map(Persoon::toString)
                .toList();
    }

    // Observer (MVC): de UI registreert haar "view" via de controller en kent
    // zo de entiteit Vlucht niet rechtstreeks.
    public void registreerStatusListener(String sleutel, PropertyChangeListener listener) {
        zoekVlucht(sleutel).addPropertyChangeListener(listener);
    }

    public void sluit() {
        vluchtRepo.closePersistency(); // gedeelde em en emf: één keer sluiten volstaat
    }

    // =====================================================================
    // HULPMETHODEN
    // =====================================================================

    private Vlucht zoekVlucht(String sleutel) {
        if (sleutel == null || sleutel.isBlank()) {
            throw new IllegalArgumentException("sleutel moet ingevuld zijn");
        }
        return vluchtRepo.findAll().stream()
                .filter(v -> v.getSleutel().equalsIgnoreCase(sleutel.trim()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("vlucht %s bestaat niet".formatted(sleutel)));
    }

    private Boeking zoekBoeking(long boekingId) {
        Boeking boeking = boekingRepo.get(boekingId); // Long, het type van @Id
        if (boeking == null) {
            throw new IllegalArgumentException("boeking #%d bestaat niet".formatted(boekingId));
        }
        return boeking;
    }

    /*
     * Voert een wijziging uit binnen één transactie.
     * Runnable = functionele interface (geen parameters, geen returnwaarde): de
     * aanroeper geeft de eigenlijke actie mee als lambda.
     * Lukt iets niet, dan rollback, en de exception gaat verder naar de UI.
     * Alle DAO's delen dezelfde EntityManager, dus vluchtRepo volstaat hier.
     */
    private void inTransactie(Runnable actie) {
        vluchtRepo.startTransaction();
        try {
            actie.run();
            vluchtRepo.commitTransaction();
        } catch (RuntimeException e) {
            vluchtRepo.rollbackTransaction();
            throw e;
        }
    }
}
