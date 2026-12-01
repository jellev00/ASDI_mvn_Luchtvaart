package repository;

import domein.Passagier;
import domein.Persoon;
import jakarta.persistence.NoResultException;

import java.util.List;

public class PersoonDaoJpa extends GenericDaoJpa<Persoon> implements PersoonDao {

    public PersoonDaoJpa() {
        super(Persoon.class);
    }

    @Override
    public List<Persoon> zoekOpNaam(String deelVanNaam) {
        // % = jokerteken bij LIKE: "peeters" vindt ook "Jan Peeters" en "Jana Peeters"
        return em.createNamedQuery("Persoon.findByNaam", Persoon.class)
                .setParameter("naam", "%" + deelVanNaam + "%")
                .getResultList();
    }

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
