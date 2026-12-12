# Part 16: Java equality traps

Code for **[Five Java Equality Bugs That Pass Every Test](https://medium.com/@contactsogi/java-equality-traps-five-bugs-that-pass-every-test-908d6a5947d4)**.

## Build

```bash
mvn -q -pl part-16-equality-traps package -DskipTests
```

## Experiments

```bash
java -cp part-16-equality-traps/target/classes properly.part16.EqualityTraps
java -cp part-16-equality-traps/target/classes properly.part16.BoxCache
java -XX:AutoBoxCacheMax=1000 -cp part-16-equality-traps/target/classes properly.part16.BoxCache
```

Expected output:

```
1. Integer 127 == 127: true,  128 == 128: false,  128.equals(128): true
2. Map<Long,..>.get(1) [int]: null,  get(1L): alice,  Long.valueOf(1).equals(1): false
3. 1.0 equals 1.00: false,  compareTo: 0,  HashSet size: 2,  TreeSet size: 1,  stripTrailingZeros equal: true
4. new BigDecimal(0.1) = 0.1000000000000000055511151231257827021181583404541015625
   BigDecimal.valueOf(0.1) = 0.1,  new BigDecimal("0.1") = 0.1
   0.1 + 0.2 == 0.3: false  (0.1 + 0.2 = 0.30000000000000004)
5. after save: contains(o): false,  remove(o): false,  size still: 1
6. NaN == NaN: false,  Double.valueOf(NaN).equals(NaN): true,  0.0 == -0.0: true,  Double.valueOf(0.0).equals(-0.0): false

128 == 128: false
128 == 128: true      (with -XX:AutoBoxCacheMax=1000)
```

## The broken and fixed classes

| Class | Trap | Role |
|---|---|---|
| `AllFieldsOrder` | 5 | equals and hashCode over all fields, as Lombok's `@Data` generates: broken after save |
| `BusinessKeyOrder` | 5 | equality on an immutable business key: the fix |
| `UserId` | 2 | a typed ID record, so `map.get(intId)` can't compile |

## Tests

`EqualityTrapsTest` has one test per trap. Each asserts the surprising behaviour, then the fix. `trap1TheCacheBoundaryIsAJvmFlag` starts a second JVM with `-XX:AutoBoxCacheMax=1000` to show that the result of `128 == 128` depends on a flag.
