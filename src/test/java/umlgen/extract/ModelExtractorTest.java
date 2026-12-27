package umlgen.extract;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.*;
import java.util.*;
import java.util.stream.*;

import org.junit.jupiter.api.*;

import umlgen.*;
import umlgen.model.*;
import umlgen.sample.*;

class ModelExtractorTest {
    private static List<Class<?>> samples() throws Exception {
        Path classes = Path.of(Account.class.getProtectionDomain().getCodeSource()
                .getLocation().toURI());
        return ClassResolver.resolve(List.of(classes), List.of(),
                name -> name.startsWith("umlgen.sample."), new SkippedClasses());
    }

    @Test
    void findsRelationships() throws Exception {
        SkippedClasses skipped = new SkippedClasses();
        Set<String> found = ModelExtractor.extract(samples(), skipped).relations().stream()
                .map(ModelExtractorTest::describe)
                .collect(Collectors.toSet());
        assertEquals(Set.of(
                "IMPLEMENTATION Account Payable",
                "INHERITANCE SavingsAccount Account",
                "INHERITANCE BusinessAccount Account",
                "ASSOCIATION Account Customer 1",
                "COMPOSITION Account Transaction 0..*",
                "ASSOCIATION BusinessAccount Customer 1",
                "AGGREGATION Customer Account 0..*",
                "ASSOCIATION Customer CustomerName 1",
                "ASSOCIATION Transaction Money 1",
                "ASSOCIATION Transaction TransactionType 1",
                "ASSOCIATION Transaction Transaction 0..1",
                "DEPENDENCY Payable Money",
                "DEPENDENCY Account Money",
                "DEPENDENCY Account TransactionType",
                "DEPENDENCY SavingsAccount Customer",
                "DEPENDENCY SavingsAccount Money",
                "DEPENDENCY BusinessAccount Money"), found);
    }

    private static String describe(Relation relation) {
        String ends = relation.kind() + " " + relation.from() + " " + relation.to();
        String multiplicity = Objects.toString(relation.multiplicity(), "");
        return (ends + " " + multiplicity).replace("umlgen.sample.", "").trim();
    }

    @Test
    void scanningDoesNotRunStaticInitializers() throws Exception {
        ClassDiagram diagram = ModelExtractor.extract(samples(), new SkippedClasses());
        assertTrue(diagram.classes().stream()
                .anyMatch(model -> model.id().equals(ClassId.of(Account.class))));
        assertNull(System.getProperty("umlgen.sample.initialized"));
    }

    @Test
    void formatsText() {
        assertEquals("""
                abstract Account<T extends Comparable<T>> implements Payable
                --------------------------------
                - {static} count: int
                # {readOnly} id: T
                - owner: Customer
                - {readOnly} transactions: List<Transaction>
                --------------------------------
                # Account(id: T, owner: Customer)
                + {abstract} fee(): Money
                + pay(amount: Money): void
                + {static} getCount(): int
                """, UMLFormatter.format(Account.class));
        assertTrue(UMLFormatter.format(Payable.class).startsWith("<<interface>> Payable\n"));
        assertTrue(UMLFormatter.format(TransactionType.class)
                .startsWith("<<enum>> TransactionType\n"));
        assertTrue(UMLFormatter.format(Money.class).startsWith("<<record>> Money\n"));
        assertTrue(UMLFormatter.format(SavingsAccount.class)
                .startsWith("SavingsAccount extends Account<Integer>\n"));
    }

    @Test
    void leavesOutCompilerGeneratedMethods() {
        List<String> operations = ModelExtractor.model(Money.class).operations().stream()
                .map(ClassModel.Member::text).toList();
        assertEquals(List.of("Money(cents: long, currency: Currency)",
                "euros(cents: long): Money", "plus(other: Money): Money"), operations);
        assertTrue(ModelExtractor.model(TransactionType.class).operations().isEmpty());
    }
}
