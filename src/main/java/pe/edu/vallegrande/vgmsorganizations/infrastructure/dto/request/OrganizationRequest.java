package pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.hibernate.validator.constraints.URL;

@Data
public class OrganizationRequest {

    @NotBlank(message = "El nombre de la organización no puede estar vacío.")
    @Size(max = 100, message = "El nombre de la organización no puede exceder los 100 caracteres.")
    private String organizationName;

    @NotBlank(message = "El representante legal no puede estar vacío.")
    @Size(max = 100, message = "El representante legal no puede exceder los 100 caracteres.")
    private String legalRepresentative;

    @NotBlank(message = "La dirección no puede estar vacía.")
    @Size(max = 200, message = "La dirección no puede exceder los 200 caracteres.")
    private String address;

    @Size(max = 15, message = "El teléfono no puede exceder los 15 caracteres.")
    private String phone;

    @URL(message = "El logo debe ser una URL válida.")
    private String logo;
}