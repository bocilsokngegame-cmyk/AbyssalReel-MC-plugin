package com.abyssalreel.database;

import java.util.Locale;

/**
 * Supported persistence engines for AbyssalReel.
 */
public enum DatabaseType {
    SQLITE,
    MYSQL;

    public static DatabaseType fromString(String value) {
        if (value == null) {
            return SQLITE;
        }
        return switch (value.trim().toUpperCase(Locale.ROOT)) {
            case "MYSQL", "MARIADB" -> MYSQL;
            default -> SQLITE;
        };
    }
}
