package umlgen.extract.shop;

public class PartFactory implements PartMaker {
    @Override
    public Part make() {
        return checked(new Part());
    }

    static Part checked(Part part) {
        return part;
    }
}
