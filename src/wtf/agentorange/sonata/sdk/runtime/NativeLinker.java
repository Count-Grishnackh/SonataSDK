package wtf.agentorange.sonata.sdk.runtime;

import java.lang.foreign.*;
import java.lang.invoke.MethodHandle;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Optional;
import java.util.function.Supplier;

public final class NativeLinker {
    private static volatile State state;
    private static final Object INIT_LOCK = new Object();

    private record State(
            SymbolLookup symbolLookup,
            UnsafeAccessor unsafeAccessor,
            Linker linker,
            Arena arena,
            Path libraryPath
    ) {
    }

    public static void initialize() throws Throwable {
        if (state == null) {
            synchronized (INIT_LOCK) {
                if (state == null) {
                    state = createState();
                }
            }
        }
    }

    private static State createState() throws Throwable {
        final var arena = Arena.ofShared();
        final var unsafeAccessor = UnsafeAccessor.create();
        final var libraryPath = LibraryLoader.extractAndLoad(arena);
        final var symbolLookup = SymbolLookup.libraryLookup(libraryPath, arena);
        initializeNativeLibrary(symbolLookup, Linker.nativeLinker());
        return new State(symbolLookup, unsafeAccessor, Linker.nativeLinker(), arena, libraryPath);
    }

    private static void initializeNativeLibrary(final SymbolLookup lookup, final Linker linker) throws Throwable {
        lookup.find("initialize")
                .map(symbol -> linker.downcallHandle(symbol, FunctionDescriptor.ofVoid()))
                .ifPresent(handle -> {
                    try {
                        handle.invokeExact();
                    } catch (Throwable t) {
                        throw new RuntimeException("Failed to initialize native library", t);
                    }
                });
    }

    private static void ensureInitialized() {
        if (state == null) {
            try {
                initialize();
            } catch (Throwable t) {
                throw new RuntimeException("Failed to initialize NativeLinker", t);
            }
        }
    }

    public static Object handleToObject(final long handle) throws Throwable {
        return Optional.of(handle)
                .filter(h -> h != 0)
                .map(h -> withInitialization(() -> state.unsafeAccessor.handleToObject(h)))
                .orElse(null);
    }

    public static long getObjectAddress(final Object obj) throws Throwable {
        return Optional.ofNullable(obj)
                .map(o -> withInitialization(() -> state.unsafeAccessor.getObjectAddress(o)))
                .orElse(0L);
    }

    public static void invokeVoid(final String functionName, final FunctionDescriptor desc, final Object... args) throws Throwable {
        ensureInitialized();
        createDowncallHandle(functionName, desc).invokeWithArguments(args);
    }

    public static boolean invokeBoolean(final String functionName, final FunctionDescriptor desc, final Object... args) throws Throwable {
        ensureInitialized();
        return ResultConverter.toBoolean(createDowncallHandle(functionName, desc).invokeWithArguments(args));
    }

    public static char invokeChar(final String functionName, final FunctionDescriptor desc, final Object... args) throws Throwable {
        ensureInitialized();
        return ResultConverter.toChar(createDowncallHandle(functionName, desc).invokeWithArguments(args));
    }

    public static int invokeInt(final String functionName, final FunctionDescriptor desc, final Object... args) throws Throwable {
        ensureInitialized();
        return ResultConverter.toInt(createDowncallHandle(functionName, desc).invokeWithArguments(args));
    }

    public static long invokeLong(final String functionName, final FunctionDescriptor desc, final Object... args) throws Throwable {
        ensureInitialized();
        return ResultConverter.toLong(createDowncallHandle(functionName, desc).invokeWithArguments(args));
    }

    public static float invokeFloat(final String functionName, final FunctionDescriptor desc, final Object... args) throws Throwable {
        ensureInitialized();
        return ResultConverter.toFloat(createDowncallHandle(functionName, desc).invokeWithArguments(args));
    }

    public static double invokeDouble(final String functionName, final FunctionDescriptor desc, final Object... args) throws Throwable {
        ensureInitialized();
        return ResultConverter.toDouble(createDowncallHandle(functionName, desc).invokeWithArguments(args));
    }

    public static MemorySegment allocateString(final String str) {
        ensureInitialized();
        return state.arena.allocateFrom(str, StandardCharsets.UTF_8);
    }

    private static MethodHandle createDowncallHandle(final String functionName, final FunctionDescriptor desc) {
        return state.linker.downcallHandle(state.symbolLookup.findOrThrow(functionName), desc);
    }

    private static <T> T withInitialization(final Supplier<T> supplier) {
        ensureInitialized();
        return supplier.get();
    }
}