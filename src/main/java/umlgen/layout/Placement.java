package umlgen.layout;

import java.util.*;

/** Where the boxes are on the page, on the grid. A lower score promises an easier diagram. */
record Placement(List<Rect> boxes, double score) {}
