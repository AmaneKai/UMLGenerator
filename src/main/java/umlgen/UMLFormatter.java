package umlgen;

import java.lang.reflect.*;

import lombok.experimental.*;

import umlgen.extract.*;
import umlgen.model.*;
import umlgen.model.ClassModel.Member;

/** Formats a class as plain text. */
@UtilityClass
public class UMLFormatter {
    private static final String SEPARATOR = "--------------------------------\n";

    public static void print(Class<?> clazz) {
        System.out.println(format(clazz));
    }

    public static String format(Class<?> clazz) {
        ClassModel model = ModelExtractor.model(clazz);
        StringBuilder text = new StringBuilder(header(clazz, model)).append('\n').append(SEPARATOR);
        model.fields().forEach(field -> text.append(line(field)));
        text.append(SEPARATOR);
        model.operations().forEach(operation -> text.append(line(operation)));
        return text.toString();
    }

    private static String header(Class<?> clazz, ClassModel model) {
        StringBuilder text = new StringBuilder();
        if (model.stereotype() != null)
            text.append("<<").append(model.stereotype()).append(">> ");
        if (model.isAbstract())
            text.append("abstract ");

        text.append(model.name());

        Type parent = clazz.getGenericSuperclass();
        if (parent != null && parent != Object.class && !clazz.isEnum() && !clazz.isRecord())
            text.append(" extends ").append(TypeNames.of(parent));

        Type[] interfaces = clazz.getGenericInterfaces();
        if (interfaces.length > 0)
            text.append(clazz.isInterface() ? " extends " : " implements ")
                    .append(TypeNames.join(interfaces, ", "));

        return text.toString();
    }

    private static String line(Member member) {
        return member.visibility() + " "
                + (member.isStatic() ? "{static} " : "")
                + (member.isAbstract() ? "{abstract} " : "")
                + (member.isReadOnly() ? "{readOnly} " : "")
                + member.text() + "\n";
    }
}
