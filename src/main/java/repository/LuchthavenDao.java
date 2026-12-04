package repository;

import domein.Luchthaven;

/**
 * Specifieke repository-operaties voor Luchthaven boven op GenericDao&lt;Luchthaven&gt;.
 */
public interface LuchthavenDao extends GenericDao<Luchthaven> {

    /**
     * Zoekt de luchthaven met deze IATA-code op; iataCode is uniek, dus
     * precies één resultaat of een exception.
     */
    Luchthaven geefLuchthaven(String iataCode);
}
