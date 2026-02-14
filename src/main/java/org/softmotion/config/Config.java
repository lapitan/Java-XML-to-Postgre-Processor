package org.softmotion.config;

public class Config {

    // Ссылка на XML
    public static final String XML_URL = getEnv("XML_URL", "https://expro.ru/bitrix/catalog_export/export_Sai.xml");

    // Параметры БД
    public static final String DB_URL = getEnv("DB_URL", "jdbc:postgresql://localhost:5432/expro_db");
    public static final String DB_USER = getEnv("DB_USER", "user");
    public static final String DB_PASS = getEnv("DB_PASS", "password");

    private static String getEnv(String key, String defaultValue) {
        String value = System.getenv(key);
        return (value != null && !value.isBlank()) ? value : defaultValue;
    }
}