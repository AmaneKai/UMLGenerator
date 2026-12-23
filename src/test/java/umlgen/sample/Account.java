package umlgen.sample;

import java.util.*;

import lombok.*;

public abstract class Account<T extends Comparable<T>> implements Payable {
    static {
        // Scanning must never run this.
        System.setProperty("umlgen.sample.initialized", "true");
    }

    @Getter
    private static int count;
    protected final T id;
    private Customer owner;
    private final List<Transaction> transactions = new ArrayList<>();

    protected Account(T id, Customer owner) {
        this.id = id;
        this.owner = owner;
        count++;
    }

    public abstract Money fee();

    @Override
    public void pay(Money amount) {
        transactions.add(new Transaction(amount, TransactionType.WITHDRAWAL));
    }
}
