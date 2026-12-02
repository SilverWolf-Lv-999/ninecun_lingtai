package net.seraphina.ninecun_lingtai.utility.jvm.ann;

public @interface ToClass {
    Class<?>[] value() default Object.class;

    String[] target() default "";
}
