package umlgen.layout;

public record Size(double width, double height) {
    public Size {
        if (!(Double.isFinite(width) && width >= 0 && Double.isFinite(height) && height >= 0))
            throw new IllegalArgumentException("not a size: " + width + " x " + height);
    }
}
