package com.BumerakStore.Backend;

import java.net.URI;
import java.util.Map;

final class RenderDatabase {
    private RenderDatabase() {}

    static Map<String, String> properties(String appUrl, String migrationUrl) {
        if (appUrl == null && migrationUrl == null) return Map.of();
        URI app = parse(appUrl, "DATABASE_URL");
        URI migration = parse(migrationUrl, "FLYWAY_DATABASE_URL");
        String[] user = app.getUserInfo().split(":", 2);
        String[] owner = migration.getUserInfo().split(":", 2);
        if (!app.getHost().equalsIgnoreCase(migration.getHost())
                || port(app) != port(migration) || !app.getPath().equals(migration.getPath())
                || user[0].equals(owner[0])) {
            throw new IllegalArgumentException("Usa la misma base PostgreSQL y dos usuarios distintos");
        }
        return Map.of("DB_HOST", app.getHost(), "DB_PORT", Integer.toString(port(app)),
                "DB_NAME", app.getPath().substring(1), "DB_USERNAME", user[0],
                "DB_PASSWORD", user[1], "FLYWAY_USERNAME", owner[0], "FLYWAY_PASSWORD", owner[1]);
    }

    private static int port(URI uri) {
        return uri.getPort() == -1 ? 5432 : uri.getPort();
    }

    private static URI parse(String value, String key) {
        // Do not propagate URI syntax errors, which contain the credentials.
        IllegalArgumentException invalid = new IllegalArgumentException("Revisa " + key);
        if (value == null) throw invalid;
        URI uri;
        try {
            uri = URI.create(value);
        } catch (IllegalArgumentException ex) {
            throw invalid;
        }
        if (!("postgresql".equals(uri.getScheme()) || "postgres".equals(uri.getScheme()))
                || uri.getHost() == null || uri.getHost().contains(":")
                || port(uri) < 1 || port(uri) > 65535
                || !uri.getRawPath().matches("/[A-Za-z0-9_-]+")
                || uri.getRawFragment() != null || uri.getRawQuery() != null
                || uri.getUserInfo() == null || !uri.getRawUserInfo().contains(":")
                || uri.getUserInfo().chars().anyMatch(Character::isISOControl)) throw invalid;
        String[] parts = uri.getUserInfo().split(":", 2);
        if (!parts[0].matches("[A-Za-z0-9_-]+") || parts[1].isBlank()) throw invalid;
        return uri;
    }
}
