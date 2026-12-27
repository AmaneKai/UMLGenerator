package umlgen.typst;

import java.util.*;
import java.util.stream.*;

import lombok.*;

import umlgen.layout.*;
import umlgen.model.*;
import umlgen.model.ClassModel.Member;

/**
 * The box of one class. Its size has to be known before Typst sees the text, so measuring and
 * writing are kept together here.
 */
@RequiredArgsConstructor
class ClassBlock {
    // These have to match TypstTemplate.
    private static final double FONT_SIZE = 9;
    private static final double TITLE_SIZE = 10;
    private static final double STEREOTYPE_SIZE = 7.5;
    private static final double ROW_HEIGHT = 14;
    private static final double STEREOTYPE_HEIGHT = 12;
    private static final double PADDING_X = 10;
    private static final double PADDING_Y = 6;
    private static final double EMPTY_SECTION_HEIGHT = 4;
    private static final double INDENT = 10;

    /** Longer members wrap onto another line. */
    private static final double LONGEST_TEXT = 270;
    /** Makes up for the thickness of the border. */
    private static final double BORDER = 1;

    private final ClassModel model;

    /** One line of text in a box. */
    private record Row(Member member, String text, boolean isContinued) {
        double width() {
            return font(member).width(text, FONT_SIZE) + (isContinued ? INDENT : 0);
        }

        /** UML shows static members underlined and abstract ones in italics. */
        String typst() {
            String body = TypstCode.string(text);
            if (member.isAbstract()) body = "text(style: \"italic\", " + body + ")";
            if (member.isStatic()) body = "underline(" + body + ")";
            return "row(" + (isContinued ? "h(" + TypstCode.length(INDENT) + ") + " : "")
                    + body + ")";
        }
    }

    Box box() {
        List<Row> fields = rows(model.fields());
        List<Row> operations = rows(model.operations());
        double height = headerHeight() + sectionHeight(fields.size())
                + sectionHeight(operations.size());

        double rowWidth = Stream.of(fields, operations).flatMap(List::stream)
                .mapToDouble(Row::width).max().orElse(0);
        double textWidth = Math.max(headerWidth(), rowWidth);
        double width = Math.ceil(textWidth + 2 * PADDING_X) + BORDER;
        return new Box(model.id().value(), new Size(width, height));
    }

    private double headerHeight() {
        double stereotypeHeight = model.stereotype() == null ? 0 : STEREOTYPE_HEIGHT;
        return 2 * PADDING_Y + ROW_HEIGHT + stereotypeHeight;
    }

    private static double sectionHeight(int rows) {
        return 2 * PADDING_Y + (rows == 0 ? EMPTY_SECTION_HEIGHT : rows * ROW_HEIGHT);
    }

    private double headerWidth() {
        DiagramFont titleFont = model.isAbstract() ? DiagramFont.BOLD_ITALIC : DiagramFont.BOLD;
        double titleWidth = titleFont.width(model.name(), TITLE_SIZE);
        if (model.stereotype() == null) return titleWidth;
        return Math.max(titleWidth, DiagramFont.REGULAR.width(stereotype(), STEREOTYPE_SIZE));
    }

    /** Enough for the name alone. */
    Size headerSize() {
        return new Size(Math.ceil(headerWidth() + 2 * PADDING_X) + BORDER, headerHeight());
    }

    String header() {
        List<String> rows = new ArrayList<>();
        if (model.stereotype() != null) {
            rows.add("stereotype(" + TypstCode.string(stereotype()) + ")");
        }
        String style = model.isAbstract() ? ", style: \"italic\"" : "";
        rows.add("title(" + TypstCode.string(model.name()) + style + ")");
        return TypstCode.array(rows);
    }

    String typst(Rect place) {
        String position = Stream.of(place.x(), place.y(), place.width(), place.height())
                .map(TypstCode::length).collect(Collectors.joining(", "));
        return "\n#class(" + position + ",\n  " + String.join(",\n  ", header(),
                section(model.fields()), section(model.operations())) + ",\n)\n";
    }

    private static String section(List<Member> members) {
        return TypstCode.array(rows(members).stream().map(Row::typst).toList());
    }

    private String stereotype() {
        return "«" + model.stereotype() + "»";
    }

    private static List<Row> rows(List<Member> members) {
        return members.stream().flatMap(member -> wrap(member).stream()).toList();
    }

    /**
     * Splits a long member at its spaces. A single word is never split, so the box may still grow
     * past the limit.
     */
    private static List<Row> wrap(Member member) {
        List<Row> rows = new ArrayList<>();
        String current = "";
        for (String word : (member.visibility() + " " + member.text().strip()).split("\\s+")) {
            String longer = current.isEmpty() ? word : current + " " + word;
            double limit = rows.isEmpty() ? LONGEST_TEXT : LONGEST_TEXT - INDENT;
            // The visibility symbol stays with the name on the first line.
            boolean isBreakable = rows.isEmpty() ? current.length() > 1 : !current.isEmpty();
            if (isBreakable && font(member).width(longer, FONT_SIZE) > limit) {
                rows.add(new Row(member, current, !rows.isEmpty()));
                current = word;
            } else {
                current = longer;
            }
        }
        rows.add(new Row(member, current, !rows.isEmpty()));
        return rows;
    }

    private static DiagramFont font(Member member) {
        return member.isAbstract() ? DiagramFont.ITALIC : DiagramFont.REGULAR;
    }
}
