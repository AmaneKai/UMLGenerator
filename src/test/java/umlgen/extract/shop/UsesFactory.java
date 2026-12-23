package umlgen.extract.shop;

import java.util.*;

public class UsesFactory {
    private final List<Part> parts = new ArrayList<>();

    void add(PartMaker maker) {
        parts.add(maker.make());
    }
}
