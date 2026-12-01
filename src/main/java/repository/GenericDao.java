package repository;

import java.util.List;

/*
 * Generieke DAO (Data Access Object) - uit Slides_JPA_structuur.
 *
 * De gewone databankbewerkingen (CRUD + transacties) staan hier ÉÉN keer,
 * los van het type entiteit. T is de type parameter: bij VluchtDao wordt T Vlucht,
 * bij BoekingDao wordt T Boeking, ... Zo vermijden we dubbele code (doel van generics).
 *
 * <U> bij get en exists is een generieke METHODE: het type van de sleutel ligt pas
 * vast bij het oproepen (bij ons altijd Long, omdat alle @Id's Long zijn).
 */
public interface GenericDao<T> {

    List<T> findAll();

    <U> T get(U id);

    T update(T object);

    void delete(T object);

    void insert(T object);

    <U> boolean exists(U id);

    void closePersistency();

    void startTransaction();

    void commitTransaction();

    void rollbackTransaction();
}
