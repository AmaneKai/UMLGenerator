package umlgen.extract;

import java.util.*;
import java.util.function.*;
import java.util.stream.*;

import org.objectweb.asm.tree.*;

/** The code of all classes in the project, and which method or field a name in it leads to. */
class ProjectCode {
    /** Libraries with methods that are known to do what their names say. */
    private static final List<String> LIBRARIES = List.of("java/", "javafx/collections/");

    private final Map<String, ClassNode> classes = new LinkedHashMap<>();
    private final Map<Class<?>, List<ClassNode>> byClass = new HashMap<>();
    private final Map<String, Set<String>> children = new HashMap<>();

    ProjectCode(Collection<Class<?>> known) {
        for (Class<?> source : known) {
            List<ClassNode> code = ClassFile.readWithLocal(source);
            byClass.put(source, code);
            code.forEach(found -> classes.put(found.name, found));
        }

        for (ClassNode found : classes.values()) {
            parents(found).forEach(parent -> children
                    .computeIfAbsent(parent, unused -> new LinkedHashSet<>()).add(found.name));
        }
    }

    List<ClassNode> codeOf(Class<?> source) {
        return byClass.getOrDefault(source, List.of());
    }

    static boolean isLibrary(String owner) {
        return LIBRARIES.stream().anyMatch(owner::startsWith);
    }

    Collection<ClassNode> classes() {
        return classes.values();
    }

    /** The class and everything that extends or implements it. */
    Set<String> withSubclasses(String name) {
        return reachable(name, current -> children.getOrDefault(current, Set.of()));
    }

    /**
     * The classes with the code that a call may run.
     *
     * @param isExact whether the call cannot end up in a subclass
     */
    Set<String> implementations(String owner, String method, boolean isExact) {
        Set<String> found = new LinkedHashSet<>();
        ancestors(owner).filter(name -> hasMethod(name, method)).findFirst().ifPresent(found::add);
        if (!isExact && classes.containsKey(owner)) {
            withSubclasses(owner).stream()
                    .filter(name -> hasMethod(name, method)).forEach(found::add);
        }

        return found;
    }

    /** The class that declares a field, or empty if it is not in the project. */
    Optional<String> fieldOwner(String owner, String field) {
        return ancestors(owner)
                .filter(name -> classes.get(name).fields.stream()
                        .anyMatch(declared -> declared.name.equals(field)))
                .findFirst();
    }

    private boolean hasMethod(String owner, String method) {
        return classes.get(owner).methods.stream()
                .anyMatch(declared -> (declared.name + declared.desc).equals(method));
    }

    /** The class itself, its superclass chain, then interfaces above it that are in the project. */
    private Stream<String> ancestors(String name) {
        if (!classes.containsKey(name))
            return Stream.empty();

        Set<String> ordered = new LinkedHashSet<>();
        for (String current = name; current != null && classes.containsKey(current)
                && ordered.add(current); ) {
            current = classes.get(current).superName;
        }
        Deque<String> open = new ArrayDeque<>(ordered);
        while (!open.isEmpty()) {
            ClassNode current = classes.get(open.poll());
            for (String parent : current.interfaces) {
                if (classes.containsKey(parent) && ordered.add(parent))
                    open.add(parent);
            }
        }
        return ordered.stream();
    }

    private static Stream<String> parents(ClassNode child) {
        return Stream.concat(Stream.ofNullable(child.superName), child.interfaces.stream());
    }

    private static Set<String> reachable(
            String start, Function<String, Collection<String>> next) {
        Set<String> seen = new LinkedHashSet<>(Set.of(start));
        Deque<String> open = new ArrayDeque<>(seen);
        while (!open.isEmpty()) {
            for (String name : next.apply(open.poll())) {
                if (seen.add(name))
                    open.add(name);
            }
        }

        return seen;
    }
}
