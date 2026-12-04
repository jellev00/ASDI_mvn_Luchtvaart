package repository;

import domein.Vliegtuig;

/**
 * Specifieke repository-operaties voor Vliegtuig boven op GenericDao&lt;Vliegtuig&gt;.
 */
public interface VliegtuigDao extends GenericDao<Vliegtuig> {

    /**
     * Zoekt het vliegtuig met deze registratie op; registratie is uniek, dus
     * precies één resultaat of een exception.
     */
    Vliegtuig geefVliegtuig(String registratie);
}
