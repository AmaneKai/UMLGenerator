package umlgen.extract;

import java.util.*;

import umlgen.extract.Place.*;

/**
 * Between which places objects move. The order in which that happens is not known.
 *
 * <p>Reading from a collection and adding to it are kept apart: what {@code map.get(key)} returns
 * comes from the map, but only what is added to it also ends up in the map.
 */
class ObjectFlow {
    /** For each place, those its objects come from. */
    private final Map<Place, Set<Step>> sources = new HashMap<>();
    /** For each place, those whose objects were added to the collection or array there. */
    private final Map<Place, Set<Step>> added = new HashMap<>();
    /** For each place, those that give access to the same objects. */
    private final Map<Place, Set<Step>> views = new HashMap<>();

    /** @param author the class with the code that does this */
    private record Step(Place place, String author) {}

    /** The part of the flow that one class writes down. */
    record Writer(ObjectFlow flow, String author) {
        void move(Set<Place> from, Set<Place> to) {
            link(flow.sources, from, to);
        }

        void add(Set<Place> objects, Set<Place> collection) {
            link(flow.added, objects, collection);
        }

        /** Like a move, but whatever is added to the new place is also in the old one. */
        void show(Set<Place> original, Set<Place> view) {
            link(flow.sources, original, view);
            link(flow.views, view, original);
        }

        private void link(Map<Place, Set<Step>> steps, Set<Place> values, Set<Place> keys) {
            for (Place key : keys) {
                for (Place value : values) {
                    steps.computeIfAbsent(key, unused -> new HashSet<>())
                            .add(new Step(value, author));
                }
            }
        }
    }

    Writer writer(String author) {
        return new Writer(this, author);
    }

    /** @param caller the class that called the method the place is in, if it is in a method */
    private record Visit(Place place, String caller) {}

    /**
     * The classes whose new objects a family of classes puts in a field, directly or inside a
     * collection. Objects may be made by any class that returns them, but not those that it also
     * keeps, nor those that another class hands over on its own account.
     */
    Set<String> createdIn(InField field, ClassFamily family) {
        Set<String> created = new HashSet<>();
        Set<Visit> seen = new HashSet<>(Set.of(new Visit(field, field.owner())));
        Deque<Visit> open = new ArrayDeque<>(seen);
        while (!open.isEmpty()) {
            Visit visit = open.pop();
            Place place = visit.place();
            if (place instanceof InField && !family.includes(place.owner()))
                continue;

            if (place instanceof Created object) {
                created.add(object.type());
                // What an object of the project holds is its own business.
                if (!ProjectCode.isLibrary(object.type()))
                    continue;
            }

            for (Step step : stepsTo(visit, family)) {
                boolean isCall = step.place() instanceof Returned;
                Visit next = new Visit(step.place(), isCall ? step.author() : visit.caller());
                if (seen.add(next))
                    open.push(next);
            }
        }

        return created;
    }

    private Set<Step> stepsTo(Visit visit, ClassFamily family) {
        Place place = visit.place();
        // Others may call the same method with objects of their own.
        String author = place instanceof Parameter ? visit.caller() : place.owner();
        Set<Step> found = new HashSet<>(steps(sources, place, author, family));
        Set<Place> same = new HashSet<>(Set.of(place));
        Deque<Place> open = new ArrayDeque<>(same);
        while (!open.isEmpty()) {
            Place current = open.pop();
            found.addAll(steps(added, current, current.owner(), family));
            for (Step view : steps(views, current, current.owner(), family)) {
                if (same.add(view.place()))
                    open.push(view.place());
            }
        }

        return found;
    }

    /** Only what the family does itself, or what is done by the given other class. */
    private static List<Step> steps(Map<Place, Set<Step>> steps, Place to, String author,
                                    ClassFamily family) {
        return steps.getOrDefault(to, Set.of()).stream()
                .filter(step -> family.includes(step.author())
                        || ClassFamily.areNested(step.author(), author))
                .toList();
    }
}
