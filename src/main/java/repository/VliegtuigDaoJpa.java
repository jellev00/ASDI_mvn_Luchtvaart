package repository;

import domein.Vliegtuig;
import jakarta.persistence.NoResultException;

/**
 * JPA-implementatie van VliegtuigDao.
 */
public class VliegtuigDaoJpa extends GenericDaoJpa<Vliegtuig> implements VliegtuigDao {

    /**
     * Geeft Vliegtuig.class door aan GenericDaoJpa, nodig voor em.find(...) en findAll().
     */
    public VliegtuigDaoJpa() {
        super(Vliegtuig.class);
    }

    /**
     * Zoekt het vliegtuig met deze registratie via de named query
     * Vliegtuig.findByRegistratie. getSingleResult() gooit een
     * NoResultException als er niets gevonden wordt; die JPA-exception vangen
     * we op en zetten we om naar een IllegalArgumentException, zodat de
     * bovenliggende lagen niets van JPA hoeven te weten. NonUniqueResultException
     * kan hier niet voorkomen: registratie is @Column(unique = true).
     * @throws IllegalArgumentException als er geen vliegtuig met deze registratie bestaat
     */
    @Override
    public Vliegtuig geefVliegtuig(String registratie) {
        try {
            return em.createNamedQuery("Vliegtuig.findByRegistratie", Vliegtuig.class)
                    .setParameter("registratie", registratie)
                    .getSingleResult();
        } catch (NoResultException ex) {
            throw new IllegalArgumentException("geen vliegtuig met registratie %s".formatted(registratie));
        }
    }
}
