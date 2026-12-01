package repository;

import domein.Vliegtuig;
import jakarta.persistence.NoResultException;

/*
 * Zelfde patroon als BierDaoJpa.getBierByName in de slides:
 * getSingleResult() gooit een NoResultException als er niets gevonden wordt.
 * Die JPA-exception vangen we op en zetten we om naar een IllegalArgumentException,
 * zodat de bovenliggende lagen niets van JPA hoeven te weten.
 * (NonUniqueResultException kan hier niet: registratie is @Column(unique = true).)
 */
public class VliegtuigDaoJpa extends GenericDaoJpa<Vliegtuig> implements VliegtuigDao {

    public VliegtuigDaoJpa() {
        super(Vliegtuig.class);
    }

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
