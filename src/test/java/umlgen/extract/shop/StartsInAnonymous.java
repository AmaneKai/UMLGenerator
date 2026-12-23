package umlgen.extract.shop;

public class StartsInAnonymous {
    Runnable starter() {
        return new Runnable() {
            @Override
            public void run() {
                class Opener {
                    void open() {
                        new Shelf().fill();
                    }
                }
                new Opener().open();
            }
        };
    }
}
