
package tn.unishop.dao;

import tn.unishop.model.Produit;
import tn.unishop.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ProduitDAO {

    private static final String SELECT =
            "SELECT id, nom, description, prix, categorie, stock FROM Produit";

    // Lister tous les produits
    public List<Produit> lister() throws SQLException {

        List<Produit> produits = new ArrayList<>();

        String sql = SELECT + " ORDER BY nom";

        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                produits.add(map(rs));
            }
        }

        return produits;
    }

    // Rechercher par nom ou catégorie
    public List<Produit> rechercher(String terme)
            throws SQLException {

        List<Produit> produits = new ArrayList<>();

        if (terme == null) {
            terme = "";
        }

        String sql = SELECT
                + " WHERE nom LIKE ? OR categorie LIKE ? ORDER BY nom";

        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            String pattern = "%" + terme.trim() + "%";

            ps.setString(1, pattern);
            ps.setString(2, pattern);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    produits.add(map(rs));
                }
            }
        }

        return produits;
    }

    // Trouver un produit par ID
    public Optional<Produit> trouverParId(int id)
            throws SQLException {

        String sql = SELECT + " WHERE id = ?";

        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setInt(1, id);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return Optional.of(map(rs));
                }

                return Optional.empty();
            }
        }
    }

    // Ajouter un produit
    public Produit ajouter(Produit produit)
            throws SQLException {

        String sql = "INSERT INTO Produit "
                + "(nom, description, prix, categorie, stock) "
                + "VALUES (?, ?, ?, ?, ?)";

        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, produit.getNom());
            ps.setString(2, produit.getDescription());
            ps.setBigDecimal(3, produit.getPrix());
            ps.setString(4, produit.getCategorie());
            ps.setInt(5, produit.getStock());

            int lignes = ps.executeUpdate();

            if (lignes == 0) {
                throw new SQLException("L'ajout du produit a échoué.");
            }

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    produit.setId(keys.getInt(1));
                } else {
                    throw new SQLException(
                            "Impossible de récupérer l'identifiant du produit.");
                }
            }
        }

        return produit;
    }

    // Modifier un produit
    public boolean modifier(Produit produit)
            throws SQLException {

        String sql = "UPDATE Produit SET nom = ?, description = ?, "
                + "prix = ?, categorie = ?, stock = ? WHERE id = ?";

        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setString(1, produit.getNom());
            ps.setString(2, produit.getDescription());
            ps.setBigDecimal(3, produit.getPrix());
            ps.setString(4, produit.getCategorie());
            ps.setInt(5, produit.getStock());
            ps.setInt(6, produit.getId());

            return ps.executeUpdate() > 0;
        }
    }

    // Supprimer un produit
    public boolean supprimer(int id)
            throws SQLException {

        String sql = "DELETE FROM Produit WHERE id = ?";

        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setInt(1, id);

            return ps.executeUpdate() > 0;
        }
    }

    // Convertir une ligne SQL en objet Produit
    private Produit map(ResultSet rs)
            throws SQLException {

        return new Produit(
                rs.getInt("id"),
                rs.getString("nom"),
                rs.getString("description"),
                rs.getBigDecimal("prix"),
                rs.getString("categorie"),
                rs.getInt("stock")
        );
    }
}
