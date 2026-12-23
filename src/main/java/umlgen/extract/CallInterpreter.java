package umlgen.extract;

import java.util.*;
import java.util.stream.*;

import lombok.*;

import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

import umlgen.extract.Place.*;

/** Follows objects into and out of the methods and lambdas that the code of a class calls. */
@RequiredArgsConstructor
class CallInterpreter {
    private static final String CONSTRUCTOR = "<init>";
    private static final String STREAMS = "java/util/stream/";
    private static final String LAMBDAS = "java/lang/invoke/LambdaMetafactory";
    /** Which argument of the lambda factory is the method with the code. */
    private static final int LAMBDA_BODY = 1;
    /** How the names of library methods start that keep their arguments. */
    private static final List<String> STORING = List.of(CONSTRUCTOR, "add", "put", "set", "offer",
            "push", "replace", "merge", "compute", "fill");

    private final ProjectCode project;
    /** The class with the code. */
    private final String owner;
    private final ObjectFlow.Writer flow;

    Origins call(MethodInsnNode call, List<? extends Origins> values) {
        Type returned = Type.getReturnType(call.desc);
        String called = call.name + call.desc;
        boolean isStatic = call.getOpcode() == Opcodes.INVOKESTATIC;
        boolean isExact = isStatic || call.getOpcode() == Opcodes.INVOKESPECIAL;
        Set<String> targets = project.implementations(call.owner, called, isExact);
        if (!targets.isEmpty()) {
            targets.forEach(target ->
                    pass(target, called, call.desc, isStatic, values, Set.of()));
            return Origins.isObject(returned) ? new Origins(returnedBy(targets, called), 1)
                    : Origins.unknown(returned.getSize());
        }
        // Without its code, there is no telling what a method does with an object.
        if (!ProjectCode.isLibrary(call.owner) || values.isEmpty())
            return Origins.unknown(returned.getSize());

        Set<Place> holder = values.get(0).places();
        for (Origins argument : values.subList(1, values.size())) {
            if (isStoring(call.name))
                flow.add(argument.places(), holder);
            // A lambda gets to see what is in the collection or stream.
            flow.show(holder, argument.places().stream()
                    .filter(LambdaInput.class::isInstance).collect(Collectors.toSet()));
        }
        if (!Origins.isObject(returned))
            return Origins.unknown(returned.getSize());

        Origins result = Origins.of(new Result(owner, call));
        values.forEach(value -> flow.move(value.places(), result.places()));
        // A stream makes something new, but a list inside a map is still part of that map.
        if (!isStatic && !call.owner.startsWith(STREAMS))
            flow.show(holder, result.places());
        return result;
    }

    /** A lambda or method reference, which stands for what it returns. */
    Origins function(InvokeDynamicInsnNode code, List<? extends Origins> captured) {
        if (!code.bsm.getOwner().equals(LAMBDAS))
            return Origins.unknown(Type.getReturnType(code.desc).getSize());

        Handle body = (Handle) code.bsmArgs[LAMBDA_BODY];
        LambdaInput input = new LambdaInput(owner, code);
        if (body.getTag() == Opcodes.H_NEWINVOKESPECIAL)
            return Origins.of(new Created(owner, body.getOwner(), code), input);

        String called = body.getName() + body.getDesc();
        boolean isStatic = body.getTag() == Opcodes.H_INVOKESTATIC;
        boolean isExact = isStatic || body.getTag() == Opcodes.H_INVOKESPECIAL;
        Set<String> targets = project.implementations(body.getOwner(), called, isExact);
        if (!targets.isEmpty()) {
            targets.forEach(target ->
                    pass(target, called, body.getDesc(), isStatic, captured, Set.of(input)));
            Set<Place> places = returnedBy(targets, called);
            places.add(input);
            return new Origins(places, 1);
        }
        // Such as items::add
        boolean isStoring = ProjectCode.isLibrary(body.getOwner()) && isStoring(body.getName());
        if (isStoring && !captured.isEmpty())
            flow.add(Set.of(input), captured.get(0).places());

        return Origins.of(input);
    }

    /** @param rest where the arguments come from that are not among the values */
    private void pass(String target, String called, String descriptor, boolean isStatic,
                      List<? extends Origins> values, Set<Place> rest) {
        // The object itself comes first, both among the values and the local variables.
        int number = isStatic ? 0 : 1;
        int local = number;
        for (Type type : Type.getArgumentTypes(descriptor)) {
            Set<Place> parameter = Set.of(new Parameter(target, called, local));
            if (number < values.size()) {
                flow.show(values.get(number).places(), parameter);
            } else {
                flow.show(rest, parameter);
            }

            number++;
            local += type.getSize();
        }
    }

    private static Set<Place> returnedBy(Set<String> targets, String called) {
        return targets.stream()
                .map(target -> new Returned(target, called)).collect(Collectors.toSet());
    }

    private static boolean isStoring(String name) {
        return STORING.stream().anyMatch(name::startsWith);
    }
}
