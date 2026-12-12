# Part 21: what the JIT does to your code

Code for **[What the JIT Actually Does to Your Java Code](https://medium.com/@contactsogi/what-the-jit-actually-does-to-your-java-code-47902b68a66a)**, the series finale.

## Build

```bash
mvn -q -pl part-21-jit package -DskipTests
```

## Experiments

```bash
java -cp part-21-jit/target/classes properly.part21.Warmup
java -cp part-21-jit/target/classes properly.part21.EscapeAnalysis
java -XX:-DoEscapeAnalysis -cp part-21-jit/target/classes properly.part21.EscapeAnalysis
java -cp part-21-jit/target/classes properly.part21.Vectorisation
java -XX:-UseSuperWord -cp part-21-jit/target/classes properly.part21.Vectorisation
java -cp part-21-jit/target/classes properly.part21.DeadCode
java -Xlog:deoptimization=debug -cp part-21-jit/target/classes properly.part21.Deoptimisation | grep class_check
java -XX:+PrintCompilation -cp part-21-jit/target/classes properly.part21.Deoptimisation | grep total
```

On JDK 21:

```
round  1:   8254 us        (warm-up: interpreter and early tiers)
round  2:   2205 us

bytes allocated for 10,000,000 Points: 0 (0.00 bytes per Point)
bytes allocated for 10,000,000 Points: 240,000,000 (24.00 bytes per Point)    -XX:-DoEscapeAnalysis

int[] add: 0.125 ns per element / sum of 1,000,000 ints: 0.126 ms
int[] add: 0.367 ns per element / sum of 1,000,000 ints: 0.357 ms             -XX:-UseSuperWord

round 4: unused result 0 ms, used result 260 ms

level=4 Deoptimisation.total(...) trap_bci=27 class_check maybe_recompile
```

The vectorisation numbers depend on the CPU's vector width. On JDK 25 `PrintCompilation` adds a reason after "made not entrant".

## Benchmarks (JMH)

```bash
java -jar part-21-jit/target/benchmarks.jar VectorBenchmark      # with and without SuperWord, separate forks
java -jar part-21-jit/target/benchmarks.jar DeadCodeBenchmark    # discarded vs consumed result
```

## Tests

`JitBehaviourTest` checks the JIT through its own logs and counters, in child JVMs:

- **Escape analysis:** almost no bytes with it, exactly 240,000,000 without.
- **Deoptimisation:** a new type at a hot call site causes a `class_check` deoptimisation, and the compiled code is made not entrant.
- **Inlining after recompilation:** both `area()` methods end up inlined.
- **Inlining limits:** `MaxInlineSize` is 35, and `FreqInlineSize` is 325 on x64.
