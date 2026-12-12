# Part 10: high CPU in a JVM

Code for **[Your JVM Is at 100% CPU. Find the Guilty Method in Four Steps](https://medium.com/@contactsogi/high-cpu-in-a-jvm-find-the-hot-method-in-four-steps-5b93843f776f)**.

## Build

```bash
mvn -q -pl part-10-high-cpu package -DskipTests
```

## Experiments

`RunawayRegex` starts a thread named `report-builder` that burns a CPU on a regex that backtracks catastrophically. Practise the four steps on it:

```bash
java -cp part-10-high-cpu/target/classes properly.part10.RunawayRegex &
bash part-10-high-cpu/scripts/find-hot-thread.sh $!        # steps 1 and 2: top -H, then jcmd Thread.print
java -cp part-10-high-cpu/target/classes properly.part10.HotThreads   # the same from inside the JVM
java -cp part-10-high-cpu/target/classes properly.part10.HotMethods   # step 3: JFR execution samples
```

On JDK 21 the script printed:

```
hottest thread: tid=4366 at 99.9% CPU
"report-builder" #18 [4366] daemon prio=5 os_prio=0 cpu=3413.26ms elapsed=3.50s tid=0x00007f31f464ada0 nid=4366 runnable
   java.lang.Thread.State: RUNNABLE
	at java.util.regex.IntHashSet.contains(java.base@21.0.13.0.3/IntHashSet.java:51)
```

`nid=4366` matches top's thread id directly: since JDK 18 the nid is decimal (the script converts to hex for 17 and older). `HotMethods` put 75% of the execution samples in `java.util.regex.IntHashSet.contains`.

## Tests

`HighCpuTest`:

- Per-thread CPU time ranks `report-builder` first, with the regex engine in its stack.
- JFR's execution samples land mostly in `java.util.regex`.
- The thread dump's nid is decimal.
