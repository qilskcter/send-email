package com.example.sendemail.data;

import java.util.HashMap;
import java.util.Map;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

public class DBUtil {
    private static volatile EntityManagerFactory emf;

    private static EntityManagerFactory buildEmFactory() {
        Map<String, String> props = new HashMap<>();
        String dbUrl = System.getenv("DB_URL");
        String dbUser = System.getenv("DB_USER");
        String dbPassword = System.getenv("DB_PASSWORD");

        if (dbUrl != null && !dbUrl.isBlank()) {
            props.put("jakarta.persistence.jdbc.url", dbUrl);
        }
        if (dbUser != null && !dbUser.isBlank()) {
            props.put("jakarta.persistence.jdbc.user", dbUser);
        }
        if (dbPassword != null) {
            props.put("jakarta.persistence.jdbc.password", dbPassword);
        }
        return Persistence.createEntityManagerFactory("emailListPU", props);
    }

    public static EntityManagerFactory getEmFactory() {
        if (emf == null) {
            synchronized (DBUtil.class) {
                if (emf == null) {
                    emf = buildEmFactory();
                }
            }
        }
        return emf;
    }
}