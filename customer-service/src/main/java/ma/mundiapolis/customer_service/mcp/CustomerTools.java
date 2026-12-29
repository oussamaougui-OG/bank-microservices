package ma.mundiapolis.customer_service.mcp;

import lombok.RequiredArgsConstructor;
import ma.mundiapolis.customer_service.dtos.CustomerRequestDTO;
import ma.mundiapolis.customer_service.dtos.CustomerResponseDTO;
import ma.mundiapolis.customer_service.services.CustomerService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Fonctionnalites du customer-service exposees comme outils MCP.
 */
@Component
@RequiredArgsConstructor
public class CustomerTools {
    private final CustomerService customerService;

    @Tool(description = "Liste tous les clients de la banque")
    public List<CustomerResponseDTO> listCustomers() {
        return customerService.findAll();
    }

    @Tool(description = "Retourne un client a partir de son identifiant")
    public CustomerResponseDTO getCustomer(@ToolParam(description = "Identifiant du client") Long id) {
        return customerService.findById(id);
    }

    @Tool(description = "Cree un nouveau client")
    public CustomerResponseDTO createCustomer(
            @ToolParam(description = "Prenom") String firstName,
            @ToolParam(description = "Nom") String lastName,
            @ToolParam(description = "Adresse email") String email) {
        return customerService.save(new CustomerRequestDTO(firstName, lastName, email));
    }
}
