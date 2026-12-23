package umlgen.sample;

public class SavingsAccount extends Account<Integer> {
    private double rate;

    public SavingsAccount(Integer id, Customer owner) {
        super(id, owner);
    }

    @Override
    public Money fee() {
        return Money.euros(0);
    }
}
