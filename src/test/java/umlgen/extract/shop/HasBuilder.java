package umlgen.extract.shop;

import java.util.*;

public class HasBuilder {
    private final List<Part> parts;

    private HasBuilder(Builder builder) {
        parts = builder.parts;
    }

    public static class Builder {
        private final List<Part> parts = new ArrayList<>();

        public Builder part() {
            parts.add(new Part());
            return this;
        }

        public HasBuilder build() {
            return new HasBuilder(this);
        }
    }
}
