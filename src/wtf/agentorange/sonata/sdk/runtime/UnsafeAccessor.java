package wtf.agentorange.sonata.sdk.runtime;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

public final class UnsafeAccessor {
    private final Object unsafeInstance;
    private final MethodHandle getLong;
    private final MethodHandle putLong;
    private final int objectArrayBase;
    private final int objectArrayScale;

    private UnsafeAccessor(
        final Object unsafeInstance,
        final MethodHandle getLong,
        final MethodHandle putLong,
        final int objectArrayBase,
        final int objectArrayScale
    ) {
        this.unsafeInstance = unsafeInstance;
        this.getLong = getLong;
        this.putLong = putLong;
        this.objectArrayBase = objectArrayBase;
        this.objectArrayScale = objectArrayScale;
    }
    
    static UnsafeAccessor create() throws Throwable {
        final var unsafeClass = Class.forName("sun.misc.Unsafe");
        final var lookup = MethodHandles.privateLookupIn(unsafeClass, MethodHandles.lookup());
        
        final var unsafeInstance = lookup
            .findStaticGetter(unsafeClass, "theUnsafe", unsafeClass)
            .invoke();
        
        final var arrayIndexScale = lookup
            .findVirtual(unsafeClass, "arrayIndexScale", MethodType.methodType(int.class, Class.class));
        final var arrayBaseOffset = lookup
            .findVirtual(unsafeClass, "arrayBaseOffset", MethodType.methodType(int.class, Class.class));
        
        final var objectArrayScale = (int) arrayIndexScale.invoke(unsafeInstance, Object[].class);
        final var objectArrayBase = (int) arrayBaseOffset.invoke(unsafeInstance, Object[].class);
        
        final var getLong = lookup
            .findVirtual(unsafeClass, "getLong", MethodType.methodType(long.class, Object.class, long.class));
        final var putLong = lookup
            .findVirtual(unsafeClass, "putLong", MethodType.methodType(void.class, Object.class, long.class, long.class));
        
        return new UnsafeAccessor(unsafeInstance, getLong, putLong, objectArrayBase, objectArrayScale);
    }
    
    Object handleToObject(final long handle) {
        if (objectArrayScale == 4) {
            throw new UnsupportedOperationException("Compressed OOPs are enabled. Run with -XX:-UseCompressedOops");
        }
        
        try {
            final var array = new Object[1];
            putLong.invoke(unsafeInstance, array, (long) objectArrayBase, handle);
            return array[0];
        } catch (Throwable t) {
            throw new RuntimeException("Failed to convert handle to object", t);
        }
    }
    
    long getObjectAddress(final Object obj) {
        if (objectArrayScale == 4) {
            throw new UnsupportedOperationException("Compressed OOPs are enabled. Run with -XX:-UseCompressedOops");
        }
        
        try {
            final var array = new Object[]{obj};
            return (long) getLong.invoke(unsafeInstance, array, (long) objectArrayBase);
        } catch (Throwable t) {
            throw new RuntimeException("Failed to get object address", t);
        }
    }
}
