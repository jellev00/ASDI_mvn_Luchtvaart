package domein;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Bundelt eigen generieke methoden, los van de repository-laag.
 * Cursusonderwerp: Generics. Elke methode toont een andere vorm:
 * sleutelMetHoogsteWaarde (type parameters met een upper bound), toonNamen
 * (upper bounded wildcard) en mapNaarString (unbounded wildcard).
 * Static utility class (private constructor): geen toestand, dus geen objecten nodig.
 */
public final class GeneriekeMethoden {

    private GeneriekeMethoden() {
    }

    /**
     * Geeft de sleutel met de grootste waarde terug, voor eender welke Map.
     * {@code <K, V extends Comparable<V>>} is de type parameter section: K is het
     * type van de sleutel (vrij, enkel teruggegeven) en V het type van de waarde,
     * met als upper bound Comparable&lt;V&gt; omdat twee waarden anders niet
     * vergelijkbaar zijn (geen compareTo). Door type erasure bestaat deze controle
     * enkel tijdens compilatie: de compiler weigert de oproep als V geen
     * Comparable is. Optional: een lege Map heeft geen maximum, zo moet de
     * aanroeper niet met null werken.
     */
    public static <K, V extends Comparable<V>> Optional<K> sleutelMetHoogsteWaarde(Map<K, V> map) {
        if (map == null) {
            throw new IllegalArgumentException("map mag niet null zijn");
        }
        return map.entrySet().stream()
                .max(Map.Entry.comparingByValue()) // vergelijkt de waarden met compareTo
                .map(Map.Entry::getKey);
    }

    /**
     * Geeft de namen van eender welke lijst personen terug, gescheiden door een komma.
     * Een {@code List<Piloot>} is géén {@code List<Persoon>} (ook al is Piloot een
     * subklasse van Persoon), anders zou je een Passagier in een lijst piloten
     * kunnen stoppen. {@code List<? extends Persoon>} (upper bounded wildcard)
     * aanvaardt wel List&lt;Persoon&gt;, List&lt;Piloot&gt; én List&lt;Passagier&gt;.
     * Volgens PECS is de lijst hier een Producer (ze levert gegevens aan de
     * methode, we lezen enkel), dus Extends; iets toevoegen kan niet.
     */
    public static String toonNamen(List<? extends Persoon> personen) {
        if (personen == null) {
            throw new IllegalArgumentException("lijst mag niet null zijn");
        }
        return personen.stream()
                .map(Persoon::getNaam) // elk element is minstens een Persoon
                .collect(Collectors.joining(", "));
    }

    /**
     * Zet een Map om naar één String: één regel "sleutel: waarde" per koppel, in
     * de volgorde van de Map (bij een TreeMap dus gesorteerd).
     * {@code Map<?, ?>} is een unbounded wildcard: de methode gebruikt enkel
     * toString() van sleutels en waarden, een methode van Object, dus maakt het
     * concrete type niet uit. "\n" en niet System.lineSeparator(): dat laatste is
     * "\r\n" op Windows en "\n" op Mac, waardoor tests op het ene toestel zouden
     * slagen en op het andere falen.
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
