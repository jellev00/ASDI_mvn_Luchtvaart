package domein;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * De centrale domeinentiteit: koppelt maatschappij, vliegtuig, luchthavens,
 * bemanning en boekingen. Zit in de domeinlaag en wordt via VluchtDaoJpa bevraagd.
 * Cursusonderwerp: JPA (owning/inverse side, @ManyToMany met tussentabel) en het
 * Observer-patroon. Vlucht is het subject: bij elke statuswijziging verwittigt
 * {@code PropertyChangeSupport} alle geregistreerde listeners, zodat een view
 * (bv. VluchtStatusConsoleView) niet moet pollen om statuswijzigingen te zien.
 */
@Entity
@Table(name = "vluchten")
@NamedQuery(name = "Vlucht.findByVluchtnummer",
        query = "SELECT v FROM Vlucht v WHERE v.vluchtnummer = :nummer ORDER BY v.vertrekTijd")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class Vlucht {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // NIET uniek: SN123 vliegt elke dag. Uniek is vluchtnummer + datum (zie getSleutel()).
    private String vluchtnummer;

    private LocalDateTime vertrekTijd;

    // STRING: de naam van de constante wordt opgeslagen, niet het ordinal
    @Enumerated(EnumType.STRING)
    private VluchtStatus status;

    // owning side van de bidirectionele relatie met Luchtvaartmaatschappij
    // (die heeft mappedBy = "maatschappij")
    @ManyToOne
    @JoinColumn(name = "maatschappij_id", nullable = false)
    private Luchtvaartmaatschappij maatschappij;

    // gerichte relatie: Vliegtuig kent zijn vluchten niet terug
    @ManyToOne
    @JoinColumn(name = "vliegtuig_id", nullable = false)
    private Vliegtuig vliegtuig;

    // twee @ManyToOne naar dezelfde entiteit Luchthaven: elk een eigen @JoinColumn,
    // anders zouden de gegenereerde kolomnamen botsen
    @ManyToOne
    @JoinColumn(name = "vertrek_luchthaven_id", nullable = false)
    private Luchthaven vertrekLuchthaven;

    @ManyToOne
    @JoinColumn(name = "aankomst_luchthaven_id", nullable = false)
    private Luchthaven aankomstLuchthaven;

    // @ManyToMany met Vlucht als owning side; JoinTable beschrijft de tussentabel
    // VLUCHT_PILOOT met de foreign keys naar beide kanten
    @ManyToMany
    @JoinTable(name = "vlucht_piloot",
            joinColumns = @JoinColumn(name = "vlucht_id"),
            inverseJoinColumns = @JoinColumn(name = "piloot_id"))
    private final List<Piloot> piloten = new ArrayList<>();

    // inverse side (mappedBy = "vlucht"); Boeking is de owning side. Bewust zonder
    // cascade REMOVE: een vlucht met boekingen mag niet verwijderd worden, enkel geannuleerd.
    @OneToMany(mappedBy = "vlucht")
    private final List<Boeking> boekingen = new ArrayList<>();

    // @Transient: geen kolom in de databank. Field initializer (en geen toewijzing in
    // een constructor): die loopt ook in de protected no-arg constructor die JPA
    // gebruikt bij het laden uit de databank, zodat subject nooit null is.
    // @Getter(NONE): de buitenwereld mag niet rechtstreeks aan het subject.
    @Transient
    @Getter(AccessLevel.NONE)
    private final PropertyChangeSupport subject = new PropertyChangeSupport(this);

    /**
     * Maakt een nieuwe, geplande vlucht en registreert ze meteen bij haar
     * maatschappij (inverse side consistent houden).
     * @throws IllegalArgumentException als een verplicht veld ontbreekt, vertrek- en
     *         aankomstluchthaven gelijk zijn, of het vliegtuig niet bij de maatschappij hoort
     */
    public Vlucht(String vluchtnummer, LocalDateTime vertrekTijd,
                  Luchtvaartmaatschappij maatschappij, Vliegtuig vliegtuig,
                  Luchthaven vertrekLuchthaven, Luchthaven aankomstLuchthaven) {
        if (vluchtnummer == null || vluchtnummer.isBlank()) {
            throw new IllegalArgumentException("vluchtnummer moet ingevuld zijn");
        }
        if (vertrekTijd == null) {
            throw new IllegalArgumentException("vertrektijd moet ingevuld zijn");
        }
        if (maatschappij == null || vliegtuig == null
                || vertrekLuchthaven == null || aankomstLuchthaven == null) {
            throw new IllegalArgumentException("maatschappij, vliegtuig en luchthavens zijn verplicht");
        }
        if (vertrekLuchthaven == aankomstLuchthaven) {
            throw new IllegalArgumentException("vertrek- en aankomstluchthaven moeten verschillen");
        }
        if (vliegtuig.getMaatschappij() != maatschappij) {
            throw new IllegalArgumentException("het vliegtuig hoort niet bij deze maatschappij");
        }
        this.vluchtnummer = vluchtnummer.trim().toUpperCase();
        this.vertrekTijd = vertrekTijd;
        this.status = VluchtStatus.GEPLAND;
        this.maatschappij = maatschappij;
        this.vliegtuig = vliegtuig;
        this.vertrekLuchthaven = vertrekLuchthaven;
        this.aankomstLuchthaven = aankomstLuchthaven;
        maatschappij.voegVluchtToe(this); // inverse side consistent houden
    }

    /**
     * Geeft een unieke, leesbare sleutel voor deze vlucht, bv. "SN123_2026-12-01".
     * Bewust een String en geen Vlucht-object als Map-sleutel: dat laatste hangt af
     * van equals/hashCode, wat bij entiteiten met een gegenereerde id lastig is.
     */
    public String getSleutel() {
        return "%s_%s".formatted(vluchtnummer, vertrekTijd.toLocalDate());
    }

    // ---------- Observer (PropertyChangeSupport) ----------

    /**
     * Wijzigt de status via de toegelaten-overgangen-regel van VluchtStatus en
     * verwittigt daarna alle geregistreerde listeners (Observer-patroon).
     * Een ongeldige overgang gooit de exception VOOR de status wijzigt, zodat in
     * dat geval geen enkele listener verwittigd wordt.
     * @throws IllegalArgumentException als nieuweStatus null is of de overgang ongeldig is
     */
    public void setStatus(VluchtStatus nieuweStatus) {
        if (nieuweStatus == null) {
            throw new IllegalArgumentException("status moet ingevuld zijn");
        }
        if (!status.kanOvergaanNaar(nieuweStatus)) {
            throw new IllegalArgumentException("ongeldige statusovergang van %s naar %s"
                    .formatted(status, nieuweStatus));
        }
        VluchtStatus oud = this.status;
        this.status = nieuweStatus;
        subject.firePropertyChange("status", oud, nieuweStatus); // oud, nieuw
    }

    /**
     * Registreert een listener die verwittigd wordt bij elke statuswijziging.
     */
    public void addPropertyChangeListener(PropertyChangeListener pcl) {
        subject.addPropertyChangeListener(pcl);
    }

    /**
     * Verwijdert een eerder geregistreerde statuslistener.
     */
    public void removePropertyChangeListener(PropertyChangeListener pcl) {
        subject.removePropertyChangeListener(pcl);
    }

    // ---------- relaties beheren ----------

    /**
     * Voegt een piloot toe aan de bemanning van deze vlucht.
     * @throws IllegalArgumentException als piloot null is of al in de bemanning zit
     */
    public void voegPilootToe(Piloot piloot) {
        if (piloot == null) {
            throw new IllegalArgumentException("piloot moet ingevuld zijn");
        }
        if (piloten.contains(piloot)) {
            throw new IllegalArgumentException("deze piloot zit al in de bemanning");
        }
        piloten.add(piloot);
    }

    /**
     * Voegt een boeking toe nadat de drie boekingsregels gecontroleerd zijn
     * (boekbare status, nog plaats, stoel niet bezet). Package-private: enkel de
     * constructor van Boeking (zelfde package) roept dit op; gooit die een
     * exception, dan bestaat de boeking dus niet.
     * @throws IllegalArgumentException als de vlucht niet boekbaar, volzet is, of de stoel al bezet is
     */
    void voegBoekingToe(Boeking boeking) {
        if (!status.isBoekbaar()) {
            throw new IllegalArgumentException("op een vlucht met status %s kan je niet boeken"
                    .formatted(status));
        }
        if (boekingen.size() >= vliegtuig.getCapaciteit()) {
            throw new IllegalArgumentException("vlucht %s is volzet".formatted(getSleutel()));
        }
        if (isStoelBezet(boeking.getStoelnummer())) {
            throw new IllegalArgumentException("stoel %s is al bezet".formatted(boeking.getStoelnummer()));
        }
        boekingen.add(boeking);
    }

    /**
     * Gaat na of een stoelnummer al bezet is op deze vlucht; ook gebruikt door
     * Boeking.wijzigStoelnummer.
     */
    public boolean isStoelBezet(String stoelnummer) {
        if (stoelnummer == null) {
            return false;
        }
        return boekingen.stream()
                .anyMatch(b -> b.getStoelnummer().equalsIgnoreCase(stoelnummer.trim()));
    }

    /**
     * Berekent de bezettingsgraad tussen 0.0 en 1.0 (bv. 0.5 = half vol).
     * (double): zonder deze cast is het een deling van twee ints en geeft 1 / 2
     * het resultaat 0 in plaats van 0.5. Deelt nooit door nul: de constructor van
     * Vliegtuig eist capaciteit > 0. Geen kolom in de databank: de annotaties
     * staan op de attributen (field access), dus JPA negeert deze getter.
     */
    public double getBezettingsgraad() {
        return (double) boekingen.size() / vliegtuig.getCapaciteit();
    }

    /**
     * Verwijdert een boeking uit de lijst van deze vlucht. Package-private,
     * opgeroepen door de DomeinController bij het annuleren van een boeking om de
     * inverse side consistent te houden.
     */
    void verwijderBoeking(Boeking boeking) {
        boekingen.remove(boeking);
    }

    /**
     * Ontkoppelt deze vlucht van haar maatschappij (inverse side). Package-private,
     * opgeroepen vlak voor het verwijderen van deze vlucht.
     */
    void ontkoppel() {
        maatschappij.verwijderVlucht(this);
    }

    /**
     * Geeft een niet-wijzigbare kijk op de bemanning.
     */
    public List<Piloot> getPiloten() {
        return Collections.unmodifiableList(piloten);
    }

    /**
     * Geeft een niet-wijzigbare kijk op de boekingen.
     */
    public List<Boeking> getBoekingen() {
        return Collections.unmodifiableList(boekingen);
    }

    /**
     * Leesbare weergave met vluchtnummer, route, vertrektijd en status.
     */
    @Override
    public String toString() {
        return "%s %s -> %s %s [%s]".formatted(vluchtnummer, vertrekLuchthaven.getIataCode(),
                aankomstLuchthaven.getIataCode(), vertrekTijd, status);
    }
}
