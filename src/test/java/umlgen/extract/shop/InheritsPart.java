package umlgen.extract.shop;

/** The compiler adds a copy of the method it inherits, since the class around that is hidden. */
public class InheritsPart extends HiddenBase {}

class HiddenBase {
    public void take(Part part) {}
}
