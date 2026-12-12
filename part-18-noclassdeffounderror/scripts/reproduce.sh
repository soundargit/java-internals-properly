#!/usr/bin/env bash
# Part 18, from the command line: the same causes as FiveCauses.java, with real jars and
# the diagnostic commands from the article's copy-paste kit.
#
#   bash part-18-noclassdeffounderror/scripts/reproduce.sh
#
# Needs a JDK (javac, jar, java, javap) on the PATH. Works in a temporary folder.
set -u

work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
cd "$work"
sep=":"; case "$(uname -s)" in MINGW*|MSYS*|CYGWIN*) sep=";" ;; esac
heading() { printf '\n== %s\n' "$1"; }

mkdir -p src/lib src/app src/v1/lib src/v2/lib src/pricing
cat > src/lib/Helper.java <<'EOF'
package lib; public class Helper { public static String hi() { return "hi"; } }
EOF
cat > src/app/Main.java <<'EOF'
package app; public class Main { public static void main(String[] a) { System.out.println("starting"); System.out.println(lib.Helper.hi()); } }
EOF
cat > src/v1/lib/Pricing.java <<'EOF'
package lib; public class Pricing { public static String version() { return "1.0"; } public static long price(String sku) { return 100; } }
EOF
cat > src/v2/lib/Pricing.java <<'EOF'
package lib; public class Pricing { public static String version() { return "2.0"; } public static long price(String sku, String currency) { return 120; } }
EOF
cat > src/pricing/App.java <<'EOF'
public class App { public static void main(String[] a) { System.out.println("Pricing " + lib.Pricing.version()); System.out.println(lib.Pricing.price("A1")); } }
EOF

heading "Cause 1: compile against lib, run without it"
javac -d lib-classes src/lib/Helper.java
javac -d app -cp lib-classes src/app/Main.java
java -cp app app.Main 2>&1 | grep -v '^Picked up'

heading "Cause 3: two versions of one library, two classpath orders"
javac -d v1 src/v1/lib/Pricing.java && jar cf pricing-1.0.jar -C v1 .
javac -d v2 src/v2/lib/Pricing.java && jar cf pricing-2.0.jar -C v2 .
mkdir -p pricing-app && javac -d pricing-app -cp pricing-1.0.jar src/pricing/App.java
echo '$ java -cp app:pricing-1.0.jar:pricing-2.0.jar App'
java -cp "pricing-app${sep}pricing-1.0.jar${sep}pricing-2.0.jar" App 2>&1 | grep -v '^Picked up'
echo '$ java -cp app:pricing-2.0.jar:pricing-1.0.jar App'
java -cp "pricing-app${sep}pricing-2.0.jar${sep}pricing-1.0.jar" App 2>&1 | grep -v '^Picked up' | head -3
echo '$ java -Xlog:class+load=info ... | grep lib.Pricing'
java -Xlog:class+load=info -cp "pricing-app${sep}pricing-2.0.jar${sep}pricing-1.0.jar" App 2>/dev/null | grep 'lib.Pricing '

heading "Cause 4: a class file one version newer than this JVM"
runtime_major=$(javap -v pricing-app/App.class | awk '/major version/ {print $3}')
echo "this JDK writes class file major version $runtime_major"
# Bytes 6-7 of a class file hold the major version; write runtime_major + 1.
printf "$(printf '\\%03o' $(( runtime_major + 1 )))" | dd of=pricing-app/App.class bs=1 seek=7 conv=notrunc 2>/dev/null
java -cp "pricing-app${sep}pricing-1.0.jar" App 2>&1 | grep -v '^Picked up' | head -3

heading "The diagnostic commands"
echo '$ jar tf pricing-2.0.jar | grep Pricing'
jar tf pricing-2.0.jar | grep Pricing
echo '$ javap -v v1/lib/Pricing.class | grep major'
javap -v v1/lib/Pricing.class | grep major
