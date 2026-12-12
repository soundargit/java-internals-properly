# Part 20: the Java Memory Model beyond volatile

Code for **[The Result That Can't Happen Happened 37 Times: Java's Memory Model Beyond volatile](https://medium.com/@contactsogi/the-java-memory-model-beyond-volatile-results-no-source-code-ordering-allows-2ed19e29e6da)**.

The claim: with a data race, Java and the hardware can produce results that no interleaving of your source allows. Release/acquire is enough to hand data over but not for Dekker-style checks; only `volatile`, a lock or compare-and-set gives a total order. `final` protects you only if `this` doesn't escape the constructor.

## Build

```bash
mvn -q -pl part-20-memory-model package -DskipTests
```

The module compiles with `-Xlint:all`, so the build log shows two `[this-escape]` warnings for `ThisEscape`. They're deliberate: that class demonstrates the bug the warning catches.

## Experiments

| Class | What it shows |
|---|---|
| `Dekker` | Experiments 1 and 2: both threads read 0 with plain fields and release/acquire, never with volatile |
| `ThisEscape` | A `final` field read as `null` because the superclass constructor called an overridable method |
| `StoreCost` | 200 million volatile, `setRelease` and `setOpaque` writes |

```bash
java -cp part-20-memory-model/target/classes properly.part20.Dekker            # 2,000,000 runs per mode
java -cp part-20-memory-model/target/classes properly.part20.Dekker 500000
java -cp part-20-memory-model/target/classes properly.part20.ThisEscape
java -cp part-20-memory-model/target/classes properly.part20.StoreCost
```

The article measured, on x86 with 2 vCPUs and JDK 21, in two runs of 2,000,000: plain 37 and 72, release/acquire 44 and 61, volatile 0. A later run of 500,000 printed:

```
amd64, 2 CPUs, Java 21.0.13
plain fields:     r1 == 0 && r2 == 0 in 30 of 500,000 runs
release/acquire:  r1 == 0 && r2 == 0 in 32 of 500,000 runs
volatile fields:  r1 == 0 && r2 == 0 in 0 of 500,000 runs
```

The plain and release/acquire counts vary from run to run and machine to machine, and can be 0 on a short run. The volatile count must always be 0. If it isn't, you've found a JVM bug.

`StoreCost` carries the article's warning: in a tight loop the compiler may merge the cheaper stores, so the gap between volatile and release overstates the real difference.

## On ARM

x86 allows only store-then-load reordering; ARM allows all four combinations. The [litmus workflow](../.github/workflows/litmus.yml) runs `Dekker` on an x86 runner and an arm64 runner and writes both sets of counts to the run summary. Run it from the Actions tab.

## jcstress

`Dekker` is a teaching harness. OpenJDK's [jcstress](https://github.com/openjdk/jcstress) is the proper tool: it runs litmus tests millions of times across many thread schedules. `src/jcstress` has the three Dekker variants as jcstress tests: plain and release/acquire mark `0, 0` as interesting; volatile marks it forbidden.

```bash
mvn -pl part-20-memory-model -Pjcstress package -DskipTests
java -jar part-20-memory-model/target/jcstress.jar -t DekkerStress -m quick
```

The latest jcstress release on Maven Central is 0.16, from February 2023. Users have reported problems with it on recent JDKs, so the build uses it only through the opt-in `jcstress` profile, CI runs it on JDK 21 only, and that job can't fail the build. The tests compile against jcstress's annotations, but they haven't been run here yet; the first run of the litmus workflow will show whether 0.16 works on the runners.

## Tests

`MemoryModelTest` checks what's guaranteed:

- volatile Dekker never reads both zeros
- the `final` field is read as `null` when `this` escapes
- a listener registered from its own constructor is seen half-built
- the copy-paste kit's immutable config, volatile holder, release/acquire hand-off and listener factory work

The plain and release/acquire results aren't tested: the memory model allows them, but it doesn't require them.
