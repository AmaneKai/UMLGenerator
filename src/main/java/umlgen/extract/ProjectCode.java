package umlgen.extract;

import java.util.*;
import java.util.function.*;
import java.util.stream.*;

import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/** The code of all classes in the project, and which method or field a name in it leads to. */
class ProjectCode {
    private static final String LIBRARY = "java/";

    private final Map<String, ClassNode> classes = new LinkedHashMap<>();
    private final Map<String, Set<String>> children = new HashMap<>();

    ProjectCode(Collection<Class<?>> known) {
        for (Class<?> source : known) {
            read(source, source.getName().replace('.', '/'));
        }

        for (ClassNode found : classes.values()) {
            parents(found).forEach(parent -> children
                    .computeIfAbsent(parent, unused -> new LinkedHashSet<>()).add(found.name));
        }
    }

    static boolean isLibrary(String owner) {
        return owner.startsWith(LIBRARY);
    }

    /** Also reads anonymous and local classes, which are not in the diagram themselves. */
    private void read(Class<?> source, String name) {
        if (classes.containsKey(name))
            return;

        Optional<ClassReader> file = ClassFile.read(source, name);
        if (file.isEmpty())
            return;

        ClassNode found = new ClassNode();
        file.get().accept(found, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        classes.put(name, found);
        for (InnerClassNode inner : found.innerClasses) {
            boolean isLocal = inner.outerName == null;
            if (isLocal && ClassFamily.areNested(inner.name, name))
                read(source, inner.name);
        }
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
        if (!isExact && !found.isEmpty()) {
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

    /** The class itself, then the classes and interfaces above it that are in the project. */
    private Stream<String> ancestors(String name) {
        if (!classes.containsKey(name))
            return Stream.empty();

        return reachable(name, current -> parents(classes.get(current))
                .filter(classes::containsKey).toList()).stream();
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
