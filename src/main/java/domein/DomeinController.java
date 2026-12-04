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

/**
 * Het enige aanspreekpunt van de UI-laag naar het domein (MVC): de UI krijgt
 * nooit entiteiten terug, enkel Strings, zodat ze het domein niet rechtstreeks
 * kent. Staat bewust in package "domein", zodat de controller de
 * package-private methoden van de entiteiten (zoals Vlucht.verwijderBoeking) mag
 * gebruiken, die voor de buitenwereld verborgen blijven.
 * Cursusonderwerp: dependency injection. Elke DAO is een attribuut, getypeerd
 * als interface; de no-arg constructor maakt de echte DAO's aan (normale
 * werking), de tweede constructor krijgt ze via constructor injection van
 * buitenaf (in tests: Mockito-mocks). In de methoden wordt nooit rechtstreeks
 * "new VluchtDaoJpa()" gedaan, anders zou een mock altijd vervangen worden door
 * een echt object.
 */
public class DomeinController {

    private final VluchtDao vluchtRepo;
    private final BoekingDao boekingRepo;
    private final VliegtuigDao vliegtuigRepo;
    private final LuchthavenDao luchthavenRepo;
    private final PersoonDao persoonRepo;

    /**
     * Maakt de controller op met de echte JPA-implementaties van elke DAO
     * (normale, niet-geteste uitvoering).
     */
    public DomeinController() {
        this(new VluchtDaoJpa(), new BoekingDaoJpa(), new VliegtuigDaoJpa(),
                new LuchthavenDaoJpa(), new PersoonDaoJpa());
    }

    /**
     * Constructor injection: krijgt de vijf DAO's van buitenaf (bv. Mockito-mocks
     * in een test), zodat de controller zonder echte databank getest kan worden.
     */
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

