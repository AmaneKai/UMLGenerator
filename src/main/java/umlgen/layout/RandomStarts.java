package umlgen.layout;

import java.util.stream.*;

import lombok.*;

/** Which random starts to try. The same seeds always lead to the same layouts. */
public record RandomStarts(int firstSeed, @With(AccessLevel.PACKAGE) int count) {
    public RandomStarts {
        if (firstSeed < 0 || count < 1) {
            throw new IllegalArgumentException("no starts: " + firstSeed + ", " + count);
        }
    }

    IntStream seeds() {
        return IntStream.range(firstSeed, Math.addExact(firstSeed, count));
    }
}
