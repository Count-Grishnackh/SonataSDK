package wtf.agentorange.sonata.sdk.runtime;

class ResultConverter {
    static boolean toBoolean(final Object result) {
        return switch (result) {
            case Boolean b -> b;
            case Number n -> n.intValue() != 0;
            case null, default -> false;
        };
    }
    
    static char toChar(final Object result) {
        return switch (result) {
            case Character c -> c;
            case Number n -> (char) n.intValue();
            case null, default -> (char) 0;
        };
    }
    
    static int toInt(final Object result) {
        return ((Number) result).intValue();
    }
    
    static long toLong(final Object result) {
        return ((Number) result).longValue();
    }
    
    static float toFloat(final Object result) {
        return ((Number) result).floatValue();
    }
    
    static double toDouble(final Object result) {
        return ((Number) result).doubleValue();
    }
}