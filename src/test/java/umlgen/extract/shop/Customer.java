package umlgen.extract.shop;

/** Makes parts of its own and hands them to others. */
public class Customer {
    void visit(GetsMany many) {
        many.add(new Part());
        many.getParts().add(new Part());
        new GetsOne(new Part());
    }
}
