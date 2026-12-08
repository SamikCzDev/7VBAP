package cz.sportres.filter;

import java.util.List;

/**
 * A field that can be filtered by.
 *
 * @param name       name used in the filter
 * @param path       path to the entity attribute (e.g. {@code venue.name})
 * @param type       type of the attribute value
 * @param collection whether the first path element is a collection (usable only with the cv operator)
 */
public record FilterField(String name, List<String> path, Class<?> type, boolean collection) {
}
