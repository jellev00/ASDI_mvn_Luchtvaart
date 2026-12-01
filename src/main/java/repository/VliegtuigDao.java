package repository;

import domein.Vliegtuig;

public interface VliegtuigDao extends GenericDao<Vliegtuig> {

    // registratie is uniek: precies één vliegtuig of een exception
    Vliegtuig geefVliegtuig(String registratie);
}
