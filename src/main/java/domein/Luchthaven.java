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

/**
 * Domeinentiteit voor een luchthaven. Cursusonderwerp: JPA zonder omgekeerde
 * relatie. Luchthaven houdt geen lijst vluchten bij (geen List&lt;Vlucht&gt;):
 * "vertrekken per luchthaven" wordt elders opgebouwd met een stream en
 * groupingBy op de lijst vluchten (zie VluchtStatistiek), wat net de
 * Collections/Map-leerstof toont.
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

    // unique = true, length = 3: de IATA-code is altijd 3 letters en uniek
    @Column(unique = true, length = 3)
    private String iataCode; // bv. "BRU"

    private String naam;

    private String stad;

    /**
     * Maakt een luchthaven met een geldige IATA-code, naam en stad.
     * @throws IllegalArgumentException als de IATA-code niet uit 3 letters bestaat,
     *         of naam/stad ontbreken
     */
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

    /**
     * Leesbare weergave met IATA-code en stad.
     */
    @Override
    public String toString() {
        return "%s (%s)".formatted(iataCode, stad);
    }
}
