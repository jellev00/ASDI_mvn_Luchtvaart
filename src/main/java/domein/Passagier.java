package domein;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Subklasse van Persoon, domeinentiteit met een eigen tabel PASSAGIERS (JOINED).
 * Cursusonderwerp: JPA-overerving en een gerichte relatie. Passagier houdt geen
 * lijst boekingen bij: Boeking -> Passagier is bewust gericht, want nergens moet
 * vanuit een passagier naar zijn boekingen genavigeerd worden.
 */
@Entity
@Table(name = "passagiers")
// gebruikt door PersoonDaoJpa.geefPassagier(paspoortnummer)
@NamedQuery(name = "Passagier.findByPaspoortnummer",
        query = "SELECT p FROM Passagier p WHERE p.paspoortnummer = :paspoortnummer")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class Passagier extends Persoon {

    // unique = true: geen twee passagiers met hetzelfde paspoortnummer
    @Column(unique = true)
    private String paspoortnummer;

    private String email;

    /**
     * Maakt een passagier met geldige persoons-, paspoort- en e-mailgegevens.
     * @throws IllegalArgumentException als paspoortnummer of e-mailadres ongeldig is
     */
    public Passagier(String naam, LocalDate geboortedatum, String paspoortnummer, String email) {
        super(naam, geboortedatum);
        setPaspoortnummer(paspoortnummer);
        setEmail(email);
    }

    /**
     * Bewaakt dat het paspoortnummer niet leeg is.
     * @throws IllegalArgumentException als paspoortnummer null of blank is
     */
    private void setPaspoortnummer(String paspoortnummer) {
        if (paspoortnummer == null || paspoortnummer.isBlank()) {
            throw new IllegalArgumentException("paspoortnummer moet ingevuld zijn");
        }
        this.paspoortnummer = paspoortnummer.trim();
    }

    /**
     * Bewaakt dat het e-mailadres een @ bevat.
     * @throws IllegalArgumentException als email null is of geen @ bevat
     */
    private void setEmail(String email) {
        if (email == null || !email.contains("@")) {
            throw new IllegalArgumentException("e-mailadres is ongeldig");
        }
        this.email = email.trim();
    }
}
