package repository;

import domein.Vlucht;

import java.util.List;

/*
 * Specifieke operaties voor Vlucht die niet in GenericDao staan.
 * Door "extends GenericDao<Vlucht>" heeft een VluchtDao ook alle CRUD-methoden,
 * met T vervangen door Vlucht.
 */
public interface VluchtDao extends GenericDao<Vlucht> {

    // Een vluchtnummer is NIET uniek (SN123 vliegt elke dag): daarom een List.
    List<Vlucht> geefVluchtenMetNummer(String vluchtnummer);
}
