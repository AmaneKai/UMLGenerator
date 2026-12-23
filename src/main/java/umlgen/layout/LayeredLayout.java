package umlgen.layout;

import java.util.*;

import lombok.experimental.*;

import org.eclipse.elk.alg.layered.options.*;
import org.eclipse.elk.core.*;
import org.eclipse.elk.core.data.*;
import org.eclipse.elk.core.math.*;
import org.eclipse.elk.core.options.*;
import org.eclipse.elk.core.util.*;
import org.eclipse.elk.graph.*;
import org.eclipse.elk.graph.util.*;

/** Places boxes in rows or columns with the Eclipse Layout Kernel (ELK). */
@UtilityClass
class LayeredLayout {
    private static final double BOX_GAP = 24.0;
    private static final double MARGIN = 20.0;
    private static final double LINE_GAP = LayeredBoxSizes.LINE_GAP;
    private static final double LINE_TO_NEXT_LAYER = 20.0;
    private static final double LINE_GAP_BETWEEN_LAYERS = 9.0;
    private static final double LOOP_GAP = 24.0;
    private static final double LABEL_GAP = 7.0;
    private static final int THOROUGHNESS = 100;

    /** One way to arrange the same diagram. */
    private record Arrangement(Direction direction, CycleBreakingStrategy cycles,
                               NodePlacementStrategy placement) {
        boolean inColumns() {
            return direction == Direction.RIGHT;
        }
    }

    private static final List<Arrangement> ARRANGEMENTS = List.of(
            compact(Direction.DOWN, CycleBreakingStrategy.GREEDY),
            compact(Direction.DOWN, CycleBreakingStrategy.DEPTH_FIRST),
            compact(Direction.RIGHT, CycleBreakingStrategy.GREEDY),
            compact(Direction.RIGHT, CycleBreakingStrategy.DEPTH_FIRST),
            // Wastes space, but very rarely the compact placement runs a line through a box and
            // this one does not.
            new Arrangement(Direction.DOWN, CycleBreakingStrategy.GREEDY,
                    NodePlacementStrategy.BRANDES_KOEPF));

    record Arranged(Layout layout, boolean inColumns) {}

    private static Arrangement compact(Direction direction, CycleBreakingStrategy cycles) {
        return new Arrangement(direction, cycles, NodePlacementStrategy.NETWORK_SIMPLEX);
    }

    static List<Arranged> layouts(LayoutInput input) {
        LayoutMetaDataService.getInstance()
                .registerLayoutMetaDataProviders(new LayeredMetaDataProvider());
        return ARRANGEMENTS.stream()
                .map(way -> new Arranged(arrange(input, way), way.inColumns()))
                .toList();
    }

    private static Layout arrange(LayoutInput input, Arrangement arrangement) {
        ElkNode root = createRoot(arrangement);
        LayeredBoxSizes sizes = new LayeredBoxSizes(input.lines(), arrangement.inColumns());
        Map<String, ElkNode> nodes = new LinkedHashMap<>();
        for (Box box : input.boxes()) {
            ElkNode node = ElkGraphUtil.createNode(root);
            Size size = sizes.sizeOf(box);
            node.setDimensions(size.width(), size.height());
            nodes.put(box.id(), node);
        }
        List<ElkEdge> edges = input.lines().stream().map(line -> addEdge(line, nodes)).toList();

        new RecursiveGraphLayoutEngine().layout(root, new BasicProgressMonitor());

        return new Layout(root.getWidth(), root.getHeight(),
                nodes.values().stream().map(LayeredLayout::rect).toList(),
                edges.stream().map(LayeredLayout::route).toList());
    }

    private static ElkNode createRoot(Arrangement arrangement) {
        ElkNode root = ElkGraphUtil.createGraph();
        root.setProperty(CoreOptions.ALGORITHM, LayeredOptions.ALGORITHM_ID);
        root.setProperty(LayeredOptions.DIRECTION, arrangement.direction());
        root.setProperty(LayeredOptions.CYCLE_BREAKING_STRATEGY, arrangement.cycles());
        root.setProperty(LayeredOptions.NODE_PLACEMENT_STRATEGY, arrangement.placement());
        root.setProperty(LayeredOptions.THOROUGHNESS, THOROUGHNESS);
        root.setProperty(LayeredOptions.EDGE_ROUTING, EdgeRouting.ORTHOGONAL);
        root.setProperty(LayeredOptions.PADDING, new ElkPadding(MARGIN));
        root.setProperty(LayeredOptions.SPACING_NODE_NODE, BOX_GAP);
        root.setProperty(LayeredOptions.SPACING_NODE_NODE_BETWEEN_LAYERS, BOX_GAP);
        root.setProperty(LayeredOptions.SPACING_COMPONENT_COMPONENT, BOX_GAP);
        root.setProperty(LayeredOptions.SPACING_EDGE_NODE, LINE_GAP);
        root.setProperty(LayeredOptions.SPACING_EDGE_NODE_BETWEEN_LAYERS, LINE_TO_NEXT_LAYER);
        root.setProperty(LayeredOptions.SPACING_EDGE_EDGE, LINE_GAP);
        root.setProperty(LayeredOptions.SPACING_EDGE_EDGE_BETWEEN_LAYERS, LINE_GAP_BETWEEN_LAYERS);
        root.setProperty(LayeredOptions.SPACING_NODE_SELF_LOOP, LOOP_GAP);
        root.setProperty(LayeredOptions.SPACING_EDGE_LABEL, LABEL_GAP);
        return root;
    }

    private static ElkEdge addEdge(Line line, Map<String, ElkNode> nodes) {
        ElkEdge edge = ElkGraphUtil.createSimpleEdge(
                nodes.get(line.above()), nodes.get(line.below()));
        addLabel(edge, line.label(), EdgeLabelPlacement.CENTER);
        addLabel(edge, line.end(), EdgeLabelPlacement.HEAD);
        return edge;
    }

    private static void addLabel(ElkEdge edge, Size size, EdgeLabelPlacement placement) {
        if (size == null) return;
        // ELK does not place labels without text; the text itself is not used.
        ElkLabel label = ElkGraphUtil.createLabel("label", edge);
        label.setDimensions(size.width(), size.height());
        label.setProperty(LayeredOptions.EDGE_LABELS_PLACEMENT, placement);
        boolean isInline = placement == EdgeLabelPlacement.CENTER;
        label.setProperty(LayeredOptions.EDGE_LABELS_INLINE, isInline);
    }

    private static Route route(ElkEdge edge) {
        if (edge.getSections().isEmpty())
            throw new IllegalStateException("ELK did not draw a line");

        ElkEdgeSection section = edge.getSections().get(0);
        List<Point> points = new ArrayList<>();
        points.add(new Point(section.getStartX(), section.getStartY()));
        section.getBendPoints().forEach(bend -> points.add(new Point(bend.getX(), bend.getY())));
        points.add(new Point(section.getEndX(), section.getEndY()));
        return new Route(points, label(edge, EdgeLabelPlacement.CENTER),
                label(edge, EdgeLabelPlacement.HEAD));
    }

    private static Rect label(ElkEdge edge, EdgeLabelPlacement placement) {
        return edge.getLabels().stream()
                .filter(text -> text.getProperty(LayeredOptions.EDGE_LABELS_PLACEMENT) == placement)
                .map(LayeredLayout::rect)
                .findFirst().orElse(null);
    }

    private static Rect rect(ElkShape shape) {
        return new Rect(shape.getX(), shape.getY(), shape.getWidth(), shape.getHeight());
    }
}
