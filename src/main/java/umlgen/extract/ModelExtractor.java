package umlgen.extract;

import java.lang.reflect.*;
import java.util.*;
import java.util.stream.*;

import lombok.experimental.*;

import umlgen.model.*;
import umlgen.model.ClassModel.Member;

/** Turns reflected classes into {@link ClassModel}s. */
@UtilityClass
public class ModelExtractor {
    private static final Set<String> RECORD_METHODS = Set.of("equals", "hashCode", "toString");

    /** Relations are only reported between classes in the given list. */
    public static ClassDiagram extract(List<Class<?>> classes) {
        Set<Class<?>> known = Set.copyOf(classes);
        KeptObjects kept = new KeptObjects(known);
        Map<ClassId, ClassModel> models = new LinkedHashMap<>();
        List<Relation> relations = new ArrayList<>();

        for (Class<?> source : classes) {
            if (models.containsKey(ClassId.of(source)))
                continue;

            try {
                ClassModel model = model(source);
                relations.addAll(RelationFinder.find(source, known, kept));
                models.put(model.id(), model);
            } catch (LinkageError | TypeNotPresentException e) {
                System.err.println("warning: skipped " + source.getName()
                        + ", a class it uses is missing: " + e);
            }
        }
        // A class may have been skipped after others were found to use it.
        relations.removeIf(relation -> !models.containsKey(relation.to()));
        return new ClassDiagram(List.copyOf(models.values()), relations);
    }

    public static ClassModel model(Class<?> source) {
        List<Member> fields = Arrays.stream(source.getDeclaredFields())
                .filter(field -> !field.isSynthetic())
                .map(ModelExtractor::field)
                .toList();
        List<Member> operations = Stream.concat(constructors(source), methods(source)).toList();
        boolean isAbstract = !source.isInterface() && !source.isEnum()
                && Modifier.isAbstract(source.getModifiers());
        return new ClassModel(ClassId.of(source), displayName(source), stereotype(source),
                isAbstract, fields, operations);
    }

    private static Stream<Member> constructors(Class<?> source) {
        if (source.isInterface() || source.isEnum())
            return Stream.empty();

        return Arrays.stream(source.getDeclaredConstructors())
                .filter(constructor -> !constructor.isSynthetic())
                .map(constructor -> operation(constructor,
                        source.getSimpleName() + parameters(constructor)));
    }

    private static Stream<Member> methods(Class<?> source) {
        // Reflection returns methods in no particular order, so take it from the class file.
        List<String> order = BytecodeReferences.of(source).methods();
        return Arrays.stream(source.getDeclaredMethods())
                .filter(method -> !method.isSynthetic() && !isGenerated(method))
                .sorted(Comparator
                        .comparingInt((Method method) -> order.indexOf(nameInFile(method)))
                        .thenComparing(Method::toString))
                .map(method -> operation(method, method.getName()
                        + TypeNames.declaredParameters(method) + parameters(method)
                        + ": " + TypeNames.of(method.getGenericReturnType())));
    }

    private static String nameInFile(Method method) {
        return method.getName() + org.objectweb.asm.Type.getMethodDescriptor(method);
    }

    private static String displayName(Class<?> source) {
        String outer = "";
        Class<?> declaring = source.getDeclaringClass();
        while (declaring != null) {
            outer = declaring.getSimpleName() + "." + outer;
            declaring = declaring.getDeclaringClass();
        }

        return outer + source.getSimpleName() + TypeNames.declaredParameters(source);
    }

    private static Stereotype stereotype(Class<?> source) {
        if (source.isAnnotation())
            return Stereotype.ANNOTATION;
        if (source.isInterface())
            return Stereotype.INTERFACE;
        if (source.isEnum())
            return Stereotype.ENUM;
        if (source.isRecord())
            return Stereotype.RECORD;

        return null;
    }

    private static Member field(Field field) {
        int modifiers = field.getModifiers();
        Visibility visibility = Visibility.of(modifiers);
        if (field.isEnumConstant())
            return new Member(visibility, false, false, false, field.getName());

        String text = field.getName() + ": " + TypeNames.of(field.getGenericType());
        return new Member(visibility, Modifier.isStatic(modifiers), false,
                Modifier.isFinal(modifiers), text);
    }

    private static Member operation(Executable operation, String text) {
        int modifiers = operation.getModifiers();
        return new Member(Visibility.of(modifiers), Modifier.isStatic(modifiers),
                Modifier.isAbstract(modifiers), false, text);
    }

    private static String parameters(Executable operation) {
        // Hides the outer instance passed to inner classes. A record's compact constructor also has
        // implicit parameters, but those are real ones.
        boolean isRecord = operation.getDeclaringClass().isRecord();
        return Arrays.stream(operation.getParameters())
                .filter(parameter -> !parameter.isSynthetic())
                .filter(parameter -> isRecord || !parameter.isImplicit())
                .map(ModelExtractor::parameter)
                .collect(Collectors.joining(", ", "(", ")"));
    }

    private static String parameter(Parameter parameter) {
        String type = TypeNames.of(parameter.getParameterizedType());
        // Names only exist in classes compiled with -parameters.
        return parameter.isNamePresent() ? parameter.getName() + ": " + type : type;
    }

    /** Methods the compiler adds to every enum and record, which say nothing about the design. */
    private static boolean isGenerated(Method method) {
        Class<?> owner = method.getDeclaringClass();
        if (owner.isEnum())
            return isGeneratedForEnum(method);
        if (!owner.isRecord())
            return false;

        return RECORD_METHODS.contains(method.getName())
                || Arrays.stream(owner.getRecordComponents())
                        .map(RecordComponent::getAccessor)
                        .anyMatch(method::equals);
    }

    private static boolean isGeneratedForEnum(Method method) {
        List<Class<?>> parameters = List.of(method.getParameterTypes());
        return switch (method.getName()) {
            case "values" -> parameters.isEmpty();
            case "valueOf" -> parameters.equals(List.of(String.class));
            default -> false;
        };
    }
}
