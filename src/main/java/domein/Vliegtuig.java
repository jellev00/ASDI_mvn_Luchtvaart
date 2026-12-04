package domein;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Domeinentiteit voor een vliegtuig van een maatschappij. Cursusonderwerp: JPA,
 * gerichte @ManyToOne-relatie (Vliegtuig -> Luchtvaartmaatschappij): enkel
 * Vliegtuig kent zijn maatschappij, de foreign key MAATSCHAPPIJ_ID staat in de
 * tabel VLIEGTUIGEN. De regel "capaciteit > 0" staat in de domeinklasse zelf,
 * zodat de bezettingsgraad (boekingen / capaciteit) nooit door nul kan delen.
 */
@Entity
@Table(name = "vliegtuigen")
// gebruikt door VliegtuigDaoJpa.geefVliegtuig(registratie)
@NamedQuery(name = "Vliegtuig.findByRegistratie",
        query = "SELECT v FROM Vliegtuig v WHERE v.registratie = :registratie")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class Vliegtuig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // unique = true: geen twee vliegtuigen met dezelfde registratie
    @Column(unique = true)
    private String registratie; // bv. "OO-SNA"

    private String model;       // bv. "Airbus A320"

    // STRING: de naam van de constante wordt opgeslagen, niet het ordinal
    @Enumerated(EnumType.STRING)
    private ToestelType type;

    private int capaciteit;

    // enkelwaardige relatie: standaard EAGER geladen
    @ManyToOne
    @JoinColumn(name = "maatschappij_id", nullable = false)
    private Luchtvaartmaatschappij maatschappij;

    /**
     * Maakt een vliegtuig met geldige registratie, model, type en capaciteit,
     * gekoppeld aan een maatschappij.
     * @throws IllegalArgumentException als een veld ontbreekt of capaciteit niet groter is dan 0
     */
    public Vliegtuig(String registratie, String model, ToestelType type, int capaciteit,
                     Luchtvaartmaatschappij maatschappij) {
        if (registratie == null || registratie.isBlank()) {
            throw new IllegalArgumentException("registratie moet ingevuld zijn");
        }
        if (model == null || model.isBlank()) {
            throw new IllegalArgumentException("model moet ingevuld zijn");
        }
        if (type == null) {
            throw new IllegalArgumentException("type moet ingevuld zijn");
        }
        if (capaciteit <= 0) {
            throw new IllegalArgumentException("capaciteit moet groter zijn dan 0");
        }
        if (maatschappij == null) {
            throw new IllegalArgumentException("een vliegtuig hoort bij een maatschappij");
        }
        this.registratie = registratie.trim().toUpperCase();
        this.model = model.trim();
        this.type = type;
        this.capaciteit = capaciteit;
        this.maatschappij = maatschappij;
    }

    /**
     * Leesbare weergave met registratie, model en capaciteit.
     */
    @Override
    public String toString() {
        return "%s %s (%d plaatsen)".formatted(registratie, model, capaciteit);
    }
}
