package repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import util.JPAUtil;

import java.util.List;

/*
 * JPA-implementatie van GenericDao<T> - gebaseerd op Slides_JPA_structuur.
 *
 * STATIC emf en em: alle DAO-objecten (VluchtDaoJpa, BoekingDaoJpa, ...) delen
 * dezelfde EntityManager en dus dezelfde persistence context en transactie.
 * Daarom maakt het niet uit via welke DAO je startTransaction/commitTransaction
 * oproept: een transactie gestart via vluchtRepo omvat ook een insert via boekingRepo.
 *
 * Verschil met de slides: de factory komt uit JPAUtil in plaats van een eigen
 * Persistence.createEntityManagerFactory(PU_NAME). Zo bestaat er maar één
 * EntityManagerFactory in de hele applicatie (aanmaken is traag, zie cursus 3.3.1).
 *
 * em is PROTECTED: de subklassen (bv. VluchtDaoJpa) gebruiken hem voor hun eigen
 * named queries.
 */
public class GenericDaoJpa<T> implements GenericDao<T> {

    private static final EntityManagerFactory emf = JPAUtil.getENTITY_MANAGER_FACTORY();
    protected static final EntityManager em = emf.createEntityManager();

    // De Class van T bijhouden: door type erasure bestaat T niet meer tijdens
    // het uitvoeren, maar em.find(...) en de query in findAll hebben de klasse nodig.
    private final Class<T> type;

    public GenericDaoJpa(Class<T> type) {
        this.type = type;
    }

    @Override
    public void closePersistency() {
        em.close();
        emf.close();
    }

    @Override
    public void startTransaction() {
        em.getTransaction().begin();
    }

    @Override
    public void commitTransaction() {
        em.getTransaction().commit();
    }

    @Override
    public void rollbackTransaction() {
        // Mislukt de commit zelf, dan is de transactie al niet meer actief en zou
        // rollback() een IllegalStateException geven. Daarom eerst controleren.
        if (em.getTransaction().isActive()) {
            em.getTransaction().rollback();
        }
    }

    @Override
    public List<T> findAll() {
        // getSimpleName(): de naam van een entiteit in JPQL is standaard de korte
        // klassenaam ("Vlucht"), niet de volledige naam met package ("domein.Vlucht").
        return em.createQuery("SELECT e FROM " + type.getSimpleName() + " e", type)
                .getResultList();
    }

    @Override
    public <U> T get(U id) {
        return em.find(type, id); // null als er geen entiteit met deze sleutel is
    }

    @Override
    public T update(T object) {
        // merge: voor een DETACHED object. Geeft het MANAGED object terug.
        return em.merge(object);
    }

    @Override
    public void delete(T object) {
        // remove werkt enkel op een managed object; merge maakt het managed.
        em.remove(em.merge(object));
    }

    @Override
    public void insert(T object) {
        em.persist(object); // enkel voor NIEUWE entiteiten
    }

    @Override
    public <U> boolean exists(U id) {
        return em.find(type, id) != null;
    }
}
