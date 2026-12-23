package umlgen.extract;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

import org.junit.jupiter.api.*;

import umlgen.model.ClassModel.*;

class ClassContentsTest {
    static class Chain<T> {
        class Node {
            Node next;
        }
    }

    static class Built {
        Built(String name) {}

        Built() {}

        Built(int first, int second) {}

        Built(int first) {}
    }

    @Test
    void innerClassesOfGenericClassesKeepTheirName() {
        assertEquals(List.of("next: Node"),
                texts(ModelExtractor.model(Chain.Node.class).fields()));
    }

    @Test
    void constructorsAreInSourceOrder() {
        List<Integer> counts = texts(ModelExtractor.model(Built.class).operations()).stream()
                .map(text -> text.equals("Built()") ? 0 : text.split(",").length).toList();
        assertEquals(List.of(1, 0, 2, 1), counts);
    }

    private static List<String> texts(List<Member> members) {
        return members.stream().map(Member::text).toList();
    }
}
