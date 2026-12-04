package domein;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Abstracte basisklasse van Piloot en Passagier; zit in de domeinlaag, onder de
 * DomeinController en boven de repository/JPA-laag.
 * Cursusonderwerp: JPA-overerving. Persoon is bewust een @Entity met
 * {@code InheritanceType.JOINED} en geen @MappedSuperclass: zo krijgt Persoon een
 * eigen tabel PERSONEN en kan de named query {@code Persoon.findByNaam} piloten
 * én passagiers polymorf teruggeven, wat met een @MappedSuperclass niet kan.
 * PILOTEN en PASSAGIERS bevatten enkel hun eigen kolommen; hun primary key is
 * tegelijk foreign key naar PERSONEN.
 */
@Entity
@Table(name = "personen")
@Inheritance(strategy = InheritanceType.JOINED)
@NamedQuery(name = "Persoon.findByNaam",
        query = "SELECT p FROM Persoon p WHERE LOWER(p.naam) LIKE LOWER(:naam) ORDER BY p.naam")
@NoArgsConstructor(access = AccessLevel.PROTECTED) // verplicht voor JPA, maar niet bruikbaar voor anderen
@Getter
public abstract class Persoon {

    // IDENTITY: MySQL kent de waarde toe (autonumber-kolom)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String naam;

    private LocalDate geboortedatum;

    /**
     * Legt naam en geboortedatum vast via de bewakende setters.
     * Protected: enkel Piloot en Passagier roepen dit op via {@code super(...)}.
     */
    protected Persoon(String naam, LocalDate geboortedatum) {
        setNaam(naam);
        setGeboortedatum(geboortedatum);
    }

    /**
     * Bewaakt dat de naam niet leeg is.
     * @throws IllegalArgumentException als naam null of blank is
     */
    private void setNaam(String naam) {
        if (naam == null || naam.isBlank()) {
            throw new IllegalArgumentException("naam moet ingevuld zijn");
        }
        this.naam = naam.trim();
    }

    /**
     * Bewaakt dat de geboortedatum ingevuld en niet in de toekomst is.
     * @throws IllegalArgumentException als geboortedatum null of na vandaag is
     */
    private void setGeboortedatum(LocalDate geboortedatum) {
        if (geboortedatum == null || geboortedatum.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("geboortedatum is ongeldig");
        }
        this.geboortedatum = geboortedatum;
    }

    /**
     * Leesbare weergave met naam en het werkelijke (sub)klassetype.
     */
    @Override
    public String toString() {
        return "%s (%s)".formatted(naam, getClass().getSimpleName());
    }
}
