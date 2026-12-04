package repository;

import domein.Passagier;
import domein.Persoon;

import java.util.List;

/**
 * Repository-interface op de abstracte superklasse Persoon: findAll() en
 * get(id) (uit GenericDao) geven hier piloten én passagiers terug, polymorfie
 * dankzij @Entity met JOINED op Persoon.
 */
public interface PersoonDao extends GenericDao<Persoon> {

    /**
     * Zoekt piloten en passagiers samen op (deel van) hun naam: polymorfe zoekopdracht.
     */
    List<Persoon> zoekOpNaam(String deelVanNaam);

    /**
     * Zoekt de passagier met dit paspoortnummer op; paspoortnummer is uniek,
     * dus precies één resultaat of een exception.
     */
    Passagier geefPassagier(String paspoortnummer);
}
