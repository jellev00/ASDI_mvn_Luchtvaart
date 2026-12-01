package domein;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/*
 * Maatschappij 1 - n Vlucht, BIDIRECTIONEEL.
 * - Vlucht is de owning side (@ManyToOne, bevat de foreign key MAATSCHAPPIJ_ID).
 *   Een @ManyToOne is altijd de owning side.
 * - Hier staat de inverse side: mappedBy = "maatschappij" verwijst naar het
 *   ATTRIBUUT maatschappij in Vlucht. Zonder mappedBy zou JPA twee aparte relaties
 *   maken (met een extra tussentabel).
 * - Enkel wijzigingen aan de owning side gaan naar de databank. De applicatie moet
 *   zelf de inverse side (deze lijst) consistent houden: dat doet de constructor
 *   van Vlucht via voegVluchtToe.
 *
 * Maatschappij - Vliegtuig is GERICHT (Vliegtuig -> Maatschappij): de vloot als
 * lijst hebben we nergens nodig, dus hier geen List<Vliegtuig>.
 */
@Entity
@Table(name = "maatschappijen")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class Luchtvaartmaatschappij {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String naam;

    @Column(unique = true, length = 2)
    private String iataCode; // bv. "SN" voor Brussels Airlines

    // meerwaardige relatie: standaard LAZY geladen
    @OneToMany(mappedBy = "maatschappij")
    private final List<Vlucht> vluchten = new ArrayList<>();

    public Luchtvaartmaatschappij(String naam, String iataCode) {
        if (naam == null || naam.isBlank()) {
            throw new IllegalArgumentException("naam moet ingevuld zijn");
        }
        if (iataCode == null || !iataCode.trim().matches("[A-Za-z0-9]{2}")) {
            throw new IllegalArgumentException("IATA-code van een maatschappij bestaat uit 2 tekens");
        }
        this.naam = naam.trim();
        this.iataCode = iataCode.trim().toUpperCase();
    }

    // package-private: enkel Vlucht (zelfde package) roept dit op, zodat beide kanten
    // van de relatie altijd samen aangepast worden
    void voegVluchtToe(Vlucht vlucht) {
        if (!vluchten.contains(vlucht)) {
            vluchten.add(vlucht);
        }
    }

    // FASE 4: package-private, opgeroepen door Vlucht.ontkoppel() bij het verwijderen
    // van een vlucht. Zo blijft de inverse side (deze lijst) consistent.
    void verwijderVlucht(Vlucht vlucht) {
        vluchten.remove(vlucht);
    }

    // eigen getter (Lombok maakt er dan geen): niemand buiten de klasse kan de lijst wijzigen
    public List<Vlucht> getVluchten() {
        return Collections.unmodifiableList(vluchten);
    }

    @Override
    public String toString() {
        return "%s (%s)".formatted(naam, iataCode);
    }
}
