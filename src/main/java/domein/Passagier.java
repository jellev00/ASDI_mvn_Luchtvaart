package domein;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/*
 * Subklasse van Persoon, eigen tabel PASSAGIERS (JOINED).
 * Passagier krijgt geen lijst met boekingen: Boeking -> Passagier is gericht,
 * omdat we nergens vanuit een passagier naar zijn boekingen moeten navigeren.
 */
@Entity
@Table(name = "passagiers")
// FASE 4: gebruikt door PersoonDaoJpa.geefPassagier(paspoortnummer)
@NamedQuery(name = "Passagier.findByPaspoortnummer",
        query = "SELECT p FROM Passagier p WHERE p.paspoortnummer = :paspoortnummer")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class Passagier extends Persoon {

    @Column(unique = true)
    private String paspoortnummer;

    private String email;

    public Passagier(String naam, LocalDate geboortedatum, String paspoortnummer, String email) {
        super(naam, geboortedatum);
        setPaspoortnummer(paspoortnummer);
        setEmail(email);
    }

    private void setPaspoortnummer(String paspoortnummer) {
        if (paspoortnummer == null || paspoortnummer.isBlank()) {
            throw new IllegalArgumentException("paspoortnummer moet ingevuld zijn");
        }
        this.paspoortnummer = paspoortnummer.trim();
    }

    private void setEmail(String email) {
        if (email == null || !email.contains("@")) {
            throw new IllegalArgumentException("e-mailadres is ongeldig");
        }
        this.email = email.trim();
    }
}
