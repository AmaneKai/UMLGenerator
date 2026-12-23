package umlgen.layout;

/** The centers of all boxes, by number. Owned by whoever created it, and only changed by them. */
record Centers(double[] x, double[] y) {
    Centers copy() {
        return new Centers(x.clone(), y.clone());
    }
}
