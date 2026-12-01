package repository;

import domein.Luchthaven;
import jakarta.persistence.NoResultException;

public class LuchthavenDaoJpa extends GenericDaoJpa<Luchthaven> implements LuchthavenDao {

    public LuchthavenDaoJpa() {
        super(Luchthaven.class);
    }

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
