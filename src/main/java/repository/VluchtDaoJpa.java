package repository;

import domein.Vlucht;

import java.util.List;

/**
 * JPA-implementatie van VluchtDao. Erft alle gewone CRUD-bewerkingen van
 * GenericDaoJpa&lt;Vlucht&gt; en implementeert enkel de extra methode uit
 * VluchtDao.
 */
public class VluchtDaoJpa extends GenericDaoJpa<Vlucht> implements VluchtDao {

    /**
     * Geeft Vlucht.class door aan GenericDaoJpa, nodig voor em.find(...) en findAll().
     */
    public VluchtDaoJpa() {
        super(Vlucht.class);
    }

    /**
     * Zoekt alle vluchten met dit vluchtnummer via de named query
     * Vlucht.findByVluchtnummer.
     * @return de gevonden vluchten, of een lege lijst als er geen gevonden worden
     */
    @Override
    public List<Vlucht> geefVluchtenMetNummer(String vluchtnummer) {
        return em.createNamedQuery("Vlucht.findByVluchtnummer", Vlucht.class)
                .setParameter("nummer", vluchtnummer)
                .getResultList();
    }
}
