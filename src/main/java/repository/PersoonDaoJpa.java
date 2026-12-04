package repository;

import domein.Passagier;
import domein.Persoon;
import jakarta.persistence.NoResultException;

import java.util.List;

/**
 * JPA-implementatie van PersoonDao.
 */
public class PersoonDaoJpa extends GenericDaoJpa<Persoon> implements PersoonDao {

    /**
     * Geeft Persoon.class door aan GenericDaoJpa, nodig voor em.find(...) en findAll().
     */
    public PersoonDaoJpa() {
        super(Persoon.class);
    }

    /**
     * Zoekt piloten en passagiers op (deel van) hun naam via de named query
     * Persoon.findByNaam.
     * % is het jokerteken bij LIKE: "peeters" vindt ook "Jan Peeters" en "Jana Peeters".
     */
    @Override
    public List<Persoon> zoekOpNaam(String deelVanNaam) {
        return em.createNamedQuery("Persoon.findByNaam", Persoon.class)
                .setParameter("naam", "%" + deelVanNaam + "%")
                .getResultList();
    }

    /**
     * Zoekt de passagier met dit paspoortnummer via de named query
     * Passagier.findByPaspoortnummer. getSingleResult() gooit een
     * NoResultException als er niets gevonden wordt; die wordt hier omgezet
     * naar een IllegalArgumentException zodat de bovenliggende lagen niets
     * van JPA hoeven te weten.
     * @throws IllegalArgumentException als er geen passagier met dit paspoortnummer bestaat
     */
    @Override
    public Passagier geefPassagier(String paspoortnummer) {
        try {
            return em.createNamedQuery("Passagier.findByPaspoortnummer", Passagier.class)
                    .setParameter("paspoortnummer", paspoortnummer)
                    .getSingleResult();
        } catch (NoResultException ex) {
            throw new IllegalArgumentException("geen passagier met paspoortnummer %s".formatted(paspoortnummer));
        }
    }
}
