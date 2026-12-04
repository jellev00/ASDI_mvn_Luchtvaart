package util;

import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Houdt de ene EntityManagerFactory van de hele applicatie bij. Zit onder de
 * repository-laag: elke GenericDaoJpa haalt hier zijn (gedeelde) EntityManager
 * vandaan.
 * Cursusonderwerp: JPA. Een EntityManagerFactory aanmaken is traag, dus wordt
 * dat maar één keer per applicatie gedaan; een EntityManagerFactory is
 * thread-safe en mag gedeeld worden, een EntityManager niet.
 * "luchtvaart" is de naam van de persistence unit in persistence.xml.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE) // niemand mag een JPAUtil-object maken
public class JPAUtil {

    // Lombok @Getter op dit static attribuut maakt JPAUtil.getENTITY_MANAGER_FACTORY()
    @Getter
    private static final EntityManagerFactory ENTITY_MANAGER_FACTORY =
            Persistence.createEntityManagerFactory("luchtvaart");
}
