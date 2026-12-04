package repository;

import domein.Boeking;

/**
 * JPA-implementatie van BoekingDao; erft alle CRUD-bewerkingen rechtstreeks
 * van GenericDaoJpa&lt;Boeking&gt;.
 */
public class BoekingDaoJpa extends GenericDaoJpa<Boeking> implements BoekingDao {

    /**
     * Geeft Boeking.class door aan GenericDaoJpa, nodig voor em.find(...) en findAll().
     */
    public BoekingDaoJpa() {
        super(Boeking.class);
    }
}
