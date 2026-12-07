package cz.sportres.filter;

import java.util.List;

/**
 * Pole, podle kterého lze filtrovat.
 *
 * @param name       název použitý ve filtru
 * @param path       cesta k atributu entity (např. {@code venue.name})
 * @param type       typ hodnoty atributu
 * @param collection zda první prvek cesty vede přes kolekci (použitelné jen s operátorem cv)
 */
public record FilterField(String name, List<String> path, Class<?> type, boolean collection) {
}
