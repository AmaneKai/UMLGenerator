package umlgen.extract.shop;

import java.util.*;

public class GetsMany {
    private final List<Part> parts = new ArrayList<>();

    public void add(Part part) {
        parts.add(PartFactory.checked(part));
    }

    public List<Part> getParts() {
        return parts;
    }
}
