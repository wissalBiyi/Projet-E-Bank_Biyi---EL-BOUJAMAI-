
package net.biyi.creditservice.mcp;

import lombok.RequiredArgsConstructor;
import net.biyi.creditservice.entities.CreditRequest;
import net.biyi.creditservice.services.CreditService;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
@RequiredArgsConstructor
public class CreditMcpTools {

    private final CreditService service;

    @McpTool(description = "Soumet une demande de crédit pour le client associé à ce compte Telegram, uniquement après sa confirmation explicite.")
    public CreditRequest submitCreditRequest(
            @McpToolParam(description = "Identifiant du compte Telegram") Long chatId,
            @McpToolParam(description = "Montant du crédit") BigDecimal amount,
            @McpToolParam(description = "Durée en mois") int durationMonths) {

        return service.submitFromTelegram(
                chatId, amount, durationMonths
        );
    }

    @McpTool(description = "Liste les demandes de crédit du client associé à ce compte Telegram.")
    public List<CreditRequest> getMyCreditRequests(
            @McpToolParam(description = "Identifiant du compte Telegram") Long chatId) {

        return service.mineFromTelegram(chatId);
    }
}
