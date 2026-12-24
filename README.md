<div align="center">
  <h1 align="center">UML Generator</h1>
  <p><i>compiled Java in, class diagram out</i>: laid out automatically, drawn with Typst.</p>

<a href="https://openjdk.org/"><img src="https://img.shields.io/badge/Java-17%2B-E76F00?style=flat-square&logo=openjdk&logoColor=white" alt="Java 17 or later" /></a>
<a href="https://typst.app"><img src="https://img.shields.io/badge/Typst-diagrams-239DAD?style=flat-square&logo=typst&logoColor=white" alt="Typst" /></a>
<a href="https://gradle.org/"><img src="https://img.shields.io/badge/Gradle-build-02303A?style=flat-square&logo=gradle&logoColor=white" alt="Gradle" /></a>
<a href="./LICENSE"><img src="https://img.shields.io/badge/License-MIT-yellow?style=flat-square" alt="MIT License" /></a>

</div>

---

## What This Is

Point it at a compiled Java project and get a UML class diagram, with nothing to arrange by hand.

1. It reads the compiled classes of a Gradle or Maven project, a class directory or a JAR.
2. It works out how the classes relate: what extends, implements, holds or only uses what.
3. It tries many layouts, keeps the best one, and writes a PDF, SVG, PNG or Typst file.

![Sample diagram of a small banking project](docs/sample.png)

## Quick Setup

