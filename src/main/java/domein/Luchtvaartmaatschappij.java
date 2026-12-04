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

/**
 * Domeinentiteit voor een luchtvaartmaatschappij. Cursusonderwerp: JPA,
 * bidirectionele @OneToMany/@ManyToOne-relatie met Vlucht. Vlucht is de owning
 * side (bevat de foreign key MAATSCHAPPIJ_ID; een @ManyToOne is altijd de owning
 * side); hier staat de inverse side (mappedBy = "maatschappij"). Enkel de owning
 * side wordt naar de databank geschreven, dus houdt de constructor van Vlucht via
 * voegVluchtToe deze lijst zelf consistent. Maatschappij - Vliegtuig is gericht
 * (Vliegtuig -> Maatschappij): een lijst met de vloot is hier niet nodig.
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

    // unique = true, length = 2: de IATA-code is altijd 2 tekens en uniek
    @Column(unique = true, length = 2)
    private String iataCode; // bv. "SN" voor Brussels Airlines

    // mappedBy = "maatschappij": inverse side, meerwaardige relatie, standaard LAZY geladen
    @OneToMany(mappedBy = "maatschappij")
    private final List<Vlucht> vluchten = new ArrayList<>();

    /**
     * Maakt een maatschappij met een geldige naam en IATA-code.
     * @throws IllegalArgumentException als naam ontbreekt of de IATA-code niet uit 2 tekens bestaat
     */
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

    /**
     * Voegt een vlucht toe aan deze maatschappij als ze er nog niet bij staat.
     * Package-private: enkel Vlucht (zelfde package) roept dit op, zodat owning
     * en inverse side altijd samen aangepast worden.
     */
    void voegVluchtToe(Vlucht vlucht) {
        if (!vluchten.contains(vlucht)) {
            vluchten.add(vlucht);
        }
    }

    /**
     * Verwijdert een vlucht uit deze maatschappij. Package-private, opgeroepen
     * door Vlucht.ontkoppel() bij het verwijderen van een vlucht, zodat de
     * inverse side consistent blijft.
     */
    void verwijderVlucht(Vlucht vlucht) {
        vluchten.remove(vlucht);
    }

    /**
     * Geeft een niet-wijzigbare kijk op de vluchten; een eigen getter (in plaats
     * van Lombok) zodat niemand buiten de klasse de lijst zelf kan wijzigen.
     */
    public List<Vlucht> getVluchten() {
        return Collections.unmodifiableList(vluchten);
    }

    /**
     * Leesbare weergave met naam en IATA-code.
     */
    @Override
    public String toString() {
        return "%s (%s)".formatted(naam, iataCode);
    }
}
