package repository;

import domein.Vlucht;

import java.util.List;

/*
 * Erft alle gewone bewerkingen van GenericDaoJpa<Vlucht> en implementeert
 * de extra methode uit VluchtDao.
 * super(Vlucht.class): geeft de klasse door die GenericDaoJpa nodig heeft voor
 * em.find(...) en findAll().
 */
public class VluchtDaoJpa extends GenericDaoJpa<Vlucht> implements VluchtDao {

    public VluchtDaoJpa() {
        super(Vlucht.class);
    }

    @Override
    public List<Vlucht> geefVluchtenMetNummer(String vluchtnummer) {
        // getResultList(): lege lijst als er niets gevonden wordt (geen exception)
        return em.createNamedQuery("Vlucht.findByVluchtnummer", Vlucht.class)
                .setParameter("nummer", vluchtnummer)
                .getResultList();
    }
}
