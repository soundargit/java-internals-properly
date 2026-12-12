# Part 18: NoClassDefFoundError and ClassNotFoundException

Code for **[NoClassDefFoundError? The Class Is Probably There. Here's What's Really Wrong](https://medium.com/@contactsogi/noclassdeffounderror-vs-classnotfoundexception-what-each-one-is-really-telling-you-b8c4c49e068a)**.

The claim: `ClassNotFoundException` is a failed lookup by name; `NoClassDefFoundError` is a broken link the compiler already checked, with five different causes.

## Build

```bash
mvn -q -pl part-18-noclassdeffounderror package -DskipTests
```

## Experiments

`FiveCauses` rebuilds every error in one JVM. It compiles small programs at run time, packs them into jars, and loads them through class loaders it controls, so it needs a JDK, not a JRE. Leave `APP_PORT` unset.

```bash
java -cp part-18-noclassdeffounderror/target/classes properly.part18.FiveCauses
```

The shell script does the same from the command line, with real jars and the diagnostic commands from the article's copy-paste kit (`-Xlog:class+load`, `jar tf`, `javap`):

```bash
bash part-18-noclassdeffounderror/scripts/reproduce.sh
```

Output from `FiveCauses` on JDK 21:

```
== ClassNotFoundException: a lookup by name
java.lang.ClassNotFoundException: com.mysql.cj.jdbc.Driver

== Cause 1: the class really is missing at runtime
    starting
java.lang.NoClassDefFoundError: lib/Helper
Caused by: java.lang.ClassNotFoundException: lib.Helper

== Cause 2: "Could not initialize class" (the class is there)
call 1: java.lang.ExceptionInInitializerError
    cause: java.lang.NumberFormatException: For input string: "eighty"
call 2: java.lang.NoClassDefFoundError: Could not initialize class properly.part18.Config
    cause: java.lang.ExceptionInInitializerError: Exception java.lang.NumberFormatException: For input string: "eighty" [in thread "main"]
call 3: (the same as call 2)

== Cause 3: the class is there, but it's the wrong version
-cp app:pricing-1.0.jar:pricing-2.0.jar
    Pricing 1.0
    100
-cp app:pricing-2.0.jar:pricing-1.0.jar
    Pricing 2.0
    java.lang.NoSuchMethodError: 'long lib.Pricing.price(java.lang.String)'
    lib.Pricing came from file:/tmp/part18-.../pricing-2.0.jar

== Cause 4: compiled for a newer Java than you run
java.lang.UnsupportedClassVersionError: App has been compiled by a more recent version of the Java Runtime
(class file version 66.0), this version of the Java Runtime only recognizes class file versions up to 65.0

== Cause 5: same name, different class loader
same name: true, same class: false
java.lang.ClassCastException: class lib.Pricing cannot be cast to class lib.Pricing
(lib.Pricing is in unnamed module of loader 'plugin-a' @...; lib.Pricing is in unnamed module of loader 'plugin-b' @...)
```

On JDK 25 the version numbers in Cause 4 are 70 and 69. Cause 4 doesn't need a newer JDK: it rewrites the class file's version bytes to one above the running JVM's.

## Tests

`FiveCausesTest` checks each cause: the exception types, the `Caused by` chain, the exact messages, that a missing jar fails on first use rather than at startup, and that the class-loader cast error names both loaders. The Cause 2 test also checks the JDK 18+ behaviour (JDK-8048190) where every later `NoClassDefFoundError` carries the original failure as its cause.

`ClassLab` is the small toolkit the experiments use. It compiles source strings, builds jars, creates named class loaders and runs `main` while capturing its output. It's reusable if you want to try your own class-loading puzzles.
