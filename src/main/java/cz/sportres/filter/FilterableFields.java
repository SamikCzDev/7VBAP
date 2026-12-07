package cz.sportres.filter;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Seznam polí, která API u dané entity dovoluje filtrovat. Cokoli mimo něj je odmítnuto. */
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
            throw new InvalidFilterException("Neznámé pole '" + name + "'. Povolená pole: "
                    + String.join(", ", fields.keySet().stream().sorted().toList()));
        }
        return field;
    }

    public static final class Builder {

        private final Map<String, FilterField> fields = new LinkedHashMap<>();

        private Builder() {
        }

        /** Atribut entity se stejným názvem, jaký se používá ve filtru. */
        public Builder field(String name, Class<?> type) {
            return field(name, name, type);
        }

        /** Atribut dostupný přes tečkovou cestu, např. {@code venue.name}. */
        public Builder field(String name, String path, Class<?> type) {
            fields.put(name, new FilterField(name, splitPath(path), type, false));
            return this;
        }

        /** Atribut prvků kolekce, např. {@code sports.name}; filtruje se operátorem cv. */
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
