package umlgen.extract;

import java.util.*;
import java.util.stream.*;

import org.objectweb.asm.tree.*;
import org.objectweb.asm.tree.analysis.*;

import umlgen.extract.Place.*;

/**
 * Finds which objects a class makes, or has made for it, and then keeps in its fields. Only what
 * is seen to happen counts. Copies of database rows do not, since the original stays.
 */
class KeptObjects {
    private final ObjectFlow flow = new ObjectFlow();
    private final DatabaseRows rows = new DatabaseRows();
    private final ProjectCode project;
    /** By their names in class files. */
    private final Map<String, Class<?>> known;

    KeptObjects(Set<Class<?>> known) {
        this.known = known.stream().collect(Collectors.toMap(
                KeptObjects::fileName, found -> found, (first, second) -> first));
        this.project = new ProjectCode(known);
        this.project.classes().forEach(this::follow);
    }

    List<ClassNode> codeOf(Class<?> source) {
        return project.codeOf(source);
    }

    /** Whether new objects of the target class, or a subclass, end up in the field. */
    boolean areMadeFor(Class<?> owner, String field, Class<?> target) {
        // The constants of an enum are only made once, for everyone.
        if (target.isEnum())
            return false;

        ClassFamily family = new ClassFamily(project.withSubclasses(fileName(owner)));
        return flow.createdIn(new InField(fileName(owner), field), family).stream()
                .filter(made -> !rows.found().contains(made))
                .map(known::get)
                .anyMatch(made -> made != null && !made.isEnum() && target.isAssignableFrom(made));
    }

    private void follow(ClassNode source) {
        for (MethodNode method : source.methods) {
            try {
                new Analyzer<>(new FlowInterpreter(project, source.name, method, flow))
                        .analyze(source.name, method);
                rows.search(source, method);
            } catch (AnalyzerException | IndexOutOfBoundsException | IllegalArgumentException e) {
                System.err.println("warning: could not follow " + source.name + "."
                        + method.name + " (" + e.getMessage() + ")");
            }
        }
    }

    private static String fileName(Class<?> source) {
        return source.getName().replace('.', '/');
    }
}
