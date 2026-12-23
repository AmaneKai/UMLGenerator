package umlgen.sample;

public record CustomerName(String value) {
    public CustomerName {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("a customer needs a name");
        }
    }
}
