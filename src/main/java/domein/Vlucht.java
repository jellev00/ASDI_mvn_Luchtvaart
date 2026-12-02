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

/*
 * De centrale entiteit. Overzicht van de relaties:
 *
 * - maatschappij        @ManyToOne  owning side van de bidirectionele relatie met
 *                                   Luchtvaartmaatschappij (die heeft mappedBy)
 * - vliegtuig           @ManyToOne  gericht
 * - vertrekLuchthaven   @ManyToOne  TWEE relaties naar dezelfde entiteit: elk een
 * - aankomstLuchthaven  @ManyToOne  eigen @JoinColumn, anders botsen de kolomnamen
 * - piloten             @ManyToMany gericht, Vlucht is owning side, tussentabel
 *                                   VLUCHT_PILOOT
 * - boekingen           @OneToMany  inverse side (mappedBy = "vlucht"); Boeking is
 *                                   owning side. GEEN cascade REMOVE: een vlucht met
 *                                   boekingen mag je niet verwijderen, enkel annuleren.
 *
 * Observer: Vlucht is het "subject" (model in MVC). Bij elke statuswijziging
 * worden alle listeners verwittigd met firePropertyChange("status", oud, nieuw).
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

    @Enumerated(EnumType.STRING)
    private VluchtStatus status;

    @ManyToOne
    @JoinColumn(name = "maatschappij_id", nullable = false)
    private Luchtvaartmaatschappij maatschappij;

    @ManyToOne
    @JoinColumn(name = "vliegtuig_id", nullable = false)
    private Vliegtuig vliegtuig;

    @ManyToOne
    @JoinColumn(name = "vertrek_luchthaven_id", nullable = false)
    private Luchthaven vertrekLuchthaven;

    @ManyToOne
    @JoinColumn(name = "aankomst_luchthaven_id", nullable = false)
    private Luchthaven aankomstLuchthaven;

    @ManyToMany
    @JoinTable(name = "vlucht_piloot",
            joinColumns = @JoinColumn(name = "vlucht_id"),
            inverseJoinColumns = @JoinColumn(name = "piloot_id"))
    private final List<Piloot> piloten = new ArrayList<>();

    @OneToMany(mappedBy = "vlucht")
    private final List<Boeking> boekingen = new ArrayList<>();

    /*
     * @Transient: geen kolom in de databank, JPA negeert dit veld.
     * Initialisatie BIJ DE DECLARATIE en niet in een constructor: een field
     * initializer wordt in ELKE constructor uitgevoerd, ook in de protected
     * no-arg constructor die JPA gebruikt bij het laden uit de databank.
     * Zo is subject nooit null.
     * @Getter(NONE): de buitenwereld mag aan subject niet rechtstreeks.
     */
    @Transient
    @Getter(AccessLevel.NONE)
    private final PropertyChangeSupport subject = new PropertyChangeSupport(this);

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

    /*
     * Unieke, leesbare sleutel voor Maps, bv. "SN123_2026-12-01".
     * We gebruiken bewust GEEN Vlucht-object als Map-sleutel: dat hangt af van
     * equals/hashCode, en bij entiteiten met een gegenereerde id is dat lastig.
     */
    public String getSleutel() {
        return "%s_%s".formatted(vluchtnummer, vertrekTijd.toLocalDate());
    }

    // ---------- Observer (PropertyChangeSupport) ----------

    // FASE 5: een ongeldige overgang (bv. GELAND -> GEPLAND) gooit een exception
    // VOOR de status wijzigt, dus dan wordt ook geen enkele listener verwittigd.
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

    public void addPropertyChangeListener(PropertyChangeListener pcl) {
        subject.addPropertyChangeListener(pcl);
    }

    public void removePropertyChangeListener(PropertyChangeListener pcl) {
        subject.removePropertyChangeListener(pcl);
    }

    // ---------- relaties beheren ----------

    public void voegPilootToe(Piloot piloot) {
        if (piloot == null) {
            throw new IllegalArgumentException("piloot moet ingevuld zijn");
        }
        if (piloten.contains(piloot)) {
            throw new IllegalArgumentException("deze piloot zit al in de bemanning");
        }
        piloten.add(piloot);
    }

    // package-private: enkel de constructor van Boeking roept dit op.
    // FASE 5: de drie boekingsregels. Gooit één ervan een exception, dan mislukt
    // de constructor van Boeking en bestaat de boeking dus niet.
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

    // FASE 5: ook gebruikt door Boeking.wijzigStoelnummer
    public boolean isStoelBezet(String stoelnummer) {
        if (stoelnummer == null) {
            return false;
        }
        return boekingen.stream()
                .anyMatch(b -> b.getStoelnummer().equalsIgnoreCase(stoelnummer.trim()));
    }

    /*
     * FASE 6: bezettingsgraad tussen 0.0 en 1.0 (bv. 0.5 = half vol).
     * Kan nooit door 0 delen: de constructor van Vliegtuig eist capaciteit > 0.
     * (double): anders is het een deling van twee ints, en 1 / 2 geeft dan 0.
     * Geen kolom in de databank: de annotaties staan op de attributen (field access),
     * dus JPA negeert deze getter.
     */
    public double getBezettingsgraad() {
        return (double) boekingen.size() / vliegtuig.getCapaciteit();
    }

    // FASE 4: package-private, opgeroepen door de DomeinController bij het annuleren
    // van een boeking (inverse side consistent houden).
    void verwijderBoeking(Boeking boeking) {
        boekingen.remove(boeking);
    }

    // FASE 4: package-private, opgeroepen vlak voor het verwijderen van deze vlucht:
    // de vlucht verdwijnt ook uit de lijst van zijn maatschappij (inverse side).
    void ontkoppel() {
        maatschappij.verwijderVlucht(this);
    }

    public List<Piloot> getPiloten() {
        return Collections.unmodifiableList(piloten);
    }

    public List<Boeking> getBoekingen() {
        return Collections.unmodifiableList(boekingen);
    }

    @Override
    public String toString() {
        return "%s %s -> %s %s [%s]".formatted(vluchtnummer, vertrekLuchthaven.getIataCode(),
                aankomstLuchthaven.getIataCode(), vertrekTijd, status);
    }
}
