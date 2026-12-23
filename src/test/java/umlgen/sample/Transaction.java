package umlgen.sample;

import java.util.*;

public class Transaction {
    private Money amount;
    private TransactionType type;
    private Optional<Transaction> reverses = Optional.empty();

    public Transaction(Money amount, TransactionType type) {
        this.amount = amount;
        this.type = type;
    }
}
