package cz.sportres.filter;

import java.util.Arrays;
import java.util.Optional;

public enum FilterOperator {
    EQ("eq"),
    NE("ne"),
    GT("gt"),
    GE("ge"),
    LT("lt"),
    LE("le"),
    IN("in"),
    CT("ct"),
    SW("sw"),
    CV("cv");

    private final String symbol;

    FilterOperator(String symbol) {
        this.symbol = symbol;
    }

    public String symbol() {
        return symbol;
    }

    public boolean isOrdering() {
        return this == GT || this == GE || this == LT || this == LE;
    }

    public boolean isTextSearch() {
        return this == CT || this == SW;
    }

    public static Optional<FilterOperator> fromSymbol(String symbol) {
        return Arrays.stream(values())
                .filter(operator -> operator.symbol.equalsIgnoreCase(symbol))
                .findFirst();
    }
}
