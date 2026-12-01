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

/*
 * Abstracte superklasse van Piloot en Passagier.
 *
 * - @Entity (en niet @MappedSuperclass): Persoon krijgt een eigen tabel en je kan
 *   Persoon bevragen. De named query Persoon.findByNaam geeft piloten EN passagiers
 *   terug (polymorfie). Met een @MappedSuperclass kan dat niet.
 * - JOINED (tabel per subklasse): de hoogste entiteitklasse kiest de strategie.
 *   Tabel PERSONEN bevat id, naam, geboortedatum (+ DTYPE die EclipseLink toevoegt).
 *   PILOTEN en PASSAGIERS bevatten enkel hun eigen velden; hun primary key is
 *   tegelijk een foreign key naar PERSONEN.
 *   Waarom JOINED: beide subklassen hebben echt eigen velden, het sluit aan bij het
 *   OO-ontwerp en bij normalisatie (voorkeur in de cursus).
 * - Op persistentievlak maakt "abstract" geen verschil: ook een abstracte klasse
 *   kan een entiteit zijn.
 */
@Entity
@Table(name = "personen")
@Inheritance(strategy = InheritanceType.JOINED)
@NamedQuery(name = "Persoon.findByNaam",
        query = "SELECT p FROM Persoon p WHERE LOWER(p.naam) LIKE LOWER(:naam) ORDER BY p.naam")
@NoArgsConstructor(access = AccessLevel.PROTECTED) // verplicht voor JPA, maar niet bruikbaar voor anderen
@Getter
public abstract class Persoon {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // autonumber in MySQL
    private Long id;

    private String naam;

    private LocalDate geboortedatum;

    // protected: enkel subklassen roepen deze constructor op (via super(...))
    protected Persoon(String naam, LocalDate geboortedatum) {
        setNaam(naam);
        setGeboortedatum(geboortedatum);
    }

    // private setters met controle: een object kan nooit in een ongeldige toestand komen
    private void setNaam(String naam) {
        if (naam == null || naam.isBlank()) {
            throw new IllegalArgumentException("naam moet ingevuld zijn");
        }
        this.naam = naam.trim();
    }

    private void setGeboortedatum(LocalDate geboortedatum) {
        if (geboortedatum == null || geboortedatum.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("geboortedatum is ongeldig");
        }
        this.geboortedatum = geboortedatum;
    }

    @Override
    public String toString() {
        return "%s (%s)".formatted(naam, getClass().getSimpleName());
    }
}
