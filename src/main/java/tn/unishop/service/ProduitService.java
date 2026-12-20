
package tn.unishop.service;

import tn.unishop.dao.ProduitDAO;
import tn.unishop.model.Produit;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class ProduitService {

    private final ProduitDAO produitDAO;

    // Constructeur par défaut
    public ProduitService() {
        this.produitDAO = new ProduitDAO();
    }

    // Injection du DAO par constructeur
    public ProduitService(ProduitDAO produitDAO) {
        if (produitDAO == null) {
            throw new IllegalArgumentException(
                    "Le ProduitDAO ne peut pas être null."
            );
        }

        this.produitDAO = produitDAO;
    }

    // Récupérer la liste de tous les produits
    public List<Produit> listerProduits() throws SQLException {
        return produitDAO.lister();
    }

    // Rechercher des produits
    public List<Produit> rechercherProduits(String terme)
            throws SQLException {

        if (terme == null || terme.isBlank()) {
            return produitDAO.lister();
        }

        return produitDAO.rechercher(terme.trim());
    }

    // Récupérer un produit par son identifiant
    public Optional<Produit> trouverProduitParId(int id)
            throws SQLException {

        if (id <= 0) {
            throw new IllegalArgumentException(
                    "L'identifiant doit être positif."
            );
        }

        return produitDAO.trouverParId(id);
    }

    // Ajouter un produit
    public Produit ajouterProduit(Produit produit)
            throws SQLException {

        verifierProduit(produit);

        return produitDAO.ajouter(produit);
    }

    // Modifier un produit
    public boolean modifierProduit(Produit produit)
            throws SQLException {

        verifierProduit(produit);

        if (produit.getId() <= 0) {
            throw new IllegalArgumentException(
                    "L'identifiant du produit est invalide."
            );
        }

        return produitDAO.modifier(produit);
    }

    // Supprimer un produit
    public boolean supprimerProduit(int id)
            throws SQLException {

        if (id <= 0) {
            throw new IllegalArgumentException(
                    "L'identifiant doit être positif."
            );
        }

        return produitDAO.supprimer(id);
    }

    // Vérifier les données du produit
    private void verifierProduit(Produit produit) {

        if (produit == null) {
            throw new IllegalArgumentException(
                    "Le produit est obligatoire."
            );
        }

        if (produit.getNom() == null ||
                produit.getNom().isBlank()) {
            throw new IllegalArgumentException(
                    "Le nom du produit est obligatoire."
            );
        }

        if (produit.getCategorie() == null ||
                produit.getCategorie().isBlank()) {
            throw new IllegalArgumentException(
                    "La catégorie est obligatoire."
            );
        }

        if (produit.getPrix() == null ||
                produit.getPrix().signum() < 0) {
            throw new IllegalArgumentException(
                    "Le prix doit être positif ou égal à zéro."
            );
        }

        if (produit.getStock() < 0) {
            throw new IllegalArgumentException(
                    "Le stock doit être positif ou égal à zéro."
            );
        }
    }
}
