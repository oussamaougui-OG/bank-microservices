package ma.mundiapolis.customer_service.mcp;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import ma.mundiapolis.customer_service.dtos.*;
import ma.mundiapolis.customer_service.services.CustomerService;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

/** Expose CustomerService sous forme d'outils MCP. */
@Component
@RequiredArgsConstructor
public class CustomerMcpTools {
    private final CustomerService customerService;
    private final Validator validator;

    @McpTool(name = "getAllCustomers", description = "Retourne la liste de tous les clients de la banque")
    public List<CustomerResponseDTO> getAllCustomers() {
        return customerService.findAll();
    }

    @McpTool(name = "getCustomerById", description = "Retourne un client a partir de son identifiant")
    public CustomerResponseDTO getCustomerById(
            @McpToolParam(description = "Identifiant du client") Long id) {
        return customerService.findById(id);
    }

    @McpTool(name = "createCustomer", description = "Cree un nouveau client et le retourne avec son identifiant")
    public CustomerResponseDTO createCustomer(
            @McpToolParam(description = "Prenom") String firstName,
            @McpToolParam(description = "Nom de famille") String lastName,
            @McpToolParam(description = "Adresse email valide") String email) {
        CustomerRequestDTO dto = new CustomerRequestDTO(firstName, lastName, email);
        // Le @Valid du controleur REST ne s'applique pas ici : on valide a la main
        var violations = validator.validate(dto);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
        return customerService.save(dto);
    }
}
