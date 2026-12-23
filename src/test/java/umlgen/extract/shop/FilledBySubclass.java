package umlgen.extract.shop;

import java.util.*;

public class FilledBySubclass {
    protected final List<Part> parts = new ArrayList<>();

    protected void add(Part part) {
        parts.add(part);
    }
}
