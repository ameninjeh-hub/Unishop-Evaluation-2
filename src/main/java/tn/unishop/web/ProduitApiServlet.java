
package tn.unishop.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import tn.unishop.model.Produit;
import tn.unishop.service.ProduitService;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@WebServlet("/api/produits/*")
public class ProduitApiServlet extends HttpServlet {

    private final ProduitService produitService = new ProduitService();
    private final ObjectMapper objectMapper = new ObjectMapper();

    // GET : liste ou détail d'un produit
    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response)
            throws ServletException, IOException {

        configurerJson(response);

        try {
            String path = request.getPathInfo();

            // GET /api/produits
            if (path == null || path.equals("/")) {

                List<Produit> produits =
                        produitService.listerProduits();

                envoyerJson(response,
                        HttpServletResponse.SC_OK, produits);

            } else {
                // GET /api/produits/1
                int id = extraireId(path);

                Optional<Produit> produit =
                        produitService.trouverProduitParId(id);

                if (produit.isPresent()) {
                    envoyerJson(response,
                            HttpServletResponse.SC_OK,
                            produit.get());
                } else {
                    erreur(response,
                            HttpServletResponse.SC_NOT_FOUND,
                            "Produit introuvable.");
                }
            }

        } catch (NumberFormatException e) {
            erreur(response, HttpServletResponse.SC_BAD_REQUEST,
                    "Identifiant invalide.");

        } catch (SQLException e) {
            erreur(response,
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Erreur lors de la récupération des produits.");
        }
    }

    // POST : ajouter un produit
    @Override
    protected void doPost(HttpServletRequest request,
                          HttpServletResponse response)
            throws ServletException, IOException {

        configurerJson(response);

        try {
            Produit produit = objectMapper.readValue(
                    request.getInputStream(), Produit.class);

            String validation = validerProduit(produit);

            if (validation != null) {
                erreur(response,
                        HttpServletResponse.SC_BAD_REQUEST,
                        validation);
                return;
            }

            Produit nouveauProduit =
                    produitService.ajouterProduit(produit);

            envoyerJson(response,
                    HttpServletResponse.SC_CREATED,
                    nouveauProduit);

        } catch (IOException e) {
            erreur(response, HttpServletResponse.SC_BAD_REQUEST,
                    "Corps JSON invalide.");

        } catch (SQLException e) {
            erreur(response,
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Erreur lors de l'ajout du produit.");
        }
    }

    // PUT : modifier un produit
    @Override
    protected void doPut(HttpServletRequest request,
                         HttpServletResponse response)
            throws ServletException, IOException {

        configurerJson(response);

        try {
            int id = extraireId(request.getPathInfo());

            Optional<Produit> existant =
                    produitService.trouverProduitParId(id);

            if (existant.isEmpty()) {
                erreur(response,
                        HttpServletResponse.SC_NOT_FOUND,
                        "Produit introuvable.");
                return;
            }

            Produit produit = objectMapper.readValue(
                    request.getInputStream(), Produit.class);

            String validation = validerProduit(produit);

            if (validation != null) {
                erreur(response,
                        HttpServletResponse.SC_BAD_REQUEST,
                        validation);
                return;
            }

            produit.setId(id);

            boolean modifie =
                    produitService.modifierProduit(produit);

            if (modifie) {
                envoyerJson(response,
                        HttpServletResponse.SC_OK, produit);
            } else {
                erreur(response,
                        HttpServletResponse.SC_NOT_FOUND,
                        "Produit introuvable.");
            }

        } catch (NumberFormatException e) {
            erreur(response, HttpServletResponse.SC_BAD_REQUEST,
                    "Identifiant invalide.");

        } catch (IOException e) {
            erreur(response, HttpServletResponse.SC_BAD_REQUEST,
                    "Corps JSON invalide.");

        } catch (SQLException e) {
            erreur(response,
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Erreur lors de la modification du produit.");
        }
    }

    // DELETE : supprimer un produit
    @Override
    protected void doDelete(HttpServletRequest request,
                            HttpServletResponse response)
            throws ServletException, IOException {

        configurerJson(response);

        try {
            int id = extraireId(request.getPathInfo());

            boolean supprime =
                    produitService.supprimerProduit(id);

            if (supprime) {
                response.setStatus(
                        HttpServletResponse.SC_NO_CONTENT);
            } else {
                erreur(response,
                        HttpServletResponse.SC_NOT_FOUND,
                        "Produit introuvable.");
            }

        } catch (NumberFormatException e) {
            erreur(response, HttpServletResponse.SC_BAD_REQUEST,
                    "Identifiant invalide.");

        } catch (SQLException e) {
            erreur(response,
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Erreur lors de la suppression du produit.");
        }
    }

    // Configurer la réponse JSON
    private void configurerJson(HttpServletResponse response) {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
    }

    // Extraire l'identifiant depuis l'URL
    private int extraireId(String path) {

        if (path == null || !path.matches("/[0-9]+")) {
            throw new NumberFormatException();
        }

        return Integer.parseInt(path.substring(1));
    }

    // Valider les données du produit
    private String validerProduit(Produit produit) {

        if (produit == null) {
            return "Données du produit obligatoires.";
        }

        if (produit.getNom() == null ||
                produit.getNom().isBlank()) {
            return "Le nom est obligatoire.";
        }

        if (produit.getNom().length() > 120) {
            return "Le nom ne doit pas dépasser 120 caractères.";
        }

        if (produit.getCategorie() == null ||
                produit.getCategorie().isBlank()) {
            return "La catégorie est obligatoire.";
        }

        if (produit.getCategorie().length() > 80) {
            return "La catégorie ne doit pas dépasser 80 caractères.";
        }

        if (produit.getPrix() == null ||
                produit.getPrix().compareTo(BigDecimal.ZERO) < 0) {
            return "Le prix doit être positif ou égal à zéro.";
        }

        if (produit.getPrix().scale() > 2 ||
                produit.getPrix().precision() > 10) {
            return "Le prix doit respecter le format DECIMAL(10,2).";
        }

        if (produit.getStock() < 0) {
            return "Le stock doit être positif ou égal à zéro.";
        }

        return null;
    }

    // Envoyer une réponse JSON
    private void envoyerJson(HttpServletResponse response,
                             int status,
                             Object donnees) throws IOException {

        response.setStatus(status);
        objectMapper.writeValue(
                response.getOutputStream(), donnees);
    }

    // Envoyer un message d'erreur JSON
    private void erreur(HttpServletResponse response,
                        int status,
                        String message) throws IOException {

        envoyerJson(response, status,
                Map.of("erreur", message));
    }
}
