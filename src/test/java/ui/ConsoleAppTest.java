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

/*
 * FASE 7: test van het consolemenu.
 *
 * - De DomeinController is een MOCK. Mockito kan ook een gewone klasse mocken (niet
 *   enkel een interface). De echte constructor wordt dan niet uitgevoerd, dus er
 *   worden geen DAO's en geen databankverbinding aangemaakt.
 * - De Scanner leest uit een vaste String in plaats van het toetsenbord.
 *   "\n" = op Enter drukken. Elke test eindigt met "0" om het menu te stoppen.
 *
 * Wat testen we? Dat de UI de invoer correct omzet en de JUISTE methode van de
 * controller oproept met de JUISTE argumenten. De domeinregels zijn al getest.
 */
@ExtendWith(MockitoExtension.class)
class ConsoleAppTest {

    @Mock
    private DomeinController dc;

    // hulpmethode: start het menu met de gegeven "toetsaanslagen"
    private void voerUit(String invoer) {
        new ConsoleApp(dc, new Scanner(invoer)).start();
    }

    @Test
    void keuze1ToontAlleVluchten() {
        when(dc.geefVluchten()).thenReturn(List.of("SN123_2026-12-01   SN123 BRU -> LHR"));

        voerUit("1\n0\n");

        verify(dc).geefVluchten();
    }

    // de enum mag in kleine letters en met spaties ingegeven worden
    @ParameterizedTest
    @ValueSource(strings = {"VERTRAAGD", "vertraagd", "  Vertraagd  "})
    void statusWordtOmgezetNaarEnum(String ingegevenStatus) {
        voerUit("3\nSN123_2026-12-01\n" + ingegevenStatus + "\n0\n");

        verify(dc).wijzigStatus("SN123_2026-12-01", VluchtStatus.VERTRAAGD);
    }

    @Test
    void ongeldigeEnumWordtOpnieuwGevraagd() {
        // eerst "onbekend" (bestaat niet), dan "boarding"
        voerUit("3\nSN123_2026-12-01\nonbekend\nboarding\n0\n");

        verify(dc).wijzigStatus("SN123_2026-12-01", VluchtStatus.BOARDING);
    }

    @Test
    void boekenAanvaardtBedragMetKommaEnCodeInKleineLetters() {
        voerUit("7\nSN123_2026-12-01\nep7654321\n12a\neconomy\n129,99\n0\n");

        // paspoort wordt in hoofdletters gezet, "129,99" wordt BigDecimal 129.99
        verify(dc).boekVlucht("SN123_2026-12-01", "EP7654321", "12a",
                Klasse.ECONOMY, new BigDecimal("129.99"));
    }

    @Test
    void ongeldigeInvoerLaatHetMenuNietCrashen() {
        // "abc" is geen getal, 99 is geen menukeuze: allebei opgevangen
        voerUit("abc\n99\n0\n");

        verify(dc, times(0)).geefVluchten();
    }

    @Test
    void foutUitHetDomeinWordtGetoondEnHetMenuGaatVerder() {
        // thenThrow: de mock gooit een exception, zoals het domein zou doen
        when(dc.geefVluchten()).thenThrow(new IllegalArgumentException("testfout"));

        voerUit("1\n1\n0\n");

        // twee keer opgeroepen: na de eerste fout liep het menu gewoon verder
        verify(dc, times(2)).geefVluchten();
    }

    @Test
    void dezelfdeVluchtTweeKeerVolgenRegistreertMaarEénListener() {
        voerUit("5\nsn123_2026-12-01\n5\nSN123_2026-12-01\n0\n");

        /*
         * eq(...) en any(...) zijn argument matchers. Het nieuwe view-object wordt in
         * ConsoleApp gemaakt, dus de test kent het niet: any(...) aanvaardt elke view.
         * Regel van Mockito: gebruik je voor één argument een matcher, dan moeten ALLE
         * argumenten matchers zijn. Daarom eq("...") voor de sleutel.
         */
        verify(dc, times(1)).registreerStatusListener(eq("SN123_2026-12-01"),
                any(VluchtStatusConsoleView.class));
    }
}
