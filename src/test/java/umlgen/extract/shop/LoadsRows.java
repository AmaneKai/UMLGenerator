package umlgen.extract.shop;

import java.sql.*;
import java.util.*;

public class LoadsRows {
    private final List<Row> rows = new ArrayList<>();

    void load(ResultSet results) throws SQLException {
        while (results.next()) {
            Row row = new Row();
            row.setNumber(results.getInt(1));
            rows.add(row);
        }
    }
}
