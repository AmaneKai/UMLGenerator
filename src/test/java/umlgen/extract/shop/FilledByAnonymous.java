package umlgen.extract.shop;

import java.util.*;

public class FilledByAnonymous {
    private final List<Part> parts = new ArrayList<>();

    Runnable filler() {
        return new Runnable() {
            @Override
            public void run() {
                parts.add(new Part());
            }
        };
    }
}
