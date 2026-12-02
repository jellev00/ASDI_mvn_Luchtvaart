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

/*
 * Eigenlijk een n-n tussen Passagier en Vlucht, maar de koppeling heeft eigen
 * gegevens (stoelnummer, klasse, prijs). Daarom een aparte entiteit in plaats van
 * een @ManyToMany met een kale tussentabel.
 *
 * - vlucht:     @ManyToOne, owning side van de bidirectionele relatie met Vlucht
 *               (Vlucht.boekingen heeft mappedBy = "vlucht")
 * - passagier:  @ManyToOne, gericht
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

    @Enumerated(EnumType.STRING)
    private Klasse klasse;

    // zonder precision/scale maakt EclipseLink DECIMAL(38,0): geen centen!
    @Column(precision = 10, scale = 2)
    private BigDecimal prijs;

    @ManyToOne
    @JoinColumn(name = "vlucht_id", nullable = false)
    private Vlucht vlucht;

    @ManyToOne
    @JoinColumn(name = "passagier_id", nullable = false)
    private Passagier passagier;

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

    // FASE 4: nodig voor de "Update" van de Boeking-CRUD.
    // FASE 5: de nieuwe stoel mag niet bezet zijn op deze vlucht
    public void wijzigStoelnummer(String nieuwStoelnummer) {
        if (nieuwStoelnummer == null || nieuwStoelnummer.isBlank()) {
            throw new IllegalArgumentException("stoelnummer moet ingevuld zijn");
        }
        if (vlucht.isStoelBezet(nieuwStoelnummer)) {
            throw new IllegalArgumentException("stoel %s is al bezet".formatted(nieuwStoelnummer.trim()));
        }
        this.stoelnummer = nieuwStoelnummer.trim().toUpperCase();
    }

    @Override
    public String toString() {
        return "%s stoel %s %s €%s".formatted(passagier.getNaam(), stoelnummer, klasse, prijs);
    }
}
