package umlgen.layout;

public record Size(double width, double height) {
    public Size {
        if (!(width >= 0 && height >= 0))
            throw new IllegalArgumentException("not a size: " + width + " x " + height);
    }
}
