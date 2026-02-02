package wtf.agentorange.sonata.sdk.runtime;

import java.io.IOException;
import java.lang.foreign.Arena;
import java.lang.foreign.SymbolLookup;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Optional;

class LibraryLoader {
    private static final String NATIVE_PATH = "/j2cc/";
    private static final String NATIVE_NAME = "natives.bin";

    static Path extractAndLoad(final Arena arena) throws IOException {
        return Optional.ofNullable(LibraryLoader.class.getResourceAsStream(NATIVE_PATH + NATIVE_NAME))
            .map(LibraryLoader::extractToTemp)
            .map(path -> loadLibrary(path, arena))
            .orElseThrow(() -> new IOException("Native library not found: " + NATIVE_PATH + NATIVE_NAME));
    }

    private static Path extractToTemp(final java.io.InputStream stream) {
        try {
            final var tempDir = Files.createTempDirectory("j2cc_natives");
            final var dllPath = tempDir.resolve("j2cc_native.dll");
            tempDir.toFile().deleteOnExit();
            Files.copy(stream, dllPath, StandardCopyOption.REPLACE_EXISTING);
            dllPath.toFile().deleteOnExit();
            return dllPath;
        } catch (IOException e) {
            throw new RuntimeException("Failed to extract native library", e);
        }
    }

    private static Path loadLibrary(final Path path, final Arena arena) {
        try {
            SymbolLookup.libraryLookup(path, arena);
            return path;
        } catch (Exception e) {
            System.load(path.toAbsolutePath().toString());
            return path;
        }
    }
}