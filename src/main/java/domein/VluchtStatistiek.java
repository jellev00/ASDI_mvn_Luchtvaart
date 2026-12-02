package domein;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/*
 * FASE 6: alle Map-verwerkingen op één plaats (zoals BierWinkel.java in de oefening).
 * De methoden krijgen gewone lijsten binnen en hebben GEEN DAO's nodig: daardoor
 * test je ze zonder Mockito (VluchtStatistiekTest). De DomeinController haalt de
 * lijsten op via de DAO's en geeft ze door.
 *
 * Overzicht (leerstof Collections_Map.pdf, hoofdstuk 7 "Van Collection naar Map"):
 *
 *   aantalVluchtenPerMaatschappij  groupingBy(sleutel, TreeMap::new, counting())
 *   vroegsteVluchtPerNummer        toMap(sleutel, waarde, MERGE-FUNCTIE, TreeMap::new)
 *   bezettingsgraadPerVlucht       toMap(sleutel, waarde)   - sleutel is uniek
 *   omzetPerKlasse                 toMap(sleutel, waarde, BigDecimal::add, TreeMap::new)
 *   vertrekkenPerLuchthaven        groupingBy(..., toList()) + entrySet() -> één String
 */
public final class VluchtStatistiek {

    private VluchtStatistiek() {
    }

    /*
     * groupingBy: de vluchten worden GEGROEPEERD per sleutel (naam van de maatschappij).
     *  - TreeMap::new kiest de implementatie: sleutels alfabetisch gesorteerd.
     *  - Collectors.counting() bepaalt de waarde: het aantal vluchten in de groep.
     *    counting() geeft een Long, daarom Map<String, Long>.
     */
    public static Map<String, Long> aantalVluchtenPerMaatschappij(List<Vlucht> vluchten) {
        return vluchten.stream()
                .collect(Collectors.groupingBy(v -> v.getMaatschappij().getNaam(),
                        TreeMap::new, Collectors.counting()));
    }

    /*
     * toMap: elke vlucht wordt één waarde in de Map, met het vluchtnummer als sleutel.
     *
     * DE VALKUIL: SN123 vliegt elke dag, dus twee vluchten leveren dezelfde sleutel op.
     * Zonder merge-functie gooit toMap dan een IllegalStateException (duplicate key).
     * De merge-functie (v1, v2) -> ... beslist welke waarde blijft: hier de vlucht
     * met de vroegste vertrektijd.
     * De 4de parameter TreeMap::new kan enkel als je ook een merge-functie meegeeft.
     */
    public static Map<String, Vlucht> vroegsteVluchtPerNummer(List<Vlucht> vluchten) {
        return vluchten.stream()
                .collect(Collectors.toMap(
                        Vlucht::getVluchtnummer,                       // sleutel
                        v -> v,                                        // waarde: de vlucht zelf
                        (v1, v2) -> v1.getVertrekTijd().isBefore(v2.getVertrekTijd()) ? v1 : v2,
                        TreeMap::new));
    }

    /*
     * toMap zonder merge-functie: dat mag hier, want de sleutel (vluchtnummer + datum)
     * is UNIEK. Dit is precies het verschil met vroegsteVluchtPerNummer.
     * Bewust een String als sleutel en geen Vlucht: een entiteit als Map-sleutel
     * hangt af van equals/hashCode, en dat is bij JPA-entiteiten lastig.
     */
    public static Map<String, Double> bezettingsgraadPerVlucht(List<Vlucht> vluchten) {
        return vluchten.stream()
                .collect(Collectors.toMap(Vlucht::getSleutel, Vlucht::getBezettingsgraad));
    }

    /*
     * toMap met merge-functie om te SOMMEREN: komt een klasse een tweede keer voor,
     * dan worden de twee prijzen opgeteld met BigDecimal::add.
     * Waarom niet groupingBy? In de les zagen we groupingBy enkel met counting().
     * Met toMap + merge-functie blijven we binnen de leerstof en tonen we dat we
     * begrijpen wat de merge-functie doet.
     * TreeMap met een enum als sleutel: enums zijn Comparable, ze worden gesorteerd
     * in de volgorde van declaratie (ECONOMY, BUSINESS, FIRST), niet alfabetisch.
     */
    public static Map<Klasse, BigDecimal> omzetPerKlasse(List<Boeking> boekingen) {
        return boekingen.stream()
                .collect(Collectors.toMap(Boeking::getKlasse, Boeking::getPrijs,
                        BigDecimal::add, TreeMap::new));
    }

    /*
     * Twee stappen:
     *  1. Lijst -> Map: groupingBy op IATA-code van de vertrekluchthaven, met als
     *     waarde de lijst vluchten (Collectors.toList()).
     *  2. Map -> één String via entrySet(): per koppel één regel "BRU: SN123, SN501".
     *     Binnen een regel worden de vluchten op vertrektijd gesorteerd.
     * Resultaat bv.:
     *     AMS: KL1724
     *     BRU: SN123, SN501, SN123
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
