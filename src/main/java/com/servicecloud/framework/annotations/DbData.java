package com.servicecloud.framework.annotations;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface DbData {
    String table() default "";    // Table name (falls back to method name if empty)
    String[] columns() default {}; // Optional default *
    String query() default "";    // Raw SQL query (overrides all other fields)
    String where() default "";    // Optional WHERE clause
    String groupBy() default "";  // Optional GROUP BY
    String orderBy() default "";  // Optional ORDER BY
}