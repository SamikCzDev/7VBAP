package cz.sportres.filter;

record Token(Type type, String text, int position) {

    enum Type {
        LEFT_PAREN,
        RIGHT_PAREN,
        COMMA,
        /** Řetězec v apostrofech. */
        STRING,
        /** Název pole, operátor, klíčové slovo nebo hodnota bez apostrofů. */
        WORD,
        END
    }

    boolean isWord(String keyword) {
        return type == Type.WORD && text.equalsIgnoreCase(keyword);
    }
}
