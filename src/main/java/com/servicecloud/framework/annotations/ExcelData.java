package com.servicecloud.framework.annotations;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface ExcelData {
    String file();                // Filename in src/test/resources
    String sheet() default "";    // Sheet name (optional, defaults to first sheet)
    String[] columns() default {}; // Optional column filter (e.g., {"username", "password"})
}