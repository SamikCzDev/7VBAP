package cz.sportres.filter;

import java.util.List;

/** Abstract syntax tree of a filter. */
public sealed interface FilterNode {

    /** A comparison {@code field operator value}; the {@code in} operator carries several values. */
    record Comparison(String field, FilterOperator operator, List<String> values) implements FilterNode {

        public Comparison {
            values = List.copyOf(values);
        }
    }

    record And(FilterNode left, FilterNode right) implements FilterNode {
    }

    record Or(FilterNode left, FilterNode right) implements FilterNode {
    }
}
