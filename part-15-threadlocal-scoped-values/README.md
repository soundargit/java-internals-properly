# Part 15: ThreadLocal leaks and Scoped Values

Code for **[ThreadLocal Can Leak One User's Identity Into Another User's Request](https://medium.com/@contactsogi/threadlocals-hidden-security-bug-and-how-scoped-values-fix-it-d9ad929ec15e)**.

The claim: a `ThreadLocal` that isn't removed outlives the request because the pooled thread outlives the request. `InheritableThreadLocal` is worse in a pool. A `ScopedValue` (final in Java 25, JEP 506) ends when the call returns, so there's nothing to forget.

## Build

```bash
mvn -q -pl part-15-threadlocal-scoped-values package -DskipTests
```

On JDK 25 or later, the `java25` profile switches on by itself. It compiles the module for Java 25 and adds `src/main/java25` and `src/test/java25`. On JDK 21 those folders are skipped.

## Experiments

| Class | Java | What it shows |
|---|---|---|
| `ThreadLocalLeak` | 21+ | An anonymous request sees the previous user; `remove()` in `finally` fixes it |
| `InheritableTrap` | 21+ | A pool thread keeps the first request's trace ID forever |
| `ScopedUser` | 25+ | The same two requests with a `ScopedValue`: the anonymous one sees nothing |

```bash
java -cp part-15-threadlocal-scoped-values/target/classes properly.part15.ThreadLocalLeak
java -cp part-15-threadlocal-scoped-values/target/classes properly.part15.InheritableTrap
java -cp part-15-threadlocal-scoped-values/target/classes properly.part15.ScopedUser      # JDK 25+ build
```

Expected output:

```
Without remove():
  request(auth=alice) sees user=alice on http-worker-1
  request(auth=null) sees user=alice on http-worker-1
With remove() in finally:
  request(auth=alice) sees user=alice on http-worker-1
  request(auth=null) sees user=null on http-worker-1

request trace-A -> async task logged trace-A
request trace-B -> async task logged trace-A
request trace-C -> async task logged trace-A

request(auth=alice) sees user=alice
request(auth=null) sees user=<unbound>
get() outside a binding: NoSuchElementException
```

These results are deterministic: a one-thread pool always reuses its thread.

## Tests

- `ThreadLocalTest` (Java 21+): the leak, the `finally` fix, and the `InheritableThreadLocal` freeze.
- `ScopedValueTest` (Java 25+): the anonymous request sees no user, `get()` outside a binding throws, and a nested re-binding is undone when the inner call returns.

Structured concurrency isn't here: it's still a preview API before JDK 28.
