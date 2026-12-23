package umlgen.extract.shop;

import java.util.*;

/** Lists its objects, but is not a collection. */
public class Rack<T> {
    private T newest;

    public List<T> getItems() {
        return List.of(newest);
    }
}
