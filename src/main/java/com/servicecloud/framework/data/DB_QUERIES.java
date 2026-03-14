package com.servicecloud.framework.data;

public enum DB_QUERIES {
    /** Login creds by environment; use format("uat") to bind env. */
    LOGIN_CREDENTIALS("SELECT username, password FROM users WHERE environment='%s'");

    private final String sql;

    DB_QUERIES(String sql) {
        this.sql = sql;
    }

    /** Returns the raw SQL template (may include %s placeholders). */
    public String getSql() {
        return sql;
    }

    /** Returns the SQL with String.format applied to fill placeholders. */
    public String withParams(Object... args) {
        return String.format(sql, args);
    }
}
