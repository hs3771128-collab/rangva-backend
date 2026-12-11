package com.ecommerce.project.model;

/**
 * Platform roles, highest authority first.
 *
 * ROLE_SUPER_ADMIN is the single platform owner role. It is intentionally
 * ADDED to the existing admin account (whose id, orders and history are
 * preserved) instead of creating a second account. ROLE_ADMIN stays on that
 * account for backwards compatibility, so nothing that already checks for
 * ROLE_ADMIN breaks.
 */
public enum AppRole {
    ROLE_SUPER_ADMIN,
    ROLE_ADMIN,
    ROLE_SELLER,
    ROLE_USER
}
