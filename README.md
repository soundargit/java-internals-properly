# Java Internals, Properly: the code

[![build](https://github.com/soundargit/java-internals-properly/actions/workflows/ci.yml/badge.svg)](https://github.com/soundargit/java-internals-properly/actions/workflows/ci.yml)

Runnable experiments and tests for **[Java Internals, Properly](https://medium.com/@contactsogi)**, a 21-part series on how Java actually works under the hood.

Every article in the series rests on a measurement: 37 impossible results in two million runs, a `LinkedList` insert 20 times slower than `ArrayList`, 20,747 duplicate IDs from a counter that looks correct. This repository lets you run those experiments yourself, on your machine and your JDK.

## What's in each module

Each part gets one Maven module, `part-NN-name`, with up to four kinds of code:

- **Experiments:** small `main` programs that print what the article printed. Run them to see the effect.
- **Tests:** JUnit tests for behaviour that holds on every machine, such as a lost update, a `NoClassDefFoundError` chain, or a `final` field read as `null`. CI runs these on every push.
- **Benchmarks:** JMH versions of the article's timings, where the article measured performance.
- **Litmus tests:** jcstress versions of memory-model experiments (Part 20).

Timings are never tests. They depend on your CPU, your JDK and what else is running, so they live in the experiments and benchmarks. The README of each module shows the article's numbers and what to expect.

## The modules

| Part | Article | Module | Has |
|---|---|---|---|
| 1 | [Virtual Threads Won't Save You From These Four Problems](https://medium.com/@contactsogi/java-virtual-threads-what-they-fix-and-four-things-they-dont-314bbffc3a9d) | [`part-01-virtual-threads`](part-01-virtual-threads) | experiments, tests |
| 2 | [What Really Happens When You Call HashMap.put()](https://medium.com/@contactsogi/inside-javas-hashmap-what-really-happens-when-you-call-put-b1b7498fd3d1) | [`part-02-hashmap-internals`](part-02-hashmap-internals) | experiments, tests, JMH |
| 3 | [ConcurrentHashMap Is Thread-Safe. Your Code Using It Probably Isn't.](https://medium.com/@contactsogi/concurrenthashmap-explained-how-it-stays-thread-safe-and-the-bug-it-cant-fix-for-you-128941369aef) | [`part-03-concurrenthashmap`](part-03-concurrenthashmap) | experiments, tests |
| 4 | [volatile Is Half the Answer. Here's the Half That Breaks Production.](https://medium.com/@contactsogi/java-internals-part-4-javas-volatile-keyword-what-it-guarantees-what-it-doesn-t-and-why-076075fc850c) | [`part-04-volatile-happens-before`](part-04-volatile-happens-before) | experiments, tests |
| 5 | [Your Service Is Up but Not Responding: Deadlock, Livelock or Starvation?](https://medium.com/@contactsogi/java-internals-part-5-deadlock-livelock-and-starvation-in-java-how-to-recognise-each-one-and-e4038ebb544d) | [`part-05-deadlock-livelock-starvation`](part-05-deadlock-livelock-starvation) | experiments, tests |
| 6 | [Green Dashboards, Zero Errors, and a Java Service About to Fall Over](https://medium.com/@contactsogi/java-internals-part-6-the-unbounded-queue-trap-how-a-java-thread-pool-hides-overload-until-it-4275e527b862) | [`part-06-unbounded-queue-trap`](part-06-unbounded-queue-trap) | experiments, tests |
| 7 | [Which Garbage Collector Is Your Java Service Running? Probably Not the One You Think](https://medium.com/@contactsogi/java-internals-part-7-choosing-a-java-garbage-collector-in-2026-g1-zgc-parallel-or-shenandoah-dd6c9f9dc0b7) | [`part-07-choosing-a-gc`](part-07-choosing-a-gc) | experiments, tests, script, container check |
| 8 | [Kubernetes Killed Your Java Pod. The Heap Was Fine.](https://medium.com/@contactsogi/oom-killed-with-a-healthy-heap-where-your-java-pods-memory-really-goes-aed2c4edc7c5) | [`part-08-oomkilled-healthy-heap`](part-08-oomkilled-healthy-heap) | experiments, tests, container check |
| 9 | [Your Weekly Restart Is Hiding a Memory Leak](https://medium.com/@contactsogi/hunting-a-java-memory-leak-in-production-from-gc-logs-to-the-line-of-code-2d34d397352e) | [`part-09-memory-leak-hunt`](part-09-memory-leak-hunt) | experiments, tests |
| 10 | [Your JVM Is at 100% CPU. Find the Guilty Method in Four Steps](https://medium.com/@contactsogi/high-cpu-in-a-jvm-find-the-hot-method-in-four-steps-5b93843f776f) | [`part-10-high-cpu`](part-10-high-cpu) | experiments, tests, script |
| 11 | [Make Missing Cases a Compile Error: Records, Sealed Types and Pattern Matching](https://medium.com/@contactsogi/java-records-sealed-types-and-pattern-matching-make-missing-cases-a-compile-error-961e71001e08) | [`part-11-records-sealed-patterns`](part-11-records-sealed-patterns) | experiments, tests (Java 25 for `_`) |
| 12 | [One Blocking Call Can Stall Your Whole JVM: The Shared-Pool Trap](https://medium.com/@contactsogi/java-the-shared-pool-trap-how-parallel-streams-and-completablefuture-stall-your-whole-jvm-e1fe3f9aa722) | [`part-12-shared-pool-trap`](part-12-shared-pool-trap) | experiments, tests |
| 13 | [LinkedList's O(1) Insert Is 20 Times Slower Than ArrayList](https://medium.com/@contactsogi/arraylist-vs-linkedlist-why-the-o-1-insert-is-twenty-times-slower-47497e67cabd) | [`part-13-arraylist-vs-linkedlist`](part-13-arraylist-vs-linkedlist) | experiments, tests, JMH |
| 14 | [No Shell, No jcmd: Getting Dumps Out of a Locked-Down Kubernetes Pod](https://medium.com/@contactsogi/no-jcmd-in-the-pod-thread-and-heap-dumps-from-locked-down-kubernetes-containers-cf2fa3122c06) | [`part-14-kubernetes-dumps`](part-14-kubernetes-dumps) | app, tests, kind cluster check |
| 15 | [ThreadLocal Can Leak One User's Identity Into Another User's Request](https://medium.com/@contactsogi/threadlocals-hidden-security-bug-and-how-scoped-values-fix-it-d9ad929ec15e) | [`part-15-threadlocal-scoped-values`](part-15-threadlocal-scoped-values) | experiments, tests (Java 25 for Scoped Values) |
| 16 | [Five Java Equality Bugs That Pass Every Test](https://medium.com/@contactsogi/java-equality-traps-five-bugs-that-pass-every-test-908d6a5947d4) | [`part-16-equality-traps`](part-16-equality-traps) | experiments, tests |
| 17 | [Your Lock-Free Counter Is Slowing You Down: AtomicLong vs LongAdder, Measured](https://medium.com/@contactsogi/atomiclong-vs-longadder-vs-locks-a-contended-counter-measured-d22a960d21d6) | [`part-17-atomiclong-vs-longadder`](part-17-atomiclong-vs-longadder) | experiments, tests, JMH |
| 18 | [NoClassDefFoundError? The Class Is Probably There. Here's What's Really Wrong](https://medium.com/@contactsogi/noclassdeffounderror-vs-classnotfoundexception-what-each-one-is-really-telling-you-b8c4c49e068a) | [`part-18-noclassdeffounderror`](part-18-noclassdeffounderror) | experiments, tests, script |
| 19 | [Latency Is Up, CPU Is Flat: What Java Flight Recorder Shows That a CPU Profile Can't](https://medium.com/@contactsogi/java-flight-recorder-beyond-hot-methods-finding-the-time-your-cpu-profile-cant-see-d4820f1f30f6) | [`part-19-jfr-beyond-hot-methods`](part-19-jfr-beyond-hot-methods) | experiments, tests |
| 20 | [The Result That Can't Happen Happened 37 Times: Java's Memory Model Beyond volatile](https://medium.com/@contactsogi/the-java-memory-model-beyond-volatile-results-no-source-code-ordering-allows-2ed19e29e6da) | [`part-20-memory-model`](part-20-memory-model) | experiments, tests, jcstress |
| 21 | [What the JIT Actually Does to Your Java Code](https://medium.com/@contactsogi/what-the-jit-actually-does-to-your-java-code-47902b68a66a) | [`part-21-jit`](part-21-jit) | experiments, tests, JMH |

All 21 parts have a module.

## Running it

You need **JDK 21 or later** and **Maven 3.9+**.

```bash
git clone https://github.com/soundargit/java-internals-properly.git
cd java-internals-properly

mvn verify                      # build every module and run every test
```

Run one experiment:

```bash
mvn -q -pl part-16-equality-traps package -DskipTests
java -cp part-16-equality-traps/target/classes properly.part16.EqualityTraps
```

Run a module's JMH benchmarks:

```bash
mvn -q -pl part-17-atomiclong-vs-longadder package -DskipTests
java -jar part-17-atomiclong-vs-longadder/target/benchmarks.jar CounterBenchmark -t 4
```

Each module's README lists its experiments and the exact commands.

### Java 21 and Java 25

Everything compiles for Java 21. On a JDK 25 build, two modules add code through a profile that switches on automatically: Part 15 compiles its Scoped Values code (final in Java 25, JEP 506), and Part 11 compiles the version of its switch that uses the unnamed pattern `_` (Java 22). Several tests check behaviour that changed between versions and assert the right answer for the JDK they run on: pinning (Part 1), the two-CPU async pool (Part 12), `ZGenerational` (Part 7) and JFR's exception events (Part 19).

## Continuous integration

- **[build](.github/workflows/ci.yml):** `mvn verify` on Java 21 and 25 on every push, and every Monday. A JDK release that changes a behaviour an article describes breaks the build, which flags the article for an update. The newest JDK runs too, as an early warning that can't fail the build.
- **[litmus](.github/workflows/litmus.yml):** Part 20's Dekker test on an x86 runner and an arm64 runner, weekly and on demand, with the counts in the run summary. ARM allows more reordering than x86, and this shows it on real hardware. The jcstress job is marked experimental; see Part 20's README.
- **[containers](.github/workflows/containers.yml):** the parts that need real containers. It runs when those modules change, and every Monday:
  - Part 7: the JVM picks Serial in a 1 GB container and G1 in a 2 GB one.
  - Part 8: the kernel OOM-kills a container whose heap is healthy.
  - Part 14: a distroless pod on a kind cluster, where `kubectl exec jcmd` fails and `kubectl debug` with a JDK works.
- **[benchmarks](.github/workflows/benchmarks.yml):** runs a module's JMH benchmarks on demand and keeps the JSON results. Shared CI machines are noisy, so compare benchmarks within one run, not across runs.

## A note on the numbers

The articles' numbers come from hand-written harnesses on a 2-vCPU Linux machine with JDK 21. They're stated in each article and in each module's README. Your numbers will differ. What should hold is the *shape*: which option wins, roughly by how much, and when it stops winning. If you find a result that contradicts an article on a current JDK, please open an issue with your JDK version, CPU and output.

## Licence

[Apache License 2.0](LICENSE).
