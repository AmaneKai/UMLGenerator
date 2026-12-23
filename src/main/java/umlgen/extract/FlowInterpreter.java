package umlgen.extract;

import java.util.*;
import java.util.stream.*;

import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import org.objectweb.asm.tree.analysis.*;

import umlgen.extract.Place.*;

/** Follows the objects in one method, and writes down where they are put. */
class FlowInterpreter extends Interpreter<Origins> {
    private static final int ASM_VERSION = Opcodes.ASM9;
    /** Only asked how much room a value takes. */
    private static final SourceInterpreter SIZES = new SourceInterpreter();

    private final ProjectCode project;
    private final String owner;
    private final String method;
    private final ObjectFlow.Writer flow;
    private final CallInterpreter calls;

    /** @param owner the class with the method */
    FlowInterpreter(ProjectCode project, String owner, MethodNode method, ObjectFlow flow) {
        super(ASM_VERSION);
        this.project = project;
        this.owner = owner;
        this.method = method.name + method.desc;
        this.flow = flow.writer(owner);
        this.calls = new CallInterpreter(project, owner, this.flow);
    }

    @Override
    public Origins newValue(Type type) {
        if (type == Type.VOID_TYPE)
            return null;

        return Origins.unknown(type == null ? 1 : type.getSize());
    }

    @Override
    public Origins newParameterValue(boolean isInstanceMethod, int local, Type type) {
        boolean isThis = isInstanceMethod && local == 0;
        return isThis || !Origins.isObject(type) ? newValue(type)
                : Origins.of(new Parameter(owner, method, local));
    }

    @Override
    public Origins newOperation(AbstractInsnNode code) throws AnalyzerException {
        if (code.getOpcode() == Opcodes.NEW)
            return Origins.of(new Created(owner, ((TypeInsnNode) code).desc, code));
        if (code.getOpcode() == Opcodes.GETSTATIC)
            return new Origins(field(code), fieldSize(code));

        return Origins.unknown(SIZES.newOperation(code).getSize());
    }

    @Override
    public Origins copyOperation(AbstractInsnNode code, Origins value) {
        return value;
    }

    @Override
    public Origins unaryOperation(AbstractInsnNode code, Origins value) throws AnalyzerException {
        int opcode = code.getOpcode();
        if (opcode == Opcodes.CHECKCAST)
            return value;
        if (opcode == Opcodes.ANEWARRAY)
            return Origins.of(new Result(owner, code));
        if (opcode == Opcodes.GETFIELD)
            return new Origins(field(code), fieldSize(code));
        if (opcode == Opcodes.PUTSTATIC)
            flow.move(value.places(), field(code));

        return Origins.unknown(SIZES.unaryOperation(code, null).getSize());
    }

    @Override
    public Origins binaryOperation(AbstractInsnNode code, Origins first, Origins second)
            throws AnalyzerException {
        if (code.getOpcode() == Opcodes.AALOAD)
            return first;
        if (code.getOpcode() == Opcodes.PUTFIELD)
            flow.move(second.places(), field(code));

        return Origins.unknown(SIZES.binaryOperation(code, null, null).getSize());
    }

    /** Only called to store something in an array. */
    @Override
    public Origins ternaryOperation(AbstractInsnNode code, Origins array, Origins index,
                                    Origins value) {
        flow.add(value.places(), array.places());
        return Origins.unknown(1);
    }

    @Override
    public Origins naryOperation(AbstractInsnNode code, List<? extends Origins> values) {
        if (code instanceof MethodInsnNode call)
            return calls.call(call, values);
        if (code instanceof InvokeDynamicInsnNode dynamic)
            return calls.function(dynamic, values);

        return Origins.of(new Result(owner, code));
    }

    @Override
    public void returnOperation(AbstractInsnNode code, Origins value, Origins expected) {
        flow.show(value.places(), Set.of(new Returned(owner, method)));
    }

    @Override
    public Origins merge(Origins first, Origins second) {
        int size = Math.min(first.size(), second.size());
        if (size == first.size() && first.places().containsAll(second.places()))
            return first;

        Set<Place> places = new HashSet<>(first.places());
        places.addAll(second.places());
        return new Origins(places, size);
    }

    /** The field that is read or written, or nothing if it is not in the project. */
    private Set<Place> field(AbstractInsnNode code) {
        FieldInsnNode access = (FieldInsnNode) code;
        if (!Origins.isObject(Type.getType(access.desc)))
            return Set.of();

        return project.fieldOwner(access.owner, access.name).stream()
                .map(declaring -> new InField(declaring, access.name))
                .collect(Collectors.toSet());
    }

    private static int fieldSize(AbstractInsnNode code) {
        return Type.getType(((FieldInsnNode) code).desc).getSize();
    }
}
