package domein;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/*
 * FASE 6: eigen generieke methoden (leerstof Generics.pdf).
 * Elke methode toont een andere vorm:
 *
 *   sleutelMetHoogsteWaarde  type parameters met een UPPER BOUND  <K, V extends Comparable<V>>
 *   toonNamen                UPPER BOUNDED WILDCARD               List<? extends Persoon>
 *   mapNaarString            UNBOUNDED WILDCARD                   Map<?, ?>
 *
 * static utility class: geen toestand, dus geen objecten nodig.
 */
public final class GeneriekeMethoden {

    private GeneriekeMethoden() {
    }

    /*
     * Geeft de sleutel met de grootste waarde terug, voor EENDER welke Map.
     *
     * <K, V extends Comparable<V>> = de type parameter section, tussen de modifiers
     * en het returntype. Daar DECLAREER je de onbekende types.
     *  - K: type van de sleutel, mag alles zijn (we doen er niets mee behalve teruggeven)
     *  - V: type van de waarde. Upper bound: V moet Comparable<V> zijn, anders kan
     *       je twee waarden niet vergelijken (geen compareTo). Integer, Long, Double,
     *       BigDecimal, String, enums... voldoen allemaal.
     *       Geef je een Map met waarden die niet Comparable zijn, dan weigert de
     *       COMPILER de oproep (typecontrole tijdens compilatie).
     *
     * Verwerking via entrySet(): elk koppel (Map.Entry) heeft getKey() en getValue().
     * Optional: een lege Map heeft geen maximum. Zo hoeft de aanroeper niet met null
     * te werken.
     */
    public static <K, V extends Comparable<V>> Optional<K> sleutelMetHoogsteWaarde(Map<K, V> map) {
        if (map == null) {
            throw new IllegalArgumentException("map mag niet null zijn");
        }
        return map.entrySet().stream()
                .max(Map.Entry.comparingByValue()) // vergelijkt de waarden met compareTo
                .map(Map.Entry::getKey);
    }

    /*
     * Namen van eender welke lijst personen, gescheiden door een komma.
     *
     * Waarom een wildcard? Een List<Piloot> is GEEN List<Persoon>, ook al is Piloot
     * een subklasse van Persoon (anders zou je een Passagier in een lijst piloten
     * kunnen stoppen). Met List<Persoon> als parameter zou toonNamen(vlucht.getPiloten())
     * dus niet compileren.
     * List<? extends Persoon> aanvaardt List<Persoon>, List<Piloot> en List<Passagier>.
     *
     * PECS: de lijst LEVERT gegevens aan de methode (we lezen er enkel uit), ze is
     * een Producer -> Extends. Iets toevoegen (behalve null) kan niet.
     */
    public static String toonNamen(List<? extends Persoon> personen) {
        if (personen == null) {
            throw new IllegalArgumentException("lijst mag niet null zijn");
        }
        return personen.stream()
                .map(Persoon::getNaam) // elk element is minstens een Persoon
                .collect(Collectors.joining(", "));
    }

    /*
     * Zet een Map om naar één String: één regel "sleutel: waarde" per koppel,
     * in de volgorde van de Map (bij een TreeMap dus gesorteerd).
     *
     * Map<?, ?>: unbounded wildcard. De methode gebruikt enkel toString() van de
     * sleutels en waarden, en dat is een methode van Object. Het type maakt dus
     * niet uit (Generics.pdf 5.5: "Gebruikt de methode enkel methoden van Object,
     * gebruik dan een unbounded wildcard").
     *
     * "\n" en niet System.lineSeparator(): dat is "\r\n" op Windows en "\n" op Mac,
     * en dan zouden de tests op het ene toestel slagen en op het andere falen.
     */
    public static String mapNaarString(Map<?, ?> map) {
        if (map == null) {
            throw new IllegalArgumentException("map mag niet null zijn");
        }
        return map.entrySet().stream()
                .map(e -> "%s: %s".formatted(e.getKey(), e.getValue()))
                .collect(Collectors.joining("\n"));
    }
}
