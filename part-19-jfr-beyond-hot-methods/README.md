# Part 19: JFR beyond hot methods

Code for **[Latency Is Up, CPU Is Flat: What Java Flight Recorder Shows That a CPU Profile Can't](https://medium.com/@contactsogi/java-flight-recorder-beyond-hot-methods-finding-the-time-your-cpu-profile-cant-see-d4820f1f30f6)**.

## Build

```bash
mvn -q -pl part-19-jfr-beyond-hot-methods package -DskipTests
```

## Experiments

```bash
java -XX:StartFlightRecording=filename=shop.jfr -cp part-19-jfr-beyond-hot-methods/target/classes properly.part19.Shop
jfr view contention-by-site shop.jfr
jfr view hot-methods shop.jfr
jfr view exception-by-site shop.jfr
jfr view com.acme.Checkout shop.jfr

java -cp part-19-jfr-beyond-hot-methods/target/classes properly.part19.Watch
```

`Shop` is the article's app: it waits on a lock, allocates, throws on every request and records a custom event, while the CPU stays flat. `Watch` streams its own events:

```
blocked 45 ms on java.lang.Object
GC G1New took 5 ms
GC G1Full took 11 ms
```

## Changed in JDK 25: exception events

The article says `jdk.JavaExceptionThrow` is off in both settings files. That's true up to JDK 24. From JDK 25 (JDK-8351594) it's **on by default, rate-limited to 100 events a second** (300 with `profile`). So on JDK 25 `jfr view exception-by-site` does locate exceptions with the default settings, as a sample. Turn the limit off with `jdk.JavaExceptionThrow#throttle=off` when you need every throw.

## Tests

`JfrDefaultsTest` reads the JDK's own settings files and records real work:

- **Sampling and thresholds:** every 20 ms (default) and 10 ms (profile); lock waits recorded over 20 ms and 10 ms; allocation samples at 150/s and 300/s.
- **Exception events by version:** off before JDK 25, throttled from 25, and a default recording locates exceptions only on 25+.
- **Every throw:** with exceptions enabled and the throttle off, every throw is recorded.
- **Short lock waits:** 5 ms waits aren't recorded with the defaults; 60 ms waits are.
- **Custom and streamed events:** the custom event keeps its fields, and a `RecordingStream` delivers the app's own lock waits.
