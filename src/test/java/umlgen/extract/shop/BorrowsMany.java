package umlgen.extract.shop;

import java.util.*;

public class BorrowsMany {
    private final List<Part> parts;
    private final Shelf shelf;

    public BorrowsMany(Shelf shelf) {
        this.shelf = shelf;
        parts = new ArrayList<>(shelf.getParts());
        parts.add(shelf.first());
    }
}
