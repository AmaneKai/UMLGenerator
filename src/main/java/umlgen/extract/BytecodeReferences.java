package umlgen.extract;

import java.util.*;
import java.util.stream.*;

import lombok.experimental.*;

import org.objectweb.asm.*;
import org.objectweb.asm.commons.*;
import org.objectweb.asm.tree.*;

import umlgen.model.*;

/** Reads what reflection cannot see: the classes used inside methods, and the order of methods. */
@UtilityClass
class BytecodeReferences {
    private static final int ASM_VERSION = Opcodes.ASM9;

    /**
     * @param mentioned every class mentioned
     * @param methods   name and descriptor of each method, in source order
     */
    record References(Set<ClassId> mentioned, List<String> methods) {}

    static References of(Class<?> source) {
        return of(source, ClassFile.readWithLocal(source));
    }

    static References of(Class<?> source, List<ClassNode> code) {
        References found = new References(new HashSet<>(), new ArrayList<>());
        if (code.isEmpty())
            return found;

        code.get(0).methods.forEach(method -> found.methods().add(method.name + method.desc));
        for (ClassNode part : code) {
            part.accept(new UsesOnly(new MentionCollector(found)));
            Set<String> listed = ClassFile.listed(source, part.name);
            listed.removeAll(relatives(part));
            listed.stream()
                    .filter(BytecodeReferences::isClassName)
                    .map(BytecodeReferences::classId)
                    .forEach(found.mentioned()::add);
        }
        return found;
    }

    private static boolean isClassName(String internalName) {
        return internalName != null && !internalName.isBlank() && !internalName.startsWith("[");
    }

    /** Classes that are listed because of where they are declared, and not because of a use. */
    private static Set<String> relatives(ClassNode source) {
        Set<String> found = new HashSet<>();
        source.innerClasses.forEach(inner -> found.addAll(
                Arrays.asList(inner.name, inner.outerName)));
        found.add(source.nestHostClass);
        Stream.of(source.nestMembers, source.permittedSubclasses).filter(Objects::nonNull)
                .forEach(found::addAll);
        return found;
    }

    private static ClassId classId(String internalName) {
        return new ClassId(internalName.replace('/', '.'));
    }

    /** Is asked to rename every class mentioned, which is a simple way to see all of them. */
    private static class MentionCollector extends Remapper {
        private final References found;

        MentionCollector(References found) {
            super(ASM_VERSION);
            this.found = found;
        }

        @Override
        public String map(String internalName) {
            found.mentioned().add(classId(internalName));
            return internalName;
        }
    }

    /** Leaves out the lists of nested and permitted classes in a class file: those are not uses. */
    private static class UsesOnly extends ClassRemapper {
        UsesOnly(Remapper remapper) {
            // Needs a class to write to, or the code inside the methods is not looked at.
            super(ASM_VERSION, new ClassNode(), remapper);
        }

        /** Leaves out copies of inherited methods, which the compiler adds to some classes. */
        @Override
        public MethodVisitor visitMethod(int access, String name, String descriptor,
                                         String signature, String[] exceptions) {
            boolean isCopy = (access & Opcodes.ACC_BRIDGE) != 0;
            return isCopy ? null
                    : super.visitMethod(access, name, descriptor, signature, exceptions);
        }

        @Override
        public void visitInnerClass(String name, String outerName, String innerName, int access) {}

        @Override
        public void visitOuterClass(String owner, String name, String descriptor) {}

        @Override
        public void visitNestHost(String nestHost) {}

        @Override
        public void visitNestMember(String nestMember) {}

        @Override
        public void visitPermittedSubclass(String permittedSubclass) {}
    }
}
