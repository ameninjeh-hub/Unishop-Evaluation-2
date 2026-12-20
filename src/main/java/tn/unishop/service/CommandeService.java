
package tn.unishop.service;

import tn.unishop.dao.CommandeDAO;
import tn.unishop.model.CommandeDTO;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class CommandeService {

    private final CommandeDAO commandeDAO;

    // Constructeur
    public CommandeService() {
        this.commandeDAO = new CommandeDAO();
    }

    // Enregistrer une commande
    public int enregistrerCommande(
            String nom,
            String email,
            int produitId,
            int quantite) throws SQLException {

        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException(
                    "Le nom du client est obligatoire."
            );
        }

        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException(
                    "L'email du client est obligatoire."
            );
        }

        if (produitId <= 0) {
            throw new IllegalArgumentException(
                    "Identifiant du produit invalide."
            );
        }

        if (quantite <= 0) {
            throw new IllegalArgumentException(
                    "La quantité doit être supérieure à zéro."
            );
        }

        return commandeDAO.enregistrer(
                nom.trim(),
                email.trim(),
                produitId,
                quantite
        );
    }

    // Consulter toutes les commandes
    public List<CommandeDTO> listerCommandes() throws SQLException {
        return commandeDAO.listerToutes();
    }

    // Consulter une commande par son ID
    public Optional<CommandeDTO> trouverCommandeParId(int id)
            throws SQLException {

        if (id <= 0) {
            throw new IllegalArgumentException(
                    "Identifiant de commande invalide."
            );
        }

        return commandeDAO.trouverParId(id);
    }
}
