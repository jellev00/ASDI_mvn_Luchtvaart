package repository;

import domein.Boeking;

/*
 * Voorlopig geen extra methoden: alle bewerkingen komen uit GenericDao<Boeking>.
 *
 * Waarom dan toch een eigen interface (in plaats van GenericDao<Boeking> in de
 * DomeinController)? Voor Mockito (fase 5): @InjectMocks zoekt per constructor-
 * parameter een mock van het juiste TYPE. Door type erasure zijn GenericDao<Boeking>
 * en GenericDao<Vlucht> tijdens het uitvoeren hetzelfde type GenericDao, en ook een
 * VluchtDao-mock "is een" GenericDao. Met een eigen interface per DAO is elk
 * constructor-type uniek en kan Mockito niet de verkeerde mock injecteren.
 */
public interface BoekingDao extends GenericDao<Boeking> {
}
