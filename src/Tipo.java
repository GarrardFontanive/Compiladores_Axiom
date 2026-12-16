package src;

import java.util.Locale;

public enum Tipo {
    INT,
    DOUBLE,
    STRING,
    BOOLEAN;

    public String nomeAxiom() {
        return this == STRING ? "String" : name().toLowerCase(Locale.ROOT);
    }

    public boolean ehNumerico() {
        return this == INT || this == DOUBLE;
    }

    public boolean ehLargo() {
        return this == DOUBLE || this == STRING;
    }

    public int tamanhoBytes() {
        return ehLargo() ? 8 : 4;
    }

    public static Tipo deLexema(String lexema) {
        return switch (lexema) {
            case "int" -> INT;
            case "double" -> DOUBLE;
            case "String" -> STRING;
            case "boolean" -> BOOLEAN;
            default -> null;
        };
    }
}
