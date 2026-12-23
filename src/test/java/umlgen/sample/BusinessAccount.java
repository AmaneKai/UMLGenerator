package umlgen.sample;

public class BusinessAccount extends Account<String> {
    private Customer accountant;

    public BusinessAccount(String id, Customer owner) {
        super(id, owner);
    }

    @Override
    public Money fee() {
        return Money.euros(500);
    }
}
