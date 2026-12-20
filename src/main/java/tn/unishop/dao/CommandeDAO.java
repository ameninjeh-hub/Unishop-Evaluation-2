
package tn.unishop.dao;

import tn.unishop.util.DBUtil;
import tn.unishop.model.CommandeDTO;
import tn.unishop.model.LigneCommandeDTO;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class CommandeDAO {

    /**
     * Enregistre un client, une commande et une ligne de commande,
     * puis décrémente le stock dans une transaction.
     */
    public int enregistrer(String nom, String email, int produitId, int quantite)
            throws SQLException {

        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Le nom du client est obligatoire.");
        }

        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("L'email du client est obligatoire.");
        }

        if (produitId <= 0) {
            throw new IllegalArgumentException("Identifiant produit invalide.");
        }

        if (quantite < 1) {
            throw new IllegalArgumentException(
                    "La quantité doit être supérieure à zéro."
            );
        }

        try (Connection c = DBUtil.getConnection()) {

            c.setAutoCommit(false);

            try {
                BigDecimal prix;

                // 1. Vérifier le produit et verrouiller sa ligne
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT prix, stock FROM Produit WHERE id = ? FOR UPDATE")) {

                    ps.setInt(1, produitId);

                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Produit introuvable.");
                        }

                        prix = rs.getBigDecimal("prix");

                        if (rs.getInt("stock") < quantite) {
                            throw new SQLException(
                                    "Stock insuffisant pour la quantité demandée."
                            );
                        }
                    }
                }

                // 2. Enregistrer le client
                int clientId;

                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO Client(nom, email) VALUES (?, ?)",
                        Statement.RETURN_GENERATED_KEYS)) {

                    ps.setString(1, nom.trim());
                    ps.setString(2, email.trim());
                    ps.executeUpdate();

                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("ID client non généré.");
                        }

                        clientId = keys.getInt(1);
                    }
                }

                // 3. Calculer le montant total
                BigDecimal total = prix.multiply(
                        BigDecimal.valueOf(quantite)
                );

                // 4. Enregistrer la commande
                int commandeId;

                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO Commande(client_id, montant_total) VALUES (?, ?)",
                        Statement.RETURN_GENERATED_KEYS)) {

                    ps.setInt(1, clientId);
                    ps.setBigDecimal(2, total);
                    ps.executeUpdate();

                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("ID commande non généré.");
                        }

                        commandeId = keys.getInt(1);
                    }
                }

                // 5. Enregistrer la ligne de commande
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO LigneCommande" +
                                "(commande_id, produit_id, quantite, prix_unitaire) " +
                                "VALUES (?, ?, ?, ?)")) {

                    ps.setInt(1, commandeId);
                    ps.setInt(2, produitId);
                    ps.setInt(3, quantite);
                    ps.setBigDecimal(4, prix);
                    ps.executeUpdate();
                }

                // 6. Décrémenter le stock
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE Produit SET stock = stock - ? " +
                                "WHERE id = ? AND stock >= ?")) {

                    ps.setInt(1, quantite);
                    ps.setInt(2, produitId);
                    ps.setInt(3, quantite);

                    if (ps.executeUpdate() != 1) {
                        throw new SQLException(
                                "Le stock a changé. Veuillez réessayer."
                        );
                    }
                }

                // 7. Valider la transaction
                c.commit();

                return commandeId;

            } catch (SQLException | RuntimeException e) {

                try {
                    c.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }

                throw e;

            } finally {
                try {
                    c.setAutoCommit(true);
                } catch (SQLException ignored) {
                    // La connexion sera fermée automatiquement.
                }
            }
        }
    }

    /**
     * Retourne toutes les commandes avec les informations
     * du client et les lignes de commande.
     */
    public List<CommandeDTO> listerToutes() throws SQLException {

        String sql = """
            SELECT c.id, c.client_id, cl.nom AS nom_client,
                   cl.email AS email_client, c.date_commande,
                   c.statut, c.montant_total,
                   lc.produit_id, p.nom AS nom_produit,
                   lc.quantite, lc.prix_unitaire
            FROM Commande c
            JOIN Client cl ON c.client_id = cl.id
            LEFT JOIN LigneCommande lc ON c.id = lc.commande_id
            LEFT JOIN Produit p ON lc.produit_id = p.id
            ORDER BY c.date_commande DESC
            """;

        return chargerCommandes(sql, null);
    }

    /**
     * Retourne une commande précise à partir de son identifiant.
     */
    public Optional<CommandeDTO> trouverParId(int id) throws SQLException {

        if (id <= 0) {
            throw new IllegalArgumentException(
                    "Identifiant de commande invalide."
            );
        }

        String sql = """
            SELECT c.id, c.client_id, cl.nom AS nom_client,
                   cl.email AS email_client, c.date_commande,
                   c.statut, c.montant_total,
                   lc.produit_id, p.nom AS nom_produit,
                   lc.quantite, lc.prix_unitaire
            FROM Commande c
            JOIN Client cl ON c.client_id = cl.id
            LEFT JOIN LigneCommande lc ON c.id = lc.commande_id
            LEFT JOIN Produit p ON lc.produit_id = p.id
            WHERE c.id = ?
            """;

        List<CommandeDTO> resultats = chargerCommandes(sql, id);

        if (resultats.isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(resultats.get(0));
    }

    /**
     * Méthode interne pour construire les objets CommandeDTO.
     */
    private List<CommandeDTO> chargerCommandes(String sql, Integer id)
            throws SQLException {

        Map<Integer, CommandeDTO> commandes = new LinkedHashMap<>();

        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            if (id != null) {
                ps.setInt(1, id);
            }

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    int commandeId = rs.getInt("id");

                    CommandeDTO commande = commandes.get(commandeId);

                    // Créer la commande si elle n'existe pas encore
                    if (commande == null) {

                        commande = new CommandeDTO();

                        commande.setId(commandeId);
                        commande.setClientId(rs.getInt("client_id"));
                        commande.setNomClient(rs.getString("nom_client"));
                        commande.setEmailClient(rs.getString("email_client"));
                        commande.setDateCommande(
                                rs.getTimestamp("date_commande")
                        );
                        commande.setStatut(rs.getString("statut"));
                        commande.setMontantTotal(
                                rs.getBigDecimal("montant_total")
                        );

                        commandes.put(commandeId, commande);
                    }

                    // Ajouter les lignes de commande
                    int produitId = rs.getInt("produit_id");

                    if (!rs.wasNull()) {

                        LigneCommandeDTO ligne = new LigneCommandeDTO(
                                produitId,
                                rs.getString("nom_produit"),
                                rs.getInt("quantite"),
                                rs.getBigDecimal("prix_unitaire")
                        );

                        commande.getLignes().add(ligne);
                    }
                }
            }
        }

        return new ArrayList<>(commandes.values());
    }
}