**Prerequisites:** Java 17 or later, and [Typst](https://typst.app) unless you only need the
`.typ` file.

```bash
./gradlew installDist
build/install/umlgen/bin/umlgen --out uml.pdf path/to/project
```

Compile the project first, and again after changing it. All its modules are included, but not
its tests. You can pass several projects at once.

Projects compiled by IntelliJ or Eclipse work the same way. Without any of these, compile the
project yourself in its folder, on macOS or Linux:

```bash
find . -name '*.java' -exec javac -parameters -d out {} +
```

If it needs libraries, give them to `javac` with `-cp "libs/*"`, and to this tool with
`--classpath libs`.

## Design

- **Nothing overlaps:** boxes and labels keep clear of each other.
- **Lines stay readable:** they are only horizontal and vertical, and never run through a box.
- **Every relation is an arrow:** where one would cross others, it leads to a small box with only
  the name of the class. The full class is elsewhere on the page. In a PDF, click the small box to
  get there.
- **Few crossings:** some projects cannot be drawn without any. Where two lines do cross, the less
  important one has a gap.
- **Related classes stay together:** classes push apart while lines pull them together, so they
  form groups.
- **Picks the best of many:** it tries 16 layouts and keeps the one with the fewest crossings.

### Why Small Boxes

UML allows a class to appear more than once, and a box without its other sections means that they
are hidden. The other ways to draw everything on one page were worse. Tested on two real projects,
with 77 classes and 157 relations, and with 116 classes and 308 relations:

| Way to draw them | Crossings | Relations without an arrow |
| :--------------- | --------: | -------------------------: |
| **Small boxes** | 1 and 4 | 0 and 0 |
| Every class once, all arrows | 73 and 503 | 0 and 3 |
| Every class once, no "use" arrows | 18 and 43 | 57 and 165 |

Without "use" arrows, 31 of the 116 classes had no arrow at all.

## Options

| Option | Default | What it does |
| :----- | :------ | :----------- |
| `--out <file>` | `uml.pdf` | The file to write: `.pdf`, `.svg`, `.png` or `.typ` |
| `--package <names>` | all | Only draws these packages, such as `model,service`; part of a name is enough |
| `--hide-methods` | off | Only draws fields |
| `--dependencies <which>` | `key` | "Use" arrows: `key` leaves out those that other arrows already imply, `all` or `none` |
| `--classpath <paths>` | none | Libraries the classes need, separated by `:` (`;` on Windows) |
| `--dark` | off | Light lines and text on a dark page |

The `.typ` source is always written next to the output, **replacing any file with that name**.

For a big project, start with `--package` or `--hide-methods`. The diagram is drawn several times
to find the most readable one, so one with about a hundred classes can take a minute.

## Reading the Diagram

| Line | Meaning |
| :--- | :------ |
| Solid, hollow triangle | Extends |
| Dashed, hollow triangle | Implements |
| Solid, open arrow | Has a field of that type, for an object made elsewhere |
| Solid, hollow diamond | Has a collection, map or array of them, made elsewhere |
| Solid, filled diamond | Has one or many of them, made for this class |
| Dashed, open arrow, "«use»" | Only uses it inside methods or their signatures |

Lines of the same kind can join and share one arrowhead, such as those of all subclasses of a class.

The number at the end of a line says how many objects the field refers to:

| Number | Field |
| :----- | :---- |
| `1` | A plain field |
| `0..1` | An `Optional`, or the same from Guava or Vavr |
| `0..*` | A collection, map or array |

## Correcting the Diagram

Some things are a guess, such as who owns an object. They can be corrected in the `.typ` file that
is written next to every diagram:

1. Copy it to another name, such as `uml-final.typ`, since the next run **replaces it**.
2. Search for the class. Above every line is a comment such as `// Shop owns 0..* Order`.
3. Change what follows it, then compile it as shown under [Development](#development).

| To | Do this |
| :- | :------ |
| Make a filled diamond hollow | Remove `fill: ink, ` from its `#shape(...)` |
| Make a hollow diamond filled | Add `fill: ink, ` at the start of its `#shape(...)` |
| Change a number | Change the text in its `#label(...)` |
| Remove a line | Delete everything from its comment to the next one |
| Change a member | Change its text in the `#class(...)` block |

Boxes and lines have fixed positions, so a line does not follow a box that is moved.

## Plain Text

`UMLFormatter` describes a single class as text, from Java code:

```java
System.out.print(UMLFormatter.format(Account.class));
```

```text
abstract Account<T extends Comparable<T>> implements Payable
--------------------------------
- {static} count: int
# {readOnly} id: T
- owner: Customer
--------------------------------
# Account(id: T, owner: Customer)
+ {abstract} fee(): Money
```

## Limitations

- **The diamonds are a guess.** Java does not record who owns an object. A diamond is filled when
  new objects are seen to be made for a field, by the class itself, its builder or subclass, or a
  factory that returns them. That can be wrong:
  - **Filled, although the class does not own them:** objects that are only copies of something
    else, such as a file, that are also shared with others, or of which only some are made for the
    class. Copies of database rows are left hollow when they are read with JDBC.
  - **Not filled, although the class owns them:** objects that a framework creates, such as JPA or
    Jackson, that pass through the methods of another library, such as Guava, or whose class is
    also read from a database.
- `1` is an assumption: Java does not record whether a plain field may be null.
- Parameter names only show for records and for classes compiled with `javac -parameters`.
  Otherwise only the types are shown.
- Classes that use a library missing from `--classpath` are skipped with a warning.

## Tech Stack

| Layer | Technology |
| :---- | :--------- |
| **Language** | Java 17, with Lombok |
| **Reading classes** | Reflection and [ASM](https://asm.ow2.io/) |
| **Layout** | Its own: force-directed placement, simulated annealing, then A* for the lines |
| **Drawing** | [Typst](https://typst.app), with the [Inter](https://rsms.me/inter/) font |
| **Tooling** | Gradle, JUnit 5 |

## Project Structure

| Directory | Description |
| :-------- | :---------- |
| `src/main/java/umlgen/` | The command line, its options and the plain text format |
| `src/main/java/umlgen/extract/` | Finds compiled classes and reads their members and relations |
| `src/main/java/umlgen/model/` | The diagram as data: classes, relations and multiplicities |
| `src/main/java/umlgen/layout/` | Places the boxes and routes the lines |
| `src/main/java/umlgen/typst/` | Writes the Typst source and runs Typst |
| `src/main/resources/umlgen/fonts/` | The bundled Inter font |
| `src/test/java/` | Tests, and the sample project in the picture above |
| `docs/` | The sample diagram |

## Development

```bash
./gradlew test    # includes the drawing rules, on random diagrams
```

To compile a `.typ` file yourself, give Typst the bundled font:

```bash
typst compile --font-path src/main/resources/umlgen/fonts uml.typ
```

## License

[MIT](./LICENSE). The bundled Inter font is under the
[SIL Open Font License](./src/main/resources/umlgen/fonts/LICENSE.txt).
