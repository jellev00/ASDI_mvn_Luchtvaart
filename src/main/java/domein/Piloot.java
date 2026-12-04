package domein;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Subklasse van Persoon, domeinentiteit met een eigen tabel PILOTEN (JOINED);
 * de id wordt overgeërfd van Persoon.
 * Cursusonderwerp: JPA-overerving. Piloot kent zijn vluchten niet: de n-n-relatie
 * Vlucht - Piloot is gericht met Vlucht als owning side, omdat de bemanning bij
 * het plannen van een vlucht wordt toegewezen en niet vanuit de piloot.
 */
@Entity
@Table(name = "piloten")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class Piloot extends Persoon {

    // unique = true: geen twee piloten met hetzelfde licentienummer
    @Column(unique = true)
    private String licentienummer;

    private int vlieguren;

    /**
     * Maakt een piloot met geldige persoons-, licentie- en vlieguurgegevens.
     * @throws IllegalArgumentException als licentienummer ontbreekt of vlieguren negatief is
     */
    public Piloot(String naam, LocalDate geboortedatum, String licentienummer, int vlieguren) {
        super(naam, geboortedatum);
        setLicentienummer(licentienummer);
        setVlieguren(vlieguren);
    }

    /**
     * Bewaakt dat het licentienummer niet leeg is.
     * @throws IllegalArgumentException als licentienummer null of blank is
     */
    private void setLicentienummer(String licentienummer) {
        if (licentienummer == null || licentienummer.isBlank()) {
            throw new IllegalArgumentException("licentienummer moet ingevuld zijn");
        }
        this.licentienummer = licentienummer.trim();
    }

    /**
     * Bewaakt dat de vlieguren niet negatief zijn.
     * @throws IllegalArgumentException als vlieguren kleiner is dan 0
     */
    private void setVlieguren(int vlieguren) {
        if (vlieguren < 0) {
            throw new IllegalArgumentException("vlieguren kan niet negatief zijn");
        }
        this.vlieguren = vlieguren;
    }
}
