package com.webstore.security;

/** @PreAuthorize expressions for the role levels, kept in one place. */
public final class Authorities {

    public static final String ADMIN = "hasRole('ADMIN')";
    public static final String ADMIN_OR_ADVANCED = "hasAnyRole('ADMIN','ADVANCED_USER')";
    public static final String STAFF = "hasAnyRole('ADMIN','ADVANCED_USER','SIMPLE_USER')";
    public static final String CUSTOMER = "hasRole('CUSTOMER')";

    private Authorities() {
    }
}
