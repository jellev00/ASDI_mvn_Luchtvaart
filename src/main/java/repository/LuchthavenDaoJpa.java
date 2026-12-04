package repository;

import domein.Luchthaven;
import jakarta.persistence.NoResultException;

/**
 * JPA-implementatie van LuchthavenDao.
 */
public class LuchthavenDaoJpa extends GenericDaoJpa<Luchthaven> implements LuchthavenDao {

    /**
     * Geeft Luchthaven.class door aan GenericDaoJpa, nodig voor em.find(...) en findAll().
     */
    public LuchthavenDaoJpa() {
        super(Luchthaven.class);
    }

    /**
     * Zoekt de luchthaven met deze IATA-code via de named query
     * Luchthaven.findByIataCode. getSingleResult() gooit een
     * NoResultException als er niets gevonden wordt; die wordt hier omgezet
     * naar een IllegalArgumentException zodat de bovenliggende lagen niets
     * van JPA hoeven te weten.
     * @throws IllegalArgumentException als er geen luchthaven met deze code bestaat
     */
    @Override
    public Luchthaven geefLuchthaven(String iataCode) {
        try {
            return em.createNamedQuery("Luchthaven.findByIataCode", Luchthaven.class)
                    .setParameter("code", iataCode)
                    .getSingleResult();
        } catch (NoResultException ex) {
            throw new IllegalArgumentException("geen luchthaven met code %s".formatted(iataCode));
        }
    }
}
