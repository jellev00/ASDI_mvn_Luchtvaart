package repository;

import java.util.List;

/**
 * Generieke DAO (Data Access Object): de gewone databankbewerkingen (CRUD +
 * transacties) staan hier één keer, los van het type entiteit. Zit in de
 * repository-laag, onder de DomeinController en boven GenericDaoJpa/JPA.
 * Cursusonderwerp: Generics. T is de type parameter van de klasse: bij
 * VluchtDao wordt T Vlucht, bij BoekingDao wordt T Boeking, enzovoort, zodat
 * dezelfde CRUD-code niet per entiteit herschreven moet worden.
 * &lt;U&gt; bij get en exists is een generieke METHODE: het type van de sleutel
 * ligt pas vast bij het oproepen (bij ons altijd Long, want elke @Id is Long).
 */
public interface GenericDao<T> {

    /**
     * Geeft alle entiteiten van type T terug.
     */
    List<T> findAll();

    /**
     * Zoekt één entiteit op haar sleutel, of null als ze niet bestaat.
     */
    <U> T get(U id);

    /**
     * Schrijft een gewijzigd (detached) object naar de databank en geeft het
     * managed object terug.
     */
    T update(T object);

    /**
     * Verwijdert een entiteit uit de databank.
     */
    void delete(T object);

    /**
     * Voegt een nieuwe entiteit toe aan de databank.
     */
    void insert(T object);

    /**
     * Gaat na of er een entiteit met deze sleutel bestaat.
     */
    <U> boolean exists(U id);

    /**
     * Sluit de EntityManager en EntityManagerFactory.
     */
    void closePersistency();

    /**
     * Start een nieuwe transactie.
     */
    void startTransaction();

    /**
     * Rondt de lopende transactie af.
     */
    void commitTransaction();

    /**
     * Draait de lopende transactie terug.
     */
    void rollbackTransaction();
}
