package cz.sportres.filter;

import java.util.List;

/** Abstraktní syntaktický strom filtru. */
public sealed interface FilterNode {

    /** Porovnání {@code pole operátor hodnota}; operátor {@code in} nese více hodnot. */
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
