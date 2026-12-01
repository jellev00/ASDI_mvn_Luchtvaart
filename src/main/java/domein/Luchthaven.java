package domein;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/*
 * Luchthaven kent zijn vluchten NIET (geen List<Vlucht>).
 * "Vertrekken per luchthaven" maken we later met een stream + groupingBy
 * op de lijst vluchten: dat is net de Map-leerstof.
 */
@Entity
@Table(name = "luchthavens")
@NamedQuery(name = "Luchthaven.findByIataCode",
        query = "SELECT l FROM Luchthaven l WHERE l.iataCode = :code")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class Luchthaven {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, length = 3)
    private String iataCode; // bv. "BRU"

    private String naam;

    private String stad;

    public Luchthaven(String iataCode, String naam, String stad) {
        if (iataCode == null || !iataCode.trim().matches("[A-Za-z]{3}")) {
            throw new IllegalArgumentException("IATA-code van een luchthaven bestaat uit 3 letters");
        }
        if (naam == null || naam.isBlank()) {
            throw new IllegalArgumentException("naam moet ingevuld zijn");
        }
        if (stad == null || stad.isBlank()) {
            throw new IllegalArgumentException("stad moet ingevuld zijn");
        }
        this.iataCode = iataCode.trim().toUpperCase();
        this.naam = naam.trim();
        this.stad = stad.trim();
    }

    @Override
    public String toString() {
        return "%s (%s)".formatted(iataCode, stad);
    }
}
