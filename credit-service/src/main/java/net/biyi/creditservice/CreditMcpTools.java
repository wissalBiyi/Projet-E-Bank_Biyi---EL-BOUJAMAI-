package net.biyi.creditservice;

import lombok.RequiredArgsConstructor;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.util.List;

/** Réservés au bot (rôle BOT), qui transmet le chatId reçu de Telegram. */
@Component @RequiredArgsConstructor
public class CreditMcpTools {
    private final CreditService credits;
    private final TelegramLinkService links;

    public record Summary(String reference, BigDecimal amount, int durationMonths, String status, String reason) {
        static Summary of(CreditRequest r) {
            return new Summary(r.getReference(), r.getAmount(), r.getDurationMonths(), r.getStatus(), r.getReason());
        }
    }

    @McpTool(description = "Associer un chat Telegram à un client E-Bank avec un code à usage unique")
    public String linkTelegramAccount(@McpToolParam(description = "chatId Telegram") long chatId,
                                      @McpToolParam(description = "code généré dans Angular") String code) {
        links.link(chatId, code);
        return "Compte associé";
    }

    @McpTool(description = "Déposer une demande de crédit confirmée par le client")
    public Summary submitCreditRequest(@McpToolParam(description = "chatId Telegram") long chatId,
                                       @McpToolParam(description = "montant") double amount,
                                       @McpToolParam(description = "durée en mois") int durationMonths,
                                       @McpToolParam(description = "identifiant de confirmation") String requestId) {
        TelegramLink link = links.require(chatId);
        return Summary.of(credits.submit(link.getCustomerId(), link.getCustomerName(),
                BigDecimal.valueOf(amount), durationMonths, "TELEGRAM", requestId));
    }

    @McpTool(description = "Consulter le statut de ses propres demandes de crédit")
    public List<Summary> myCreditRequests(@McpToolParam(description = "chatId Telegram") long chatId) {
        return credits.mine(links.require(chatId).getCustomerId()).stream().limit(5).map(Summary::of).toList();
    }
}
