package domein;

/**
 * De boekingsklassen van een vlucht, gebruikt in Boeking en in de
 * Map-verwerkingen van VluchtStatistiek (bv. omzetPerKlasse).
 * De declaratievolgorde is ook de "natuurlijke" volgorde, want enums zijn
 * Comparable: een TreeMap<Klasse, ...> toont de klassen dus in deze volgorde,
 * niet alfabetisch.
 */
public enum Klasse {
    ECONOMY, BUSINESS, FIRST
}
