package umlgen.extract.shop;

import javafx.collections.*;

public class FillsObservable {
    private final ObservableList<Part> parts = FXCollections.observableArrayList();

    public void fill() {
        parts.add(new Part());
    }
}
