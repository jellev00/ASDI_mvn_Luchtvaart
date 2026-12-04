package repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import util.JPAUtil;

import java.util.List;

/**
 * JPA-implementatie van GenericDao&lt;T&gt;, de generieke basis voor alle
 * concrete DAO's (VluchtDaoJpa, BoekingDaoJpa, ...).
 * Cursusonderwerp: JPA en Generics. static emf/em: alle DAO-objecten delen
 * dezelfde EntityManager en dus dezelfde persistence context en transactie,
 * zodat een transactie gestart via de ene DAO ook een insert via een andere
 * DAO omvat. De factory komt uit JPAUtil zodat er maar één
 * EntityManagerFactory in de hele applicatie bestaat (aanmaken is traag).
 */
public class GenericDaoJpa<T> implements GenericDao<T> {

    // static: één gedeelde EntityManagerFactory/EntityManager voor alle DAO's
    private static final EntityManagerFactory emf = JPAUtil.getENTITY_MANAGER_FACTORY();
    // protected: subklassen (bv. VluchtDaoJpa) gebruiken em voor hun eigen named queries
    protected static final EntityManager em = emf.createEntityManager();

    // Class<T>: door type erasure bestaat T niet meer tijdens het uitvoeren,
    // maar em.find(...) en de query in findAll hebben de klasse wel nodig.
    private final Class<T> type;

    /**
     * Onthoudt de entiteitsklasse die subklassen via super(...) doorgeven.
     */
    public GenericDaoJpa(Class<T> type) {
        this.type = type;
    }

    /**
     * Sluit de gedeelde EntityManager en EntityManagerFactory.
     */
    @Override
    public void closePersistency() {
        em.close();
        emf.close();
    }

    /**
     * Start een nieuwe transactie op de gedeelde EntityManager.
     */
    @Override
    public void startTransaction() {
        em.getTransaction().begin();
    }

    /**
     * Rondt de lopende transactie af.
     */
    @Override
    public void commitTransaction() {
        em.getTransaction().commit();
    }

    /**
     * Draait de lopende transactie terug, als die nog actief is. Mislukt de
     * commit zelf, dan is de transactie al niet meer actief en zou rollback()
     * een IllegalStateException geven; daarom wordt isActive() eerst gecontroleerd.
     */
    @Override
    public void rollbackTransaction() {
        if (em.getTransaction().isActive()) {
            em.getTransaction().rollback();
        }
    }

    /**
     * Geeft alle entiteiten van type T terug via een JPQL-query.
     * getSimpleName(): de naam van een entiteit in JPQL is standaard de korte
     * klassenaam ("Vlucht"), niet de volledige naam met package.
     */
    @Override
    public List<T> findAll() {
        return em.createQuery("SELECT e FROM " + type.getSimpleName() + " e", type)
                .getResultList();
    }

    /**
     * Zoekt één entiteit op haar sleutel.
     * @return de entiteit, of null als er geen entiteit met deze sleutel is
     */
    @Override
    public <U> T get(U id) {
        return em.find(type, id);
    }

    /**
     * Schrijft een detached object naar de databank via merge.
     * @return het managed object
     */
    @Override
    public T update(T object) {
        return em.merge(object);
    }

    /**
     * Verwijdert een entiteit. remove werkt enkel op een managed object,
     * daarom wordt object eerst via merge managed gemaakt.
     */
    @Override
    public void delete(T object) {
        em.remove(em.merge(object));
    }

    /**
     * Voegt een nieuwe entiteit toe via persist (enkel voor nieuwe entiteiten).
     */
    @Override
    public void insert(T object) {
        em.persist(object);
    }

    /**
     * Gaat na of er een entiteit met deze sleutel bestaat.
     */
    @Override
    public <U> boolean exists(U id) {
        return em.find(type, id) != null;
    }
}
