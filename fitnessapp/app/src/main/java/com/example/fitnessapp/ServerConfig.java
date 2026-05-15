package com.example.fitnessapp;

public final class ServerConfig {
    public static final String SERVER_HOST = "10.0.2.2";
    public static final int SERVER_PORT = 8080;
    public static final String BASE_URL = "http://" + SERVER_HOST + ":" + SERVER_PORT + "/";

    private ServerConfig() {
    }

    public static String normalizeMediaUrl(String originalUrl) {
        if (originalUrl == null || originalUrl.trim().isEmpty()) {
            return "";
        }

        String normalizedUrl = originalUrl.trim();
        normalizedUrl = normalizedUrl.replace("http://localhost:8080/", BASE_URL);
        normalizedUrl = normalizedUrl.replace("http://127.0.0.1:8080/", BASE_URL);
        normalizedUrl = normalizedUrl.replace("http://10.0.2.2:8080/", BASE_URL);

        if (normalizedUrl.startsWith("/")) {
            return BASE_URL + normalizedUrl.substring(1);
        }

        return normalizedUrl;
    }
}
