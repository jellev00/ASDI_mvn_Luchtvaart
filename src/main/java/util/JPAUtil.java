package util;

import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/*
 * Rechtstreeks uit de cursus (Java_Persistence_API.pdf, 3.3.1).
 * Een EntityManagerFactory aanmaken duurt lang: één keer per applicatie,
 * bijgehouden in deze utility class. Een EntityManagerFactory is thread-safe en
 * mag gedeeld worden; een EntityManager niet.
 *
 * "luchtvaart" = de naam van de persistence unit in persistence.xml.
 * Lombok @Getter op een static attribuut maakt JPAUtil.getENTITY_MANAGER_FACTORY().
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE) // niemand mag een JPAUtil-object maken
public class JPAUtil {

    @Getter
    private static final EntityManagerFactory ENTITY_MANAGER_FACTORY =
            Persistence.createEntityManagerFactory("luchtvaart");
}
