# Part 11: records, sealed types and pattern matching

Code for **[Make Missing Cases a Compile Error: Records, Sealed Types and Pattern Matching](https://medium.com/@contactsogi/java-records-sealed-types-and-pattern-matching-make-missing-cases-a-compile-error-961e71001e08)**.

## Build

```bash
mvn -q -pl part-11-records-sealed-patterns package -DskipTests
```

Everything compiles for Java 21. The article's `describe` uses the unnamed pattern `_` (Java 22), so that version, `PaymentsUnnamed`, sits in `src/main/java25` and is compiled only on JDK 25+ builds by a profile.

## Experiments

```bash
java -cp part-11-records-sealed-patterns/target/classes properly.part11.Payments
java -cp part-11-records-sealed-patterns/target/classes properly.part11.ExhaustivenessDemo
```

`ExhaustivenessDemo` replays the article's opening story with the real compiler (it needs a JDK):

```
Added PartiallyRefunded, switch without default: compiles = false
  .../demo/Report.java:4: error: the switch expression does not cover all possible input values
Added PartiallyRefunded, switch with default:    compiles = true  (the bug from the article's opening)
Old compiled switch meets the new case at runtime: java.lang.MatchException
```

## Tests

`RecordsAndPatternsTest`:

- The compact constructor rejects invalid `Money`; records are final and generate `equals`, `hashCode` and `toString`.
- A mutable `List` component changes the record's hash code under a `HashSet`; `List.copyOf` fixes it.
- Two records holding equal arrays aren't equal unless you override `equals`.
- Record patterns and guards run in order; `null` throws unless there's a `case null`.
- Adding a permitted type breaks every switch without a `default`, and a `default` hides the problem.
- A separately compiled switch fails with `MatchException`.
- A dominated case is a compile error.

`UnnamedPatternTest` runs on JDK 25+ only.
