package umlgen.extract;

import java.io.*;
import java.util.*;

import lombok.experimental.*;

import org.objectweb.asm.*;
import org.objectweb.asm.commons.*;

import umlgen.model.*;

/** Reads what reflection cannot see: the classes used inside methods, and the order of methods. */
@UtilityClass
class BytecodeReferences {
    private static final int ASM_VERSION = Opcodes.ASM9;

    /**
     * @param mentioned every class mentioned
     * @param created   the classes it makes instances of
     * @param methods   name and descriptor of each method, in source order
     */
    record References(Set<ClassId> mentioned, Set<ClassId> created, List<String> methods) {}

    static References of(Class<?> source) {
        References found = new References(new HashSet<>(), new HashSet<>(), new ArrayList<>());
        String file = "/" + source.getName().replace('.', '/') + ".class";
        try (InputStream in = source.getResourceAsStream(file)) {
            if (in == null) return found;
            ClassVisitor visitor = new UsesOnly(new Methods(found), new MentionCollector(found));
            new ClassReader(in).accept(visitor, ClassReader.SKIP_DEBUG);
        } catch (IOException | IllegalArgumentException e) {
            System.err.println("warning: could not read what " + source.getName()
                    + " uses (" + e + ")");
        }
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

    private static class Methods extends ClassVisitor {
        private final References found;

        Methods(References found) {
            super(ASM_VERSION);
            this.found = found;
        }

        @Override
        public MethodVisitor visitMethod(int access, String name, String descriptor,
                                         String signature, String[] exceptions) {
            found.methods().add(name + descriptor);
            return new Creations(found);
        }
    }

    private static class Creations extends MethodVisitor {
        private final References found;

        Creations(References found) {
            super(ASM_VERSION);
            this.found = found;
        }

        @Override
        public void visitTypeInsn(int opcode, String type) {
            if (opcode == Opcodes.NEW) found.created().add(classId(type));
        }

        @Override
        public void visitInvokeDynamicInsn(String name, String descriptor, Handle bootstrap,
                                           Object... arguments) {
            for (Object argument : arguments) {
                if (isConstructor(argument)) {
                    found.created().add(classId(((Handle) argument).getOwner()));
                }
            }
        }

        /** Whether this is a constructor reference, such as CartItem::new. */
        private static boolean isConstructor(Object argument) {
            return argument instanceof Handle handle
                    && handle.getTag() == Opcodes.H_NEWINVOKESPECIAL;
        }
    }

    /** Leaves out the lists of nested classes in a class file, which are not uses. */
    private static class UsesOnly extends ClassRemapper {
        UsesOnly(ClassVisitor next, Remapper remapper) {
            super(ASM_VERSION, next, remapper);
        }

        @Override
        public void visitInnerClass(String name, String outerName, String innerName, int access) {}

        @Override
        public void visitOuterClass(String owner, String name, String descriptor) {}

        @Override
        public void visitNestHost(String nestHost) {}

        @Override
        public void visitNestMember(String nestMember) {}
    }
}
