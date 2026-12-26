package net.biyi.ebankbot.telegram;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Recueille montant et durée, récapitule et n'appelle le MCP qu'après « OUI ». */
@Component
public class CreditConversation {
    private record Draft(Double amount, Integer months, String requestId, Instant updated) {}

    private final Map<Long, Draft> drafts = new ConcurrentHashMap<>();
    private final CreditMcpClient mcp;
    private final ObjectMapper json = new ObjectMapper();

    public CreditConversation(CreditMcpClient mcp) {
        this.mcp = mcp;
    }

    /** Retourne null si le message ne concerne pas le crédit. */
    public String handle(long chatId, String text) {
        Draft draft = drafts.get(chatId);
        if (draft != null && draft.updated().isBefore(Instant.now().minusSeconds(600))) {
            drafts.remove(chatId);
            draft = null;
        }
        try {
            if (text.startsWith("/link ")) {
                drafts.remove(chatId);
                return mcp.call("linkTelegramAccount", Map.of("chatId", chatId, "code", text.substring(6).trim()));
            }
            if (text.equals("/statut")) return status(chatId);
            if (text.equals("/annuler") && draft != null) return cancel(chatId);
            if (text.equals("/credit")) {
                drafts.put(chatId, new Draft(null, null, null, Instant.now()));
                return "Quel montant souhaitez-vous ? (/annuler pour abandonner)";
            }
            if (draft == null) return null;

            if (draft.amount() == null) {
                double amount = Double.parseDouble(text.replace(" ", "").replace(',', '.'));
                drafts.put(chatId, new Draft(amount, null, null, Instant.now()));
                return "Sur combien de mois ?";
            }
            if (draft.months() == null) {
                int months = Integer.parseInt(text.trim());
                drafts.put(chatId, new Draft(draft.amount(), months, UUID.randomUUID().toString(), Instant.now()));
                return String.format("Récapitulatif : %.2f sur %d mois. Confirmer ? (OUI / NON)", draft.amount(), months);
            }
            if (text.equalsIgnoreCase("NON")) return cancel(chatId);
            if (!text.equalsIgnoreCase("OUI")) return "Répondez OUI pour confirmer ou NON pour annuler.";

            String result = mcp.call("submitCreditRequest", Map.of("chatId", chatId, "amount", draft.amount(),
                    "durationMonths", draft.months(), "requestId", draft.requestId()));
            drafts.remove(chatId);
            return "Demande enregistrée, référence : " + json.readTree(result).path("reference").asText();
        } catch (NumberFormatException e) {
            return "Veuillez saisir un nombre valide.";
        } catch (CreditMcpClient.ToolException e) {
            drafts.remove(chatId);
            return "Impossible : " + e.getMessage() + ". Recommencez avec /credit.";
        } catch (Exception e) {
            e.printStackTrace();
            return "Le service de crédit est indisponible. Réessayez plus tard (répondez OUI de nouveau si vous confirmiez).";
        }
    }

    private String cancel(long chatId) {
        drafts.remove(chatId);
        return "Abandonné. Aucune demande n'a été créée.";
    }

    private String status(long chatId) throws Exception {
        String result = mcp.call("myCreditRequests", Map.of("chatId", chatId));
        StringBuilder out = new StringBuilder();
        JsonNode list = json.readTree(result);
        for (JsonNode r : list) {
            out.append(r.path("reference").asText()).append(" : ").append(r.path("status").asText()).append('\n');
        }
        return out.isEmpty() ? "Aucune demande." : out.toString();
    }
}
