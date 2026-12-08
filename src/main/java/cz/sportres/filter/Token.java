package cz.sportres.filter;

record Token(Type type, String text, int position) {

    enum Type {
        LEFT_PAREN,
        RIGHT_PAREN,
        COMMA,
        /** A single-quoted string. */
        STRING,
        /** A field name, operator, keyword or unquoted value. */
        WORD,
        END
    }

    boolean isWord(String keyword) {
        return type == Type.WORD && text.equalsIgnoreCase(keyword);
    }
}
