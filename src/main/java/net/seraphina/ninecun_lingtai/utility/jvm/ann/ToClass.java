package net.seraphina.ninecun_lingtai.utility.jvm.ann;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface ToClass {
    Class<?>[] value() default Object.class;

    String[] target() default "";

    Typer ty();
}
