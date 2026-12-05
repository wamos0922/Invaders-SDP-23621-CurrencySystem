package engine;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

/** GOG-194: use the real save API, in an isolated working directory. */
final class ProfileDeletionRegressionTest {
    @TempDir Path temp;

    @ParameterizedTest
    @ValueSource(strings = {"isolation", "last", "checkpointOnly", "stale", "invalidData", "active"})
    void deleteProfileSafely(String scenario) throws Exception {
        // -jar JUnit may use a separate classloader; explicitly include both class directories.
        String cp = location(ProfileDeletionRegressionTest.class) + File.pathSeparator
                + location(StorySaveManager.class) + File.pathSeparator
                + location(org.junit.jupiter.api.Assertions.class) + File.pathSeparator
                + Path.of("res").toAbsolutePath();
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        Path log = temp.resolve("child.log");
        Process child = new ProcessBuilder(java, "-Djava.awt.headless=true", "-cp", cp,
                ProfileDeletionRegressionTest.class.getName(), scenario)
                .directory(temp.toFile()).redirectErrorStream(true).redirectOutput(log.toFile()).start();
        try {
            assertTrue(child.waitFor(20, TimeUnit.SECONDS), "Profile deletion process timed out");
            assertEquals(0, child.exitValue(), Files.readString(log));
        } finally {
            if (child.isAlive()) {
                child.destroyForcibly();
                child.waitFor(5, TimeUnit.SECONDS);
            }
        }
    }

    private static String location(Class<?> type) throws Exception {
        return Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toString();
    }

    // Use reflection so the RED tests compile on main before delete(Slot) exists.
    private static void delete(StorySaveManager.Slot slot) throws Exception {
        Method method;
        try {
            method = StorySaveManager.class.getMethod("delete", StorySaveManager.Slot.class);
        } catch (NoSuchMethodException ex) {
            throw new AssertionError("Profile deletion is not implemented", ex);
        }
        try {
            method.invoke(null, slot);
        } catch (InvocationTargetException ex) {
            if (ex.getCause() instanceof Exception) throw (Exception) ex.getCause();
            throw ex;
        }
    }

    private static Path checkpoint(StorySaveManager.Slot slot) {
        return Path.of("saves", "story", slot.id + ".properties");
    }

    private static Path data(StorySaveManager.Slot slot) {
        return Path.of("saves", "profiles", slot.id);
    }

    private static void populate(StorySaveManager.Slot slot) throws IOException {
        Files.createDirectories(data(slot).resolve("nested"));
        for (String name : List.of("coins", "diamonds", "equipment", "audio-settings", "scores"))
            Files.writeString(data(slot).resolve(name), slot.id + name);
        Files.writeString(data(slot).resolve("nested/progress"), slot.id);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void verifyRemoved(StorySaveManager.Slot slot) throws IOException {
        check(!Files.exists(checkpoint(slot)), "Checkpoint remains");
        check(!Files.exists(data(slot)), "Profile data remains");
        check(StorySaveManager.list().stream().noneMatch(s -> s.id.equals(slot.id)),
                "Deleted profile still appears in a fresh list");
        Path root = data(slot).getParent();
        if (Files.exists(root)) try (var entries = Files.list(root)) {
            check(entries.noneMatch(p -> p.getFileName().toString().startsWith(".deleted-")),
                    "Deletion left staged data behind");
        }
    }

    private static void expectRejected(StorySaveManager.Slot slot) throws Exception {
        try {
            delete(slot);
            throw new AssertionError("Expected deletion to be rejected");
        } catch (IOException expected) {
            // Failure must leave unrelated and existing data intact.
        }
    }

    public static void main(String[] args) throws Exception {
        StorySaveManager.Slot first = StorySaveManager.create("Same name");
        switch (args[0]) {
            case "isolation": {
                StorySaveManager.Slot second = StorySaveManager.create("Same name");
                populate(first);
                populate(second);
                byte[] otherCheckpoint = Files.readAllBytes(checkpoint(second));
                delete(first);
                verifyRemoved(first);
                check(java.util.Arrays.equals(otherCheckpoint, Files.readAllBytes(checkpoint(second))),
                        "Other checkpoint changed");
                check(StorySaveManager.list().size() == 1 && StorySaveManager.list().get(0).id.equals(second.id),
                        "Wrong profile removed");
                for (String name : List.of("coins", "diamonds", "equipment", "audio-settings", "scores"))
                    check(Files.readString(data(second).resolve(name)).equals(second.id + name),
                            "Other profile data changed: " + name);
                check(Files.readString(data(second).resolve("nested/progress")).equals(second.id),
                        "Other nested data changed");
                break;
            }
            case "last": {
                populate(first);
                delete(first);
                verifyRemoved(first);
                check(StorySaveManager.list().isEmpty(), "Expected no remaining profiles");
                StorySaveManager.Slot fresh = StorySaveManager.create("New player");
                check(StorySaveManager.list().get(0).id.equals(fresh.id) && fresh.level == 1,
                        "Cannot create a new profile after deleting the last one");
                break;
            }
            case "checkpointOnly":
                delete(first);
                verifyRemoved(first);
                break;
            case "stale":
                populate(first);
                Files.delete(checkpoint(first));
                expectRejected(first);
                check(Files.readString(data(first).resolve("coins")).equals(first.id + "coins"),
                        "Stale selection deleted profile data");
                break;
            case "invalidData":
                Files.createDirectories(data(first).getParent());
                Files.writeString(data(first), "not a directory");
                expectRejected(first);
                check(Files.isRegularFile(checkpoint(first)), "Checkpoint lost on invalid data");
                check(Files.readString(data(first)).equals("not a directory"), "Invalid path overwritten");
                break;
            case "active":
                ProfileSession.activate(first);
                try {
                    populate(first);
                    expectRejected(first);
                    check(Files.isRegularFile(checkpoint(first)), "Active checkpoint deleted");
                    check(Files.exists(data(first).resolve("equipment")), "Active data deleted");
                } finally {
                    ProfileSession.resetForShutdown();
                }
                break;
            default: throw new AssertionError("Unknown scenario: " + args[0]);
        }
        System.out.println("Passed: " + args[0]);
    }
}
