package com.bithome.test;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** Charge le jeu de donnees testdata/jeu_de_donnees.csv (separateur ;). */
public final class TestData {

    private static final Map<String, String> DATA = new HashMap<>();

    static {
        try (InputStream in = TestData.class.getClassLoader()
                .getResourceAsStream("testdata/jeu_de_donnees.csv");
             BufferedReader reader = new BufferedReader(
                     new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            boolean header = true;
            while ((line = reader.readLine()) != null) {
                if (header) { header = false; continue; }
                if (line.isBlank()) continue;
                String[] cols = line.split(";", -1);
                DATA.put(cols[0].trim(), cols[1].trim());
            }
        } catch (Exception e) {
            throw new IllegalStateException("Impossible de lire jeu_de_donnees.csv", e);
        }
    }

    private TestData() { }

    public static String get(String key) {
        String value = DATA.get(key);
        if (value == null) {
            throw new IllegalArgumentException("Cle absente du jeu de donnees : " + key);
        }
        return value;
    }
}
