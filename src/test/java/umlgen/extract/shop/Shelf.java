package umlgen.extract.shop;

import java.util.*;

/** Makes parts and keeps them, but also shows them to others. */
public class Shelf {
    private final List<Part> parts = new ArrayList<>();

    public void fill() {
        parts.add(new Part());
    }

    public List<Part> getParts() {
        return parts;
    }

    public Part first() {
        return parts.get(0);
    }
}
