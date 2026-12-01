package repository;

import domein.Luchthaven;

public interface LuchthavenDao extends GenericDao<Luchthaven> {

    // iataCode is uniek: precies één luchthaven of een exception
    Luchthaven geefLuchthaven(String iataCode);
}
