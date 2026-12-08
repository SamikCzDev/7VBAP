package cz.sportres.filter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cz.sportres.filter.FilterNode.And;
import cz.sportres.filter.FilterNode.Comparison;
import cz.sportres.filter.FilterNode.Or;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class FilterParserTest {

    @Test
    void parsesSimpleComparisonWithQuotedValue() {
        FilterNode node = FilterParser.parse("firstName eq 'John'");

        assertThat(node).isEqualTo(new Comparison("firstName", FilterOperator.EQ, List.of("John")));
    }

    @Test
    void parsesUnquotedNumberAndWordValues() {
        assertThat(FilterParser.parse("hourlyWage gt 25"))
                .isEqualTo(new Comparison("hourlyWage", FilterOperator.GT, List.of("25")));
        assertThat(FilterParser.parse("status eq Active"))
                .isEqualTo(new Comparison("status", FilterOperator.EQ, List.of("Active")));
    }

    @Test
    void parsesInOperatorWithValueList() {
        FilterNode node = FilterParser.parse("firstName in ('John', 'Jack')");

        assertThat(node).isEqualTo(new Comparison("firstName", FilterOperator.IN, List.of("John", "Jack")));
    }

    @Test
    void andBindsTighterThanOr() {
        FilterNode node = FilterParser.parse("a eq 1 OR b eq 2 AND c eq 3");

        assertThat(node).isEqualTo(new Or(
                comparison("a", "1"),
                new And(comparison("b", "2"), comparison("c", "3"))));
    }

    @Test
    void parenthesesOverridePrecedence() {
        FilterNode node = FilterParser.parse("(age gt 60 OR age lt 10) AND status eq Active");

        assertThat(node).isEqualTo(new And(
                new Or(new Comparison("age", FilterOperator.GT, List.of("60")),
                        new Comparison("age", FilterOperator.LT, List.of("10"))),
                comparison("status", "Active")));
    }

    @Test
    void keywordsAndOperatorsAreCaseInsensitive() {
        FilterNode node = FilterParser.parse("a EQ 1 and b eq 2");

        assertThat(node).isEqualTo(new And(comparison("a", "1"), comparison("b", "2")));
    }

    @Test
    void doubledApostropheIsEscapedQuote() {
        FilterNode node = FilterParser.parse("name eq 'O''Neil'");

        assertThat(node).isEqualTo(comparison("name", "O'Neil"));
    }

    @Test
    void quotedValueMayContainKeywordsAndParentheses() {
        FilterNode node = FilterParser.parse("name ct 'rock AND (roll)'");

        assertThat(node).isEqualTo(new Comparison("name", FilterOperator.CT, List.of("rock AND (roll)")));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "name",
            "name eq",
            "name like 'x'",
            "name eq 'unterminated",
            "(name eq 'x'",
            "name eq 'x')",
            "name eq 'x' AND",
            "name eq 'x' city eq 'y'",
            "name in 'x'",
            "name in ('x',)",
            "name in ()"
    })
    void rejectsMalformedFilter(String filter) {
        assertThatThrownBy(() -> FilterParser.parse(filter)).isInstanceOf(InvalidFilterException.class);
    }

    @Test
    void errorMessageContainsPosition() {
        assertThatThrownBy(() -> FilterParser.parse("name xx 'a'"))
                .isInstanceOf(InvalidFilterException.class)
                .hasMessageContaining("Unknown operator 'xx'")
                .hasMessageContaining("position 5");
    }

    private static Comparison comparison(String field, String value) {
        return new Comparison(field, FilterOperator.EQ, List.of(value));
    }
}
