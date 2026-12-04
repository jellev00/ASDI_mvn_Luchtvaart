package domein;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Bundelt alle Map-verwerkingen op één plaats, los van de repository-laag.
 * Cursusonderwerp: Collections/Map (groupingBy, toMap, merge-functies).
 * De methoden krijgen gewone lijsten binnen en hebben geen DAO's nodig: daardoor
 * zijn ze zonder Mockito testbaar (VluchtStatistiekTest). De DomeinController
 * haalt de lijsten op via de DAO's en geeft ze hier enkel door.
 * Static utility class (private constructor): geen toestand, dus geen objecten nodig.
 */
public final class VluchtStatistiek {

    private VluchtStatistiek() {
    }

    /**
     * Telt het aantal vluchten per maatschappij.
     * groupingBy groepeert de vluchten per sleutel (naam van de maatschappij);
     * TreeMap::new kiest de implementatie zodat de sleutels alfabetisch gesorteerd
     * zijn; Collectors.counting() levert als waarde het aantal vluchten in de groep
     * (een Long, dus Map&lt;String, Long&gt;).
     */
    public static Map<String, Long> aantalVluchtenPerMaatschappij(List<Vlucht> vluchten) {
        return vluchten.stream()
                .collect(Collectors.groupingBy(v -> v.getMaatschappij().getNaam(),
                        TreeMap::new, Collectors.counting()));
    }

    /**
     * Zoekt per vluchtnummer de vroegst vertrekkende vlucht.
     * toMap zet elke vlucht om naar één waarde met het vluchtnummer als sleutel,
     * maar SN123 vliegt elke dag: twee vluchten leveren dus dezelfde sleutel op.
     * Zonder merge-functie gooit toMap dan een IllegalStateException (duplicate key).
     * De merge-functie (v1, v2) -&gt; ... beslist welke vlucht blijft: die met de
     * vroegste vertrektijd. De 4de parameter TreeMap::new kan enkel samen met een
     * merge-functie meegegeven worden.
     */
    public static Map<String, Vlucht> vroegsteVluchtPerNummer(List<Vlucht> vluchten) {
        return vluchten.stream()
                .collect(Collectors.toMap(
                        Vlucht::getVluchtnummer,                       // sleutel
                        v -> v,                                        // waarde: de vlucht zelf
                        (v1, v2) -> v1.getVertrekTijd().isBefore(v2.getVertrekTijd()) ? v1 : v2,
                        TreeMap::new));
    }

    /**
     * Geeft de bezettingsgraad per vlucht, met de unieke vluchtsleutel (vluchtnummer
     * + datum) als Map-sleutel. Omdat die sleutel uniek is, is hier geen
     * merge-functie nodig, in tegenstelling tot vroegsteVluchtPerNummer. Bewust een
     * String als sleutel en geen Vlucht-object: een entiteit als Map-sleutel hangt
     * af van equals/hashCode, en dat is bij JPA-entiteiten lastig.
     */
    public static Map<String, Double> bezettingsgraadPerVlucht(List<Vlucht> vluchten) {
        return vluchten.stream()
                .collect(Collectors.toMap(Vlucht::getSleutel, Vlucht::getBezettingsgraad));
    }

    /**
     * Som van de omzet per boekingsklasse.
     * toMap met merge-functie BigDecimal::add: komt een klasse een tweede keer
     * voor, dan worden de twee prijzen opgeteld in plaats van dat de ene de andere
     * overschrijft. TreeMap met Klasse (een enum, dus Comparable) als sleutel
     * sorteert in de declaratievolgorde (ECONOMY, BUSINESS, FIRST), niet alfabetisch.
     */
    public static Map<Klasse, BigDecimal> omzetPerKlasse(List<Boeking> boekingen) {
        return boekingen.stream()
                .collect(Collectors.toMap(Boeking::getKlasse, Boeking::getPrijs,
                        BigDecimal::add, TreeMap::new));
    }

    /**
     * Geeft per vertrekluchthaven de vluchtnummers, één regel per luchthaven,
     * bv.:
     * <pre>
     *     AMS: KL1724
     *     BRU: SN123, SN501, SN123
     * </pre>
     * Twee stappen: eerst groupingBy op IATA-code van de vertrekluchthaven naar een
     * lijst vluchten (Collectors.toList()), daarna via entrySet() per koppel één
     * String "IATA: vluchtnummers", waarbij de vluchten binnen een regel op
     * vertrektijd gesorteerd worden.
     */
    public static String vertrekkenPerLuchthaven(List<Vlucht> vluchten) {
        Map<String, List<Vlucht>> perLuchthaven = vluchten.stream()
                .collect(Collectors.groupingBy(v -> v.getVertrekLuchthaven().getIataCode(),
                        TreeMap::new, Collectors.toList()));

        return perLuchthaven.entrySet().stream()
                .map(entry -> "%s: %s".formatted(entry.getKey(),
                        entry.getValue().stream()
                                .sorted(Comparator.comparing(Vlucht::getVertrekTijd))
                                .map(Vlucht::getVluchtnummer)
                                .collect(Collectors.joining(", "))))
                .collect(Collectors.joining("\n")); // "\n": zelfde resultaat op Mac en Windows
    }
}
