package umlgen.extract;

import java.util.*;

import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import org.objectweb.asm.tree.analysis.*;

/**
 * Finds the classes that hold values read from a database. Their objects are copies of something
 * that exists without them, so whoever makes a copy does not own the original.
 */
class DatabaseRows extends Interpreter<DatabaseRows.Origin> {
    private static final int ASM_VERSION = Opcodes.ASM9;
    private static final String RESULTS = "java/sql/ResultSet";
    private static final String READ = "get";
    private static final String WRITE = "set";
    private static final String CONSTRUCTOR = "<init>";
    /** Only asked how much room a value takes. */
    private static final SourceInterpreter SIZES = new SourceInterpreter();

    private final Set<String> found = new HashSet<>();

    /** Whether a value comes from the database. */
    record Origin(int size, boolean isRead) implements Value {
        @Override
        public int getSize() {
            return size;
        }
    }

    DatabaseRows() {
        super(ASM_VERSION);
    }

    /** Names in class files, of all classes that were given such a value so far. */
    Set<String> found() {
        return Collections.unmodifiableSet(found);
    }

    void search(ClassNode source, MethodNode method) throws AnalyzerException {
        new Analyzer<>(this).analyze(source.name, method);
    }

    private static Origin unread(int size) {
        return new Origin(size, false);
    }

    @Override
    public Origin newValue(Type type) {
        if (type == Type.VOID_TYPE)
            return null;

        return unread(type == null ? 1 : type.getSize());
    }

    @Override
    public Origin newOperation(AbstractInsnNode code) {
        return unread(SIZES.newOperation(code).getSize());
    }

    @Override
    public Origin copyOperation(AbstractInsnNode code, Origin value) {
        return value;
    }

    @Override
    public Origin unaryOperation(AbstractInsnNode code, Origin value) {
        boolean isField = code.getOpcode() == Opcodes.GETFIELD;
        return new Origin(SIZES.unaryOperation(code, null).getSize(), value.isRead() && !isField);
    }

    @Override
    public Origin binaryOperation(AbstractInsnNode code, Origin first, Origin second) {
        if (code.getOpcode() == Opcodes.PUTFIELD && second.isRead())
            found.add(((FieldInsnNode) code).owner);

        return new Origin(SIZES.binaryOperation(code, null, null).getSize(),
                first.isRead() || second.isRead());
    }

    @Override
    public Origin ternaryOperation(AbstractInsnNode code, Origin first, Origin second,
                                   Origin third) {
        return unread(1);
    }

    @Override
    public Origin naryOperation(AbstractInsnNode code, List<? extends Origin> values) {
        // Such as converting or joining values, after which they still come from the database.
        boolean isRead = values.stream().anyMatch(Origin::isRead);
        if (code instanceof InvokeDynamicInsnNode dynamic)
            return new Origin(Type.getReturnType(dynamic.desc).getSize(), isRead);
        if (!(code instanceof MethodInsnNode call))
            return new Origin(1, isRead);

        boolean isInstance = call.getOpcode() != Opcodes.INVOKESTATIC;
        boolean isWrite = isInstance && (call.name.equals(CONSTRUCTOR) || isSetter(call.name));
        if (isWrite && values.stream().skip(1).anyMatch(Origin::isRead))
            found.add(call.owner);

        boolean isRow = call.owner.equals(RESULTS) && call.name.startsWith(READ);
        return new Origin(Type.getReturnType(call.desc).getSize(), isRead || isRow);
    }

    private static boolean isSetter(String name) {
        return name.equals(WRITE) || (name.startsWith(WRITE) && name.length() > WRITE.length()
                && Character.isUpperCase(name.charAt(WRITE.length())));
    }

    @Override
    public void returnOperation(AbstractInsnNode code, Origin value, Origin expected) {
        // What a method returns is not followed.
    }

    @Override
    public Origin merge(Origin first, Origin second) {
        Origin merged = new Origin(Math.min(first.size(), second.size()),
                first.isRead() || second.isRead());
        return merged.equals(first) ? first : merged;
    }
}
