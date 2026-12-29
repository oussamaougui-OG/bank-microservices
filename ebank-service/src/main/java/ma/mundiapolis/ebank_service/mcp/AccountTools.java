package ma.mundiapolis.ebank_service.mcp;

import lombok.RequiredArgsConstructor;
import ma.mundiapolis.ebank_service.dtos.BankAccountRequestDTO;
import ma.mundiapolis.ebank_service.dtos.BankAccountResponseDTO;
import ma.mundiapolis.ebank_service.enums.AccountType;
import ma.mundiapolis.ebank_service.services.BankAccountService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Fonctionnalites de l'ebank-service exposees comme outils MCP.
 */
@Component
@RequiredArgsConstructor
public class AccountTools {
    private final BankAccountService service;

    @Tool(description = "Liste tous les comptes bancaires avec leur client")
    public List<BankAccountResponseDTO> listAccounts() {
        return service.findAll();
    }

    @Tool(description = "Retourne un compte bancaire a partir de son identifiant (UUID)")
    public BankAccountResponseDTO getAccount(@ToolParam(description = "Identifiant du compte") String accountId) {
        return service.findById(accountId);
    }

    @Tool(description = "Liste les comptes bancaires d'un client donne")
    public List<BankAccountResponseDTO> getAccountsByCustomer(
            @ToolParam(description = "Identifiant du client") Long customerId) {
        return service.findByCustomerId(customerId);
    }

    @Tool(description = "Ouvre un nouveau compte bancaire pour un client")
    public BankAccountResponseDTO createAccount(
            @ToolParam(description = "Solde initial") double balance,
            @ToolParam(description = "Devise, par exemple MAD") String currency,
            @ToolParam(description = "Type de compte : CURRENT_ACCOUNT ou SAVING_ACCOUNT") AccountType type,
            @ToolParam(description = "Identifiant du client proprietaire") Long customerId) {
        return service.save(new BankAccountRequestDTO(balance, currency, type, customerId));
    }
}
