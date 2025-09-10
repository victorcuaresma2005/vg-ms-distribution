package pe.edu.vallegrande.vgmsorganizations.infrastructure.rest.superAdmin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import pe.edu.vallegrande.vgmsorganizations.application.services.OrganizationService;
import pe.edu.vallegrande.vgmsorganizations.application.services.UserService;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.ErrorMessage;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.ResponseDto;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.external.CreateAdminResponse;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.request.OrganizationRequest;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.request.UserCreateRequest;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.response.OrganizationResponse;
import reactor.core.publisher.Mono;

import jakarta.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/management")
@Tag(name = "Super Admin Management", description = "Endpoints públicos para administración")
@Slf4j
public class SuperAdminRest {

    @Autowired
    private OrganizationService organizationService;
    
    @Autowired
    private UserService userService;

    @PostMapping("/organizations")
    @Operation(summary = "Crear organización", description = "Endpoint público para crear organizaciones")
    public Mono<ResponseDto<OrganizationResponse>> createOrganization(
            @Valid @RequestBody OrganizationRequest request) {
        log.info("Creating organization: {}", request.getOrganizationName());
        
        return organizationService.create(request)
                .map(organization -> new ResponseDto<>(true, organization))
                .onErrorResume(e -> {
                    log.error("Error creating organization: {}", e.getMessage());
                    return Mono.just(new ResponseDto<>(false, 
                            new ErrorMessage(HttpStatus.BAD_REQUEST.value(),
                                    "Error creating organization",
                                    e.getMessage())));
                });
    }

    @GetMapping("/organizations")
    @Operation(summary = "Listar todas las organizaciones", description = "Endpoint público para ver todas las organizaciones")
    public Mono<ResponseDto<List<OrganizationResponse>>> getAllOrganizations() {
        log.info("Fetching all organizations");
        
        return organizationService.findAll()
                .collectList()
                .map(organizations -> new ResponseDto<>(true, organizations))
                .onErrorResume(e -> {
                    log.error("Error fetching organizations: {}", e.getMessage());
                    return Mono.just(new ResponseDto<>(false,
                            new ErrorMessage(HttpStatus.INTERNAL_SERVER_ERROR.value(),
                                    "Error fetching organizations",
                                    e.getMessage())));
                });
    }

    @GetMapping("/organizations/{id}")
    @Operation(summary = "Ver organización por ID", description = "Endpoint público para ver una organización específica")
    public Mono<ResponseDto<OrganizationResponse>> getOrganizationById(
            @PathVariable String id) {
        log.info("Fetching organization with ID: {}", id);
        
        return organizationService.findById(id)
                .map(organization -> new ResponseDto<>(true, organization))
                .onErrorResume(e -> {
                    log.error("Error fetching organization {}: {}", id, e.getMessage());
                    return Mono.just(new ResponseDto<>(false,
                            new ErrorMessage(HttpStatus.NOT_FOUND.value(),
                                    "Organization not found",
                                    e.getMessage())));
                });
    }

    @PostMapping("/organizations/{id}/admins")
    @Operation(summary = "Crear administrador", description = "Endpoint público para crear administradores para organizaciones")
    public Mono<ResponseDto<CreateAdminResponse>> createAdmin(
            @PathVariable String id,
            @Valid @RequestBody UserCreateRequest request) {
        log.info("Creating admin for organization {}: {}", id, request.getEmail());
        
        return userService.createAdmin(request, id)
                .map(adminResponse -> new ResponseDto<>(true, adminResponse))
                .onErrorResume(e -> {
                    log.error("Error creating admin for organization {}: {}", id, e.getMessage());
                    return Mono.just(new ResponseDto<>(false,
                            new ErrorMessage(HttpStatus.BAD_REQUEST.value(),
                                    "Error creating admin",
                                    e.getMessage())));
                });
    }

    @GetMapping("/organizations/statistics")
    @Operation(summary = "Estadísticas generales", description = "Endpoint público para ver estadísticas generales")
    public Mono<ResponseDto<Object>> getStatistics() {
        log.info("Fetching general statistics");
        
        return organizationService.findAll()
                .count()
                .map(totalOrganizations -> {
                    Object statisticsData = java.util.Map.of(
                            "totalOrganizations", totalOrganizations,
                            "timestamp", java.time.LocalDateTime.now()
                    );
                    return new ResponseDto<>(true, statisticsData);
                })
                .onErrorResume(e -> {
                    log.error("Error fetching statistics: {}", e.getMessage());
                    return Mono.just(new ResponseDto<>(false,
                            new ErrorMessage(HttpStatus.INTERNAL_SERVER_ERROR.value(),
                                    "Error fetching statistics",
                                    e.getMessage())));
                });
    }
}
