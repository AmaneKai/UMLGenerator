# UML Generator

Turns compiled Java classes into a UML class diagram, laid out automatically and drawn with [Typst](https://typst.app).

- Boxes and labels never overlap.
- Lines are only horizontal and vertical, and never run through a box or on top of each other. Where two lines cross, one jumps over the other.
- Many layouts are tried, and the one with the least empty space and fewest crossings wins.

![Sample diagram](docs/sample.png)

## Usage

```sh
./gradlew installDist
build/install/umlgen/bin/umlgen --out uml.pdf path/to/project
```

Pass one or more Gradle or Maven project folders. The project has to be compiled first, and compiled again after
changes. All its modules are included, but not its tests. Class directories and JARs work too.

`--out` can end in `.pdf`, `.svg`, `.png` or `.typ`, and the `.typ`
source is always written next to it, replacing any file with that name.

Add `--dark` for a dark version.

If the classes use libraries, add them with `--classpath`, separated by `:` (`;` on Windows). Classes that use a
missing library are skipped with a warning.

Big projects are easier to read in parts:

- `--package model,service` only draws those packages. Part of a package name is enough.
- `--hide-methods` only draws fields.
- `--layout layered` puts classes in rows or columns that follow the arrows. `--layout magnetic` lets classes push each other away while lines pull them together, so related classes form groups. The default, `auto`, tries both and keeps the better one.
- `--layout no-crossings` draws no line across another, and none that takes a long way around. Other relationships are written at the bottom of the class instead, such as `uses Product`. Related classes stay connected. It draws the whole diagram several times and keeps the most readable one, so big projects can take a few minutes.

| Line | Meaning |
|---|---|
| Solid, hollow triangle, "Extends" | extends |
| Dashed, hollow triangle | implements |
| Solid, open arrow | has a field of that type |
| Solid, hollow diamond | has a collection, map or array of them |
| Solid, filled diamond | the same, and also creates them with `new` |
| Dashed, open arrow, "Use" | only uses it inside methods or their signatures |

The diamonds are a guess, since Java does not record who owns an object.

The number at the end of a line says how many objects the field refers to: `1` for a plain field, `0..1` for an
`Optional`, and `0..*` for a collection, map or array. Java does not record whether a plain field may be null, so `1` is
an assumption.

A "Use" arrow is left out when other arrows already lead from one class to the other. Use
`--dependencies all` to show every one, or `--dependencies none` to hide them.

Parameter names are shown for records and for classes compiled with `javac -parameters`. Otherwise only the types are shown.

### Plain text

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

## Requirements

- Java 17 or later
- Typst, unless you only need the `.typ` file. To compile that file yourself, use
  `typst compile --font-path src/main/resources/umlgen/fonts uml.typ`.

## Development

`./gradlew test` checks the drawing rules on several hundred random diagrams.

## License

MIT License. The bundled [Inter](https://rsms.me/inter/) font is under the SIL Open Font License.
