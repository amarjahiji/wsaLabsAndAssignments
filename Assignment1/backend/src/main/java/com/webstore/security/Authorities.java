package com.webstore.security;

/** @PreAuthorize expressions for the two roles, kept in one place. */
public final class Authorities {

    public static final String ADMIN = "hasRole('ADMIN')";
    public static final String CUSTOMER = "hasRole('CUSTOMER')";

    private Authorities() {
    }
}
