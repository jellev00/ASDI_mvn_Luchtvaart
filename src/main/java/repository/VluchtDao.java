package repository;

import domein.Vlucht;

import java.util.List;

/**
 * Specifieke repository-operaties voor Vlucht die niet in GenericDao staan.
 * Door {@code extends GenericDao<Vlucht>} heeft een VluchtDao ook alle
 * CRUD-methoden, met T vervangen door Vlucht.
 */
public interface VluchtDao extends GenericDao<Vlucht> {

    /**
     * Zoekt alle vluchten met dit vluchtnummer. Een vluchtnummer is niet
     * uniek (SN123 vliegt elke dag), daarom een List in plaats van één vlucht.
     */
    List<Vlucht> geefVluchtenMetNummer(String vluchtnummer);
}
