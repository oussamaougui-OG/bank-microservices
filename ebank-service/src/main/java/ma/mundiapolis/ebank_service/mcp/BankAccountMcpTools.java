package ma.mundiapolis.ebank_service.mcp;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import ma.mundiapolis.ebank_service.dtos.*;
import ma.mundiapolis.ebank_service.enums.AccountType;
import ma.mundiapolis.ebank_service.services.BankAccountService;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

/** Expose BankAccountService sous forme d'outils MCP. */
@Component
@RequiredArgsConstructor
public class BankAccountMcpTools {
    private final BankAccountService bankAccountService;
    private final Validator validator;

    @McpTool(name = "getAllAccounts", description = "Retourne tous les comptes bancaires avec leur titulaire")
    public List<BankAccountResponseDTO> getAllAccounts() {
        return bankAccountService.findAll();
    }

    @McpTool(name = "getAccountById", description = "Retourne un compte bancaire a partir de son identifiant")
    public BankAccountResponseDTO getAccountById(
            @McpToolParam(description = "Identifiant du compte (UUID)") String accountId) {
        return bankAccountService.findById(accountId);
    }

    @McpTool(name = "getAccountsByCustomerId", description = "Retourne les comptes bancaires d'un client")
    public List<BankAccountResponseDTO> getAccountsByCustomerId(
            @McpToolParam(description = "Identifiant du client") Long customerId) {
        return bankAccountService.findByCustomerId(customerId);
    }

    @McpTool(name = "createAccount", description = "Ouvre un compte bancaire pour un client existant")
    public BankAccountResponseDTO createAccount(
            @McpToolParam(description = "Solde initial") double balance,
            @McpToolParam(description = "Devise, par exemple MAD") String currency,
            @McpToolParam(description = "CURRENT_ACCOUNT (courant) ou SAVING_ACCOUNT (epargne)") AccountType type,
            @McpToolParam(description = "Identifiant du client") Long customerId) {
        BankAccountRequestDTO dto = new BankAccountRequestDTO(balance, currency, type, customerId);
        // Le @Valid du controleur REST ne s'applique pas ici : on valide a la main
        var violations = validator.validate(dto);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
        return bankAccountService.save(dto);
    }
}
