package local.example.pipeline;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.UUID;
import java.util.stream.Stream;

final class AtomicDirectoryPublisher {
    private AtomicDirectoryPublisher() {}

    static void publish(Path staged, Path output) throws IOException {
        Path backup = output.resolveSibling(
            ".backup-" + output.getFileName() + "-" + UUID.randomUUID());
        boolean oldOutputBackedUp = false;
        try {
            if (Files.exists(output)) {
                move(output, backup);
                oldOutputBackedUp = true;
            }
            move(staged, output);
        } catch (IOException | RuntimeException failure) {
            try {
                if (Files.exists(output)) {
                    move(output, staged);
                }
                if (oldOutputBackedUp && Files.exists(backup)) {
                    move(backup, output);
                }
            } catch (IOException rollbackFailure) {
                failure.addSuppressed(rollbackFailure);
            }
            throw failure;
        }
        deleteRecursively(backup);
    }

    static void deleteRecursively(Path path) throws IOException {
        if (!Files.exists(path)) {
            return;
        }
        try (Stream<Path> paths = Files.walk(path)) {
            for (Path item : paths.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(item);
            }
        }
    }

    private static void move(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException unsupported) {
            Files.move(source, target);
        }
    }
}