    /**
     * Maakt een nieuwe, geplande vlucht aan en schrijft ze weg in één transactie.
     * Controleert eerst of er op dezelfde datum al een vlucht met dit nummer
     * bestaat, vóór het Vlucht-object gemaakt wordt: de constructor van Vlucht
     * voegt de vlucht namelijk al toe aan de lijst van haar maatschappij.
     * @return de sleutel van de nieuwe vlucht (bv. "SN999_2026-12-24")
     * @throws IllegalArgumentException als vluchtnummer/vertrektijd ontbreken of
     *         er al een vlucht met dit nummer op die datum bestaat
     */
    public String maakVlucht(String vluchtnummer, LocalDateTime vertrekTijd, String registratie,
                             String vertrekIata, String aankomstIata) {
        if (vluchtnummer == null || vluchtnummer.isBlank() || vertrekTijd == null) {
            throw new IllegalArgumentException("vluchtnummer en vertrektijd zijn verplicht");
        }
        String nummer = vluchtnummer.trim().toUpperCase();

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

    /**
     * Geeft alle vluchten terug als leesbare regels, gesorteerd op vertrektijd.
     */
    public List<String> geefVluchten() {
        return vluchtRepo.findAll().stream()
                .sorted(Comparator.comparing(Vlucht::getVertrekTijd))
                .map(v -> "%-18s %s".formatted(v.getSleutel(), v))
                .toList();
    }

    /**
     * Wijzigt de status van een vlucht binnen één transactie. De Observer
     * (PropertyChangeSupport in Vlucht) verwittigt daarbij automatisch alle
     * geregistreerde listeners. De vlucht is een managed entity (ze komt uit de
     * persistence context van de gedeelde EntityManager): de wijziging gaat bij
     * de commit vanzelf naar de databank, zonder expliciete merge.
     * @throws IllegalArgumentException als de vlucht niet bestaat of de overgang ongeldig is
     */
    public void wijzigStatus(String sleutel, VluchtStatus nieuweStatus) {
        Vlucht vlucht = zoekVlucht(sleutel);
        inTransactie(() -> vlucht.setStatus(nieuweStatus));
    }

    /**
     * Verwijdert een vlucht. Domeinregel: een vlucht met boekingen wordt niet
     * verwijderd, enkel geannuleerd via wijzigStatus.
     * @throws IllegalArgumentException als de vlucht niet bestaat of nog boekingen heeft
     */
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

    /**
     * Boekt een vlucht voor een passagier binnen één transactie. De
     * boekingsregels (status, volzet, bezette stoel) worden bewaakt in
     * Vlucht.voegBoekingToe, dat de constructor van Boeking oproept.
     * Returntype is Long en niet long: in een Mockito-test wordt de boeking nooit
     * echt weggeschreven, dus blijft het id null, en dat zou met een primitieve
     * long een NullPointerException geven bij het unboxen.
     * @return het id van de nieuwe boeking
     * @throws IllegalArgumentException als de vlucht niet bestaat of een boekingsregel geschonden wordt
     */
    public Long boekVlucht(String sleutel, String paspoortnummer, String stoelnummer,
                           Klasse klasse, BigDecimal prijs) {
        Vlucht vlucht = zoekVlucht(sleutel);
        Passagier passagier = persoonRepo.geefPassagier(paspoortnummer);
        Boeking boeking = new Boeking(vlucht, passagier, stoelnummer, klasse, prijs);

        inTransactie(() -> boekingRepo.insert(boeking));
        // IDENTITY: de databank vult het id in bij het wegschrijven (uiterlijk bij commit)
        return boeking.getId();
    }

    /**
     * Geeft alle boekingen van een vlucht terug als leesbare regels.
     * @throws IllegalArgumentException als de vlucht niet bestaat
     */
    public List<String> geefBoekingen(String sleutel) {
        return zoekVlucht(sleutel).getBoekingen().stream()
                .map(b -> "#%d %s".formatted(b.getId(), b))
                .toList();
    }

    /**
     * Wijzigt het stoelnummer van een boeking binnen één transactie.
     * @throws IllegalArgumentException als de boeking niet bestaat of de nieuwe stoel al bezet is
     */
    public void wijzigStoel(long boekingId, String nieuwStoelnummer) {
        Boeking boeking = zoekBoeking(boekingId);
        inTransactie(() -> boeking.wijzigStoelnummer(nieuwStoelnummer));
    }

    /**
     * Annuleert een boeking binnen één transactie en koppelt ze los van haar
     * vlucht (inverse side consistent houden).
     * @throws IllegalArgumentException als de boeking niet bestaat
     */
    public void annuleerBoeking(long boekingId) {
        Boeking boeking = zoekBoeking(boekingId);
        inTransactie(() -> {
            boeking.getVlucht().verwijderBoeking(boeking); // inverse side consistent houden
            boekingRepo.delete(boeking);
        });
    }

    // =====================================================================
    // OVERZICHTEN (Map-verwerkingen en generieke methoden)
    // De DomeinController haalt de lijsten op via de DAO's, laat VluchtStatistiek
    // het eigenlijke werk doen en geeft de UI enkel Strings terug.
    // =====================================================================

    /**
     * Geeft het aantal vluchten per maatschappij als leesbare String.
     */
    public String geefAantalVluchtenPerMaatschappij() {
        return GeneriekeMethoden.mapNaarString(
                VluchtStatistiek.aantalVluchtenPerMaatschappij(vluchtRepo.findAll()));
    }

    /**
     * Geeft per vluchtnummer de vroegst vertrekkende vlucht als leesbare String.
     */
    public String geefVroegsteVluchtPerNummer() {
        return GeneriekeMethoden.mapNaarString(
                VluchtStatistiek.vroegsteVluchtPerNummer(vluchtRepo.findAll()));
    }

    /**
     * Zoekt de drukst bezette vlucht op met de generieke methode
     * sleutelMetHoogsteWaarde (upper bound: Double is Comparable).
     * %d met Math.round geeft een geheel percentage zonder decimaalteken: %.1f
     * zou "50,0" tonen bij Belgische en "50.0" bij Engelse regio-instellingen.
     * @return de sleutel en bezettingsgraad, of een melding als er geen vluchten zijn
     */
    public String geefDrukstBezetteVlucht() {
        Map<String, Double> bezetting = VluchtStatistiek.bezettingsgraadPerVlucht(vluchtRepo.findAll());
        return GeneriekeMethoden.sleutelMetHoogsteWaarde(bezetting)
                .map(sleutel -> "%s (%d%%)".formatted(sleutel, Math.round(bezetting.get(sleutel) * 100)))
                .orElse("er zijn geen vluchten");
    }

    /**
     * Geeft per vertrekluchthaven de vluchtnummers als leesbare String.
     */
    public String geefVertrekkenPerLuchthaven() {
        return VluchtStatistiek.vertrekkenPerLuchthaven(vluchtRepo.findAll());
    }

    /**
     * Geeft de omzet per boekingsklasse als leesbare String.
     */
    public String geefOmzetPerKlasse() {
        return GeneriekeMethoden.mapNaarString(
                VluchtStatistiek.omzetPerKlasse(boekingRepo.findAll()));
    }

    /**
     * Geeft de namen van de bemanning van een vlucht, via de generieke methode
     * toonNamen die dankzij {@code List<? extends Persoon>} ook met
     * {@code List<Piloot>} werkt.
     * @throws IllegalArgumentException als de vlucht niet bestaat
     */
    public String geefBemanning(String sleutel) {
        return GeneriekeMethoden.toonNamen(zoekVlucht(sleutel).getPiloten());
    }

    /**
     * Geeft de namen van de passagiers van een vlucht, via dezelfde generieke
     * methode toonNamen, nu met {@code List<Passagier>}.
     * @throws IllegalArgumentException als de vlucht niet bestaat
     */
    public String geefPassagiers(String sleutel) {
        List<Passagier> passagiers = zoekVlucht(sleutel).getBoekingen().stream()
                .map(Boeking::getPassagier)
                .toList();
        return GeneriekeMethoden.toonNamen(passagiers);
    }

    // =====================================================================
    // OVERIGE
    // =====================================================================

    /**
     * Zoekt personen op (deel van) hun naam, piloten en passagiers samen
     * (polymorfe zoekopdracht dankzij Persoon.findByNaam).
     * @throws IllegalArgumentException als deelVanNaam leeg is
     */
    public List<String> zoekPersonen(String deelVanNaam) {
        if (deelVanNaam == null || deelVanNaam.isBlank()) {
            throw new IllegalArgumentException("geef een (deel van een) naam op");
        }
        return persoonRepo.zoekOpNaam(deelVanNaam.trim()).stream()
                .map(Persoon::toString)
                .toList();
    }

    /**
     * Registreert een statuslistener bij een vlucht (Observer, MVC): de UI
     * registreert hier haar "view" via de controller en kent zo de entiteit
     * Vlucht niet rechtstreeks.
     * @throws IllegalArgumentException als de vlucht niet bestaat
     */
    public void registreerStatusListener(String sleutel, PropertyChangeListener listener) {
        zoekVlucht(sleutel).addPropertyChangeListener(listener);
    }

    /**
     * Sluit de persistentie-eenheid af. Alle DAO's delen dezelfde EntityManager
     * en EntityManagerFactory, dus één keer sluiten via vluchtRepo volstaat.
     */
    public void sluit() {
        vluchtRepo.closePersistency();
    }

    // =====================================================================
    // HULPMETHODEN
    // =====================================================================

    /**
     * Zoekt een vlucht op haar sleutel.
     * @throws IllegalArgumentException als sleutel leeg is of geen vlucht bestaat
     */
    private Vlucht zoekVlucht(String sleutel) {
        if (sleutel == null || sleutel.isBlank()) {
            throw new IllegalArgumentException("sleutel moet ingevuld zijn");
        }
        return vluchtRepo.findAll().stream()
                .filter(v -> v.getSleutel().equalsIgnoreCase(sleutel.trim()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("vlucht %s bestaat niet".formatted(sleutel)));
    }

    /**
     * Zoekt een boeking op haar id.
     * @throws IllegalArgumentException als geen boeking met dit id bestaat
     */
    private Boeking zoekBoeking(long boekingId) {
        Boeking boeking = boekingRepo.get(boekingId); // Long, het type van @Id
        if (boeking == null) {
            throw new IllegalArgumentException("boeking #%d bestaat niet".formatted(boekingId));
        }
        return boeking;
    }

    /**
     * Voert een wijziging uit binnen één transactie: bij een RuntimeException
     * wordt de transactie terugdraaid (rollback) en de exception opnieuw gegooid
     * naar de UI. Runnable is hier de functionele interface voor een actie zonder
     * parameters en zonder returnwaarde, die de aanroeper als lambda meegeeft.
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
