package repository;

import domein.Passagier;
import domein.Persoon;

import java.util.List;

/*
 * DAO op de ABSTRACTE superklasse Persoon: findAll() en get(id) geven hier
 * piloten EN passagiers terug (polymorfie dankzij @Entity + JOINED).
 */
public interface PersoonDao extends GenericDao<Persoon> {

    // polymorfe zoekopdracht: piloten en passagiers samen
    List<Persoon> zoekOpNaam(String deelVanNaam);

    // paspoortnummer is uniek: precies één passagier of een exception
    Passagier geefPassagier(String paspoortnummer);
}
