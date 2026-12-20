
package tn.unishop.util;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public final class DBUtil {

    private static final Properties PROPERTIES = new Properties();

    // Chargement de la configuration
    static {
        try (InputStream input =
                     DBUtil.class.getClassLoader()
                             .getResourceAsStream("db.properties")) {

            if (input == null) {
                throw new IllegalStateException(
                        "Fichier db.properties introuvable dans le classpath."
                );
            }

            PROPERTIES.load(input);

            Class.forName("com.mysql.cj.jdbc.Driver");

        } catch (IOException | ClassNotFoundException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    // Empêcher l'instanciation
    private DBUtil() {
    }

    // Établir une connexion à MySQL
    public static Connection getConnection() throws SQLException {

        String url = required("db.url");
        String user = required("db.user");
        String password = PROPERTIES.getProperty("db.password", "");

        return DriverManager.getConnection(
                url.trim(),
                user.trim(),
                password
        );
    }

    // Vérifier les propriétés obligatoires
    private static String required(String key) {

        String value = PROPERTIES.getProperty(key);

        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Propriété manquante : " + key
            );
        }

        return value.trim();
    }

    // Vérifier la disponibilité de la connexion
    public static boolean testerConnexion() {

        try (Connection connection = getConnection()) {
            return connection.isValid(5);

        } catch (SQLException e) {
            System.err.println(
                    "Erreur de connexion MySQL : " + e.getMessage()
            );

            return false;
        }
    }
}
