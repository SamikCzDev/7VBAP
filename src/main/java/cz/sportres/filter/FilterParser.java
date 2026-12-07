package cz.sportres.filter;

import java.util.ArrayList;
import java.util.List;

/**
 * Parser filtru metodou rekurzivního sestupu. AND má vyšší prioritu než OR,
 * závorky prioritu mění.
 *
 * <pre>
 * expression := term ( OR term )*
 * term       := factor ( AND factor )*
 * factor     := '(' expression ')' | comparison
 * comparison := field operator value | field in '(' value ( ',' value )* ')'
 * </pre>
 */
public final class FilterParser {

    private static final int MAX_LENGTH = 1000;

    private final List<Token> tokens;
    private int index;

    private FilterParser(List<Token> tokens) {
        this.tokens = tokens;
    }

    public static FilterNode parse(String input) {
        if (input.length() > MAX_LENGTH) {
            throw new InvalidFilterException("Filtr je příliš dlouhý (max. " + MAX_LENGTH + " znaků)");
        }
        FilterParser parser = new FilterParser(new FilterLexer(input).tokenize());
        FilterNode node = parser.parseExpression();
        parser.expect(Token.Type.END, "konec výrazu");
        return node;
    }

    private FilterNode parseExpression() {
        FilterNode node = parseTerm();
        while (current().isWord("OR")) {
            index++;
            node = new FilterNode.Or(node, parseTerm());
        }
        return node;
    }

    private FilterNode parseTerm() {
        FilterNode node = parseFactor();
        while (current().isWord("AND")) {
            index++;
            node = new FilterNode.And(node, parseFactor());
        }
        return node;
    }

    private FilterNode parseFactor() {
        if (current().type() == Token.Type.LEFT_PAREN) {
            index++;
            FilterNode node = parseExpression();
            expect(Token.Type.RIGHT_PAREN, "')'");
            return node;
        }
        return parseComparison();
    }

    private FilterNode parseComparison() {
        String field = expect(Token.Type.WORD, "název pole").text();
        Token operatorToken = expect(Token.Type.WORD, "operátor");
        FilterOperator operator = FilterOperator.fromSymbol(operatorToken.text())
                .orElseThrow(() -> error("Neznámý operátor '" + operatorToken.text() + "'", operatorToken));
        List<String> values = operator == FilterOperator.IN ? parseValueList() : List.of(parseValue());
        return new FilterNode.Comparison(field, operator, values);
    }

    private List<String> parseValueList() {
        expect(Token.Type.LEFT_PAREN, "'(' za operátorem in");
        List<String> values = new ArrayList<>();
        values.add(parseValue());
        while (current().type() == Token.Type.COMMA) {
            index++;
            values.add(parseValue());
        }
        expect(Token.Type.RIGHT_PAREN, "')'");
        return values;
    }

    private String parseValue() {
        Token token = current();
        if (token.type() != Token.Type.STRING && token.type() != Token.Type.WORD) {
            throw error("Očekávána hodnota", token);
        }
        index++;
        return token.text();
    }

    private Token current() {
        return tokens.get(index);
    }

    private Token expect(Token.Type type, String description) {
        Token token = current();
        if (token.type() != type) {
            throw error("Očekáváno: " + description, token);
        }
        index++;
        return token;
    }

    private static InvalidFilterException error(String message, Token token) {
        String found = token.type() == Token.Type.END ? "konec výrazu" : "'" + token.text() + "'";
        return new InvalidFilterException(
                message + " (pozice " + token.position() + ", nalezeno " + found + ")");
    }
}
