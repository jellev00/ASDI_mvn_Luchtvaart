package repository;

import domein.Boeking;

public class BoekingDaoJpa extends GenericDaoJpa<Boeking> implements BoekingDao {

    public BoekingDaoJpa() {
        super(Boeking.class);
    }
}
