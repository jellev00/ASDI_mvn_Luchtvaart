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
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Domeinentiteit die een passagier aan een vlucht koppelt, met eigen gegevens
 * (stoelnummer, klasse, prijs). Cursusonderwerp: JPA. Dit is eigenlijk een n-n
 * tussen Passagier en Vlucht, maar omdat de koppeling eigen data draagt, is het
 * een volwaardige entiteit in plaats van een @ManyToMany met een kale tussentabel.
 * Boeking is de owning side van de bidirectionele relatie met Vlucht
 * (Vlucht.boekingen heeft mappedBy = "vlucht").
 */
@Entity
@Table(name = "boekingen")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class Boeking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String stoelnummer; // bv. "12A"

    // STRING: de naam van de constante wordt opgeslagen, niet het ordinal
    @Enumerated(EnumType.STRING)
    private Klasse klasse;

    // precision/scale verplicht: zonder deze annotatie maakt EclipseLink
    // DECIMAL(38,0), en dan gaan de centen verloren
    @Column(precision = 10, scale = 2)
    private BigDecimal prijs;

    // owning side: deze foreign key stuurt de relatie met Vlucht
    @ManyToOne
    @JoinColumn(name = "vlucht_id", nullable = false)
    private Vlucht vlucht;

    // gerichte relatie: Passagier kent zijn boekingen niet terug
    @ManyToOne
    @JoinColumn(name = "passagier_id", nullable = false)
    private Passagier passagier;

    /**
     * Maakt een boeking en registreert ze meteen bij haar vlucht (inverse side
     * consistent houden), die daar de boekingsregels op controleert.
     * @throws IllegalArgumentException als vlucht, passagier, stoelnummer of klasse
     *         ontbreken, of de prijs niet groter is dan 0
     */
    public Boeking(Vlucht vlucht, Passagier passagier, String stoelnummer,
                   Klasse klasse, BigDecimal prijs) {
        if (vlucht == null || passagier == null) {
            throw new IllegalArgumentException("vlucht en passagier zijn verplicht");
        }
        if (stoelnummer == null || stoelnummer.isBlank()) {
            throw new IllegalArgumentException("stoelnummer moet ingevuld zijn");
        }
        if (klasse == null) {
            throw new IllegalArgumentException("klasse moet ingevuld zijn");
        }
        if (prijs == null || prijs.signum() <= 0) {
            throw new IllegalArgumentException("prijs moet groter zijn dan 0");
        }
        this.vlucht = vlucht;
        this.passagier = passagier;
        this.stoelnummer = stoelnummer.trim().toUpperCase();
        this.klasse = klasse;
        this.prijs = prijs;
        vlucht.voegBoekingToe(this); // inverse side consistent houden
    }

    /**
     * Wijzigt het stoelnummer van deze boeking, op voorwaarde dat de nieuwe stoel
     * op deze vlucht nog vrij is.
     * @throws IllegalArgumentException als nieuwStoelnummer leeg is of al bezet is
     */
    public void wijzigStoelnummer(String nieuwStoelnummer) {
        if (nieuwStoelnummer == null || nieuwStoelnummer.isBlank()) {
            throw new IllegalArgumentException("stoelnummer moet ingevuld zijn");
        }
        if (vlucht.isStoelBezet(nieuwStoelnummer)) {
            throw new IllegalArgumentException("stoel %s is al bezet".formatted(nieuwStoelnummer.trim()));
        }
        this.stoelnummer = nieuwStoelnummer.trim().toUpperCase();
    }

    /**
     * Leesbare weergave met passagiersnaam, stoel, klasse en prijs.
     */
    @Override
    public String toString() {
        return "%s stoel %s %s €%s".formatted(passagier.getNaam(), stoelnummer, klasse, prijs);
    }
}
