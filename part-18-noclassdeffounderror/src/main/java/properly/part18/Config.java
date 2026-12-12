package properly.part18;

/**
 * Cause 2 from Part 18: a static initialiser that fails when APP_PORT is unset or not a
 * number. The first use throws ExceptionInInitializerError; every later use throws
 * NoClassDefFoundError: Could not initialize class.
 */
public class Config {

    static final int PORT = Integer.parseInt(System.getenv().getOrDefault("APP_PORT", "eighty"));

    static int port() {
        return PORT;
    }
}
