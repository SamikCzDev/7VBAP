package cz.sportres.filter;

import java.util.ArrayList;
import java.util.List;

/** Splits the filter text into tokens. */
final class FilterLexer {

    private static final char QUOTE = '\'';

    private final String input;
    private int position;

    FilterLexer(String input) {
        this.input = input;
    }

    List<Token> tokenize() {
        List<Token> tokens = new ArrayList<>();
        while (position < input.length()) {
            char current = input.charAt(position);
            if (Character.isWhitespace(current)) {
                position++;
            } else if (current == '(') {
                tokens.add(new Token(Token.Type.LEFT_PAREN, "(", position++));
            } else if (current == ')') {
                tokens.add(new Token(Token.Type.RIGHT_PAREN, ")", position++));
            } else if (current == ',') {
                tokens.add(new Token(Token.Type.COMMA, ",", position++));
            } else if (current == QUOTE) {
                tokens.add(readString());
            } else {
                tokens.add(readWord());
            }
        }
        tokens.add(new Token(Token.Type.END, "", position));
        return tokens;
    }

    /** A single-quoted string; a quote inside is written doubled ({@code 'O''Neil'}). */
    private Token readString() {
        int start = position++;
        StringBuilder text = new StringBuilder();
        while (position < input.length()) {
            char current = input.charAt(position++);
            if (current != QUOTE) {
                text.append(current);
            } else if (position < input.length() && input.charAt(position) == QUOTE) {
                text.append(QUOTE);
                position++;
            } else {
                return new Token(Token.Type.STRING, text.toString(), start);
            }
        }
        throw new InvalidFilterException("Unterminated string starting at position " + start);
    }

    private Token readWord() {
        int start = position;
        while (position < input.length() && isWordCharacter(input.charAt(position))) {
            position++;
        }
        return new Token(Token.Type.WORD, input.substring(start, position), start);
    }

    private static boolean isWordCharacter(char character) {
        return !Character.isWhitespace(character)
                && character != '(' && character != ')' && character != ',' && character != QUOTE;
    }
}
