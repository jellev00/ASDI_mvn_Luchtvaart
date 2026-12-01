package domein;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/*
 * Subklasse van Persoon. Bij JOINED krijgt Piloot een eigen tabel PILOTEN met
 * enkel licentienummer en vlieguren. De id erft hij over van Persoon.
 *
 * Piloot kent zijn vluchten NIET: de n-n-relatie Vlucht - Piloot is gericht,
 * Vlucht is de owning side (bemanning wordt bij het plannen toegewezen).
 */
@Entity
@Table(name = "piloten")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class Piloot extends Persoon {

    @Column(unique = true)
    private String licentienummer;

    private int vlieguren;

    public Piloot(String naam, LocalDate geboortedatum, String licentienummer, int vlieguren) {
        super(naam, geboortedatum);
        setLicentienummer(licentienummer);
        setVlieguren(vlieguren);
    }

    private void setLicentienummer(String licentienummer) {
        if (licentienummer == null || licentienummer.isBlank()) {
            throw new IllegalArgumentException("licentienummer moet ingevuld zijn");
        }
        this.licentienummer = licentienummer.trim();
    }

    private void setVlieguren(int vlieguren) {
        if (vlieguren < 0) {
            throw new IllegalArgumentException("vlieguren kan niet negatief zijn");
        }
        this.vlieguren = vlieguren;
    }
}
