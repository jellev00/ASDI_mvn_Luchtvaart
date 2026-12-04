package ui;

import domein.DomeinController;
import domein.Klasse;
import domein.VluchtStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Scanner;

import static org.mockito.Mockito.any;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests van het consolemenu, met Mockito: de DomeinController is een
 * mock (Mockito kan ook een gewone klasse mocken, niet enkel een interface),
 * waardoor de echte constructor niet uitgevoerd wordt en er geen DAO's of
 * databankverbinding aangemaakt worden. De Scanner leest uit een vaste String
 * in plaats van het toetsenbord ("\n" = op Enter drukken; elke test eindigt
 * met "0" om het menu te stoppen).
 * Getest wordt dat de UI de invoer correct omzet en de juiste methode van de
 * controller met de juiste argumenten oproept; de domeinregels zelf zijn al
 * elders getest.
 */
@ExtendWith(MockitoExtension.class)
class ConsoleAppTest {

    @Mock
    private DomeinController dc;

    /**
     * Start het menu met de gegeven "toetsaanslagen" als invoer.
     */
    private void voerUit(String invoer) {
        new ConsoleApp(dc, new Scanner(invoer)).start();
    }

    /**
     * Gegeven keuze 1, dan roept het menu geefVluchten op en toont het resultaat.
     */
    @Test
    void keuze1ToontAlleVluchten() {
        when(dc.geefVluchten()).thenReturn(List.of("SN123_2026-12-01   SN123 BRU -> LHR"));

        voerUit("1\n0\n");

        verify(dc).geefVluchten();
    }

    /**
     * Gegeven een statusnaam in hoofdletters, kleine letters of met spaties,
     * dan zet het menu ze telkens om naar dezelfde VluchtStatus-constante.
     */
    @ParameterizedTest
    @ValueSource(strings = {"VERTRAAGD", "vertraagd", "  Vertraagd  "})
    void statusWordtOmgezetNaarEnum(String ingegevenStatus) {
        voerUit("3\nSN123_2026-12-01\n" + ingegevenStatus + "\n0\n");

        verify(dc).wijzigStatus("SN123_2026-12-01", VluchtStatus.VERTRAAGD);
    }

    /**
     * Gegeven eerst een onbestaande statusnaam en daarna een geldige, dan
     * blijft het menu vragen tot de invoer een geldige constante is.
     */
    @Test
    void ongeldigeEnumWordtOpnieuwGevraagd() {
        voerUit("3\nSN123_2026-12-01\nonbekend\nboarding\n0\n");

        verify(dc).wijzigStatus("SN123_2026-12-01", VluchtStatus.BOARDING);
    }

    /**
     * Gegeven een paspoortcode in kleine letters en een bedrag met komma,
     * dan geeft het menu het paspoort in hoofdletters en het bedrag als
     * BigDecimal 129.99 door aan boekVlucht.
     */
    @Test
    void boekenAanvaardtBedragMetKommaEnCodeInKleineLetters() {
        voerUit("7\nSN123_2026-12-01\nep7654321\n12a\neconomy\n129,99\n0\n");

        verify(dc).boekVlucht("SN123_2026-12-01", "EP7654321", "12a",
                Klasse.ECONOMY, new BigDecimal("129.99"));
    }

    /**
     * Gegeven "abc" (geen getal) en "99" (geen geldige menukeuze), dan laat
     * het menu zich niet uit het veld slaan: geefVluchten wordt nooit opgeroepen.
     */
    @Test
    void ongeldigeInvoerLaatHetMenuNietCrashen() {
        voerUit("abc\n99\n0\n");

        verify(dc, times(0)).geefVluchten();
    }

    /**
     * Gegeven dat de controller een IllegalArgumentException gooit
     * (thenThrow, zoals het domein zou doen), dan toont het menu de
     * foutmelding en loopt daarna gewoon verder: times(2) bevestigt dat
     * keuze 1 een tweede keer uitgevoerd werd na de eerste fout.
     */
    @Test
    void foutUitHetDomeinWordtGetoondEnHetMenuGaatVerder() {
        when(dc.geefVluchten()).thenThrow(new IllegalArgumentException("testfout"));

        voerUit("1\n1\n0\n");

        verify(dc, times(2)).geefVluchten();
    }

    /**
     * Gegeven dat dezelfde vlucht twee keer gevolgd wordt, dan registreert
     * het menu maar één listener. eq(...) en any(...) zijn argument matchers:
     * het nieuwe view-object wordt in ConsoleApp gemaakt, dus de test kent
     * het niet, en any(...) aanvaardt elke view. Mockito eist dat zodra één
     * argument een matcher is, ALLE argumenten matchers zijn; daarom eq(...)
     * voor de sleutel.
     */
    @Test
    void dezelfdeVluchtTweeKeerVolgenRegistreertMaarEénListener() {
        voerUit("5\nsn123_2026-12-01\n5\nSN123_2026-12-01\n0\n");

        verify(dc, times(1)).registreerStatusListener(eq("SN123_2026-12-01"),
                any(VluchtStatusConsoleView.class));
    }
}
