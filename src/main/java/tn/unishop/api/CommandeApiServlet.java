
package tn.unishop.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import tn.unishop.model.CommandeDTO;
import tn.unishop.service.CommandeService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@WebServlet("/api/commandes/*")
public class CommandeApiServlet extends HttpServlet {

    private final ObjectMapper mapper = new ObjectMapper();
    private final CommandeService commandeService = new CommandeService();

    /**
     * GET /api/commandes
     * GET /api/commandes/{id}
     */
    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        String pathInfo = request.getPathInfo();

        try {
            // Consulter toutes les commandes
            if (pathInfo == null || pathInfo.equals("/")) {

                List<CommandeDTO> commandes =
                        commandeService.listerCommandes();

                response.setStatus(HttpServletResponse.SC_OK);
                mapper.writeValue(response.getWriter(), commandes);
                return;
            }

            // Consulter une commande par ID
            int id = Integer.parseInt(pathInfo.substring(1));

            Optional<CommandeDTO> commande =
                    commandeService.trouverCommandeParId(id);

            if (commande.isPresent()) {
                response.setStatus(HttpServletResponse.SC_OK);
                mapper.writeValue(response.getWriter(), commande.get());
            } else {
                envoyerErreur(response, HttpServletResponse.SC_NOT_FOUND,
                        "Commande introuvable.");
            }

        } catch (NumberFormatException e) {
            envoyerErreur(response, HttpServletResponse.SC_BAD_REQUEST,
                    "Identifiant de commande invalide.");

        } catch (IllegalArgumentException e) {
            envoyerErreur(response, HttpServletResponse.SC_BAD_REQUEST,
                    e.getMessage());

        } catch (SQLException e) {
            log("Erreur lors de la consultation des commandes", e);
            envoyerErreur(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Erreur lors de la consultation des commandes.");
        }
    }

    /**
     * POST /api/commandes
     * Enregistrer une nouvelle commande.
     */
    @Override
    protected void doPost(HttpServletRequest request,
                          HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        try {
            Map<String, Object> donnees = mapper.readValue(
                    request.getInputStream(),
                    mapper.getTypeFactory().constructMapType(
                            Map.class, String.class, Object.class
                    )
            );

            String nom = (String) donnees.get("nom");
            String email = (String) donnees.get("email");

            int produitId = ((Number) donnees.get("produitId")).intValue();
            int quantite = ((Number) donnees.get("quantite")).intValue();

            int commandeId = commandeService.enregistrerCommande(
                    nom, email, produitId, quantite
            );

            response.setStatus(HttpServletResponse.SC_CREATED);

            mapper.writeValue(response.getWriter(), Map.of(
                    "message", "Commande enregistrée avec succès.",
                    "commandeId", commandeId
            ));

        } catch (IllegalArgumentException e) {
            envoyerErreur(response, HttpServletResponse.SC_BAD_REQUEST,
                    e.getMessage());

        } catch (ClassCastException | NullPointerException e) {
            envoyerErreur(response, HttpServletResponse.SC_BAD_REQUEST,
                    "Données manquantes ou invalides.");

        } catch (SQLException e) {
            log("Erreur lors de l'enregistrement de la commande", e);
            envoyerErreur(response, HttpServletResponse.SC_BAD_REQUEST,
                    e.getMessage());
        }
    }

    /**
     * Méthode commune pour envoyer les erreurs JSON.
     */
    private void envoyerErreur(HttpServletResponse response,
                               int statut,
                               String message) throws IOException {

        response.setStatus(statut);

        mapper.writeValue(response.getWriter(), Map.of(
                "erreur", message
        ));
    }
}
