package repository;

import domein.Boeking;

/**
 * Repository-interface voor Boeking; voorlopig zonder extra methoden boven op
 * GenericDao&lt;Boeking&gt;. Toch een eigen interface in plaats van rechtstreeks
 * GenericDao&lt;Boeking&gt; in de DomeinController: voor Mockito zoekt
 * @InjectMocks per constructorparameter een mock van het juiste TYPE. Door
 * type erasure zijn GenericDao&lt;Boeking&gt; en GenericDao&lt;Vlucht&gt;
 * tijdens het uitvoeren hetzelfde type GenericDao, dus zou ook een VluchtDao-mock
 * daar "een" GenericDao zijn. Met een eigen interface per DAO is elk
 * constructortype uniek en kan Mockito niet de verkeerde mock injecteren.
 */
public interface BoekingDao extends GenericDao<Boeking> {
}
