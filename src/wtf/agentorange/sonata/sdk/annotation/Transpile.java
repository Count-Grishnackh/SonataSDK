package wtf.agentorange.sonata.sdk.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.CLASS)
public @interface Transpile {
    VMProtectMode VMProtectMode() default VMProtectMode.NONE;
    boolean mangleName() default false;
    enum VMProtectMode {
        MUTATION,
        VIRTUALIZATION,
        ULTRA, NONE;
    }
}