package domein;

/**
 * De mogelijke types vliegtuig. Wordt in Vliegtuig opgeslagen via
 * @Enumerated(EnumType.STRING), zodat de naam van de constante in de databank
 * staat en niet een kwetsbaar ordinal-getal.
 */
public enum ToestelType {
    REGIONAAL, SMALLBODY, WIDEBODY
}
