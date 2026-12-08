package cz.sportres.filter;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The fields the API allows filtering by for a given entity. Anything else is rejected. */
public final class FilterableFields {

    private final Map<String, FilterField> fields;

    private FilterableFields(Map<String, FilterField> fields) {
        this.fields = Map.copyOf(fields);
    }

    public static Builder builder() {
        return new Builder();
    }

    public FilterField get(String name) {
        FilterField field = fields.get(name);
        if (field == null) {
            throw new InvalidFilterException("Unknown field '" + name + "'. Allowed fields: "
                    + String.join(", ", fields.keySet().stream().sorted().toList()));
        }
        return field;
    }

    public static final class Builder {

        private final Map<String, FilterField> fields = new LinkedHashMap<>();

        private Builder() {
        }

        /** An entity attribute with the same name as the one used in the filter. */
        public Builder field(String name, Class<?> type) {
            return field(name, name, type);
        }

        /** An attribute reachable through a dotted path, e.g. {@code venue.name}. */
        public Builder field(String name, String path, Class<?> type) {
            fields.put(name, new FilterField(name, splitPath(path), type, false));
            return this;
        }

        /** An attribute of collection elements, e.g. {@code sports.name}; filtered with the cv operator. */
        public Builder collection(String name, String path, Class<?> elementType) {
            fields.put(name, new FilterField(name, splitPath(path), elementType, true));
            return this;
        }

        public FilterableFields build() {
            return new FilterableFields(fields);
        }

        private static List<String> splitPath(String path) {
            return List.of(path.split("\\."));
        }
    }
}
