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
    /**
     * Relations are only reported between classes in the given list.
     *
     * @param skipped where to add the classes that cannot be read
     */
    public static ClassDiagram extract(List<Class<?>> classes, SkippedClasses skipped) {
        Set<Class<?>> known = Set.copyOf(classes);
        Set<ClassId> knownIds = known.stream().map(ClassId::of).collect(Collectors.toSet());
        KeptObjects kept = new KeptObjects(known);
        Map<ClassId, ClassModel> models = new LinkedHashMap<>();
        List<Relation> relations = new ArrayList<>();

        for (Class<?> source : classes) {
            if (models.containsKey(ClassId.of(source)))
                continue;

            try {
                BytecodeReferences.References references =
                        BytecodeReferences.of(source, kept.codeOf(source));
                ClassModel model = model(source, references.methods());
                relations.addAll(RelationFinder.find(source, known, knownIds, kept, references));
                models.put(model.id(), model);
            } catch (LinkageError | TypeNotPresentException
                    | MalformedParameterizedTypeException | MalformedParametersException
                    | InternalError e) {
                skipped.add(source.getName(), e);
            }
        }
        // A class may have been skipped after others were found to use it.
        relations.removeIf(relation -> !models.containsKey(relation.to()));
        return new ClassDiagram(List.copyOf(models.values()), relations);
    }

    public static ClassModel model(Class<?> source) {
        return model(source, BytecodeReferences.of(source).methods());
    }

    private static ClassModel model(Class<?> source, List<String> order) {
        List<Member> fields = Arrays.stream(source.getDeclaredFields())
                .filter(field -> !field.isSynthetic())
                .map(ModelExtractor::field)
                .toList();
        List<Member> operations = Stream.concat(constructors(source, order),
                methods(source, order)).toList();
        boolean isAbstract = !source.isInterface() && !source.isEnum()
                && Modifier.isAbstract(source.getModifiers());
        return new ClassModel(ClassId.of(source), displayName(source), stereotype(source),
                isAbstract, fields, operations);
    }

    private static Stream<Member> constructors(Class<?> source, List<String> order) {
        if (source.isInterface() || source.isEnum())
            return Stream.empty();

        return Arrays.stream(source.getDeclaredConstructors())
                .filter(constructor -> !constructor.isSynthetic())
                .sorted(Comparator
                        .comparingInt((Constructor<?> found) -> order.indexOf(nameInFile(found)))
                        .thenComparing(Constructor::toString))
                .map(constructor -> operation(constructor,
                        source.getSimpleName() + parameters(constructor)));
    }

    private static Stream<Member> methods(Class<?> source, List<String> order) {
        // Reflection returns methods in no particular order, so take it from the class file.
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

    private static String nameInFile(Constructor<?> constructor) {
        return "<init>" + org.objectweb.asm.Type.getConstructorDescriptor(constructor);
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
        List<Parameter> all = List.of(operation.getParameters());
        List<Parameter> visible = all.stream()
                .filter(parameter -> !parameter.isSynthetic())
                .filter(parameter -> isRecord || !parameter.isImplicit())
                .toList();
        if (visible.size() == all.size() && startsWithOuter(operation))
            visible = visible.subList(1, visible.size());

        // Only these are complete if the class file does not say which parameters are hidden.
        Type[] types = operation.getGenericParameterTypes();
        boolean isComplete = types.length == visible.size();
        StringJoiner text = new StringJoiner(", ", "(", ")");
        for (int i = 0; i < visible.size(); i++) {
            Parameter parameter = visible.get(i);
            text.add(parameter(parameter,
                    isComplete ? types[i] : parameter.getParameterizedType()));
        }
        return text.toString();
    }

    /** Older compilers do not mark the outer instance as hidden. */
    private static boolean startsWithOuter(Executable operation) {
        Class<?> owner = operation.getDeclaringClass();
        boolean isInner = operation instanceof Constructor<?> && owner.isMemberClass()
                && !Modifier.isStatic(owner.getModifiers());
        return isInner && operation.getParameterCount() > 0
                && operation.getParameterTypes()[0] == owner.getDeclaringClass();
    }

    private static String parameter(Parameter parameter, Type declared) {
        String type = TypeNames.of(declared);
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

        return isGeneratedForRecord(method)
                || Arrays.stream(owner.getRecordComponents())
                        .map(RecordComponent::getAccessor)
                        .anyMatch(method::equals);
    }

    private static boolean isGeneratedForRecord(Method method) {
        List<Class<?>> parameters = List.of(method.getParameterTypes());
        return switch (method.getName()) {
            case "equals" -> parameters.equals(List.of(Object.class));
            case "hashCode", "toString" -> parameters.isEmpty();
            default -> false;
        };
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
