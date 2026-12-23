package umlgen.sample;

import java.util.*;

public record Money(long cents, Currency currency) {
    public Money {
        Objects.requireNonNull(currency);
    }

    public static Money euros(long cents) {
        return new Money(cents, Currency.getInstance("EUR"));
    }

    public Money plus(Money other) {
        if (!currency.equals(other.currency)) {
            throw new IllegalArgumentException("cannot add different currencies");
        }
        return new Money(cents + other.cents, currency);
    }
}
