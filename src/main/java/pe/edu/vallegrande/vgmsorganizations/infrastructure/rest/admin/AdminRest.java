package pe.edu.vallegrande.vgmsorganizations.infrastructure.rest.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import pe.edu.vallegrande.vgmsorganizations.application.services.StreetService;
import pe.edu.vallegrande.vgmsorganizations.application.services.ZoneService;
import pe.edu.vallegrande.vgmsorganizations.application.services.OrganizationService;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.ErrorMessage;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.ResponseDto;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.request.StreetRequest;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.request.ZoneRequest;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.response.StreetResponse;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.response.ZoneResponse;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.response.OrganizationResponse;
import reactor.core.publisher.Mono;

import jakarta.validation.Valid;
import java.util.List;

@CrossOrigin("*")
@RestController
@RequestMapping("/api/admin")
@Tag(name = "Admin Management", description = "Endpoints públicos para gestión de zonas y calles")
@RequiredArgsConstructor
@Slf4j
public class AdminRest {

    private final ZoneService zoneService;
    private final StreetService streetService;
    private final OrganizationService organizationService;

    // ===============================
    // GESTIÓN DE ZONAS
    // ===============================

    @PostMapping("/zones")
    @Operation(summary = "Crear zona", description = "Endpoint público para crear zonas")
    public Mono<ResponseDto<ZoneResponse>> createZone(@Valid @RequestBody ZoneRequest request) {
        log.info("Creating zone: {}", request.getZoneName());
        
        return zoneService.create(request)
                .map(zone -> new ResponseDto<>(true, zone))
                .onErrorResume(e -> {
                    log.error("Error creating zone: {}", e.getMessage());
                    return Mono.just(new ResponseDto<>(false,
                            new ErrorMessage(500, "Error al crear la zona", e.getMessage())));
                });
    }

    @GetMapping("/zones")
    @Operation(summary = "Listar todas las zonas", description = "Endpoint público para ver todas las zonas")
    public Mono<ResponseDto<List<ZoneResponse>>> getAllZones() {
        log.info("Fetching all zones");
        
        return zoneService.findAll()
                .collectList()
                .map(zones -> new ResponseDto<>(true, zones))
                .onErrorResume(e -> {
                    log.error("Error fetching zones: {}", e.getMessage());
                    return Mono.just(new ResponseDto<>(false,
                            new ErrorMessage(500, "Error al obtener las zonas", e.getMessage())));
                });
    }

    @GetMapping("/zones/{id}")
    @Operation(summary = "Obtener zona por ID", description = "Endpoint público para ver una zona específica")
    public Mono<ResponseDto<ZoneResponse>> getZoneById(@PathVariable String id) {
        log.info("Fetching zone with id: {}", id);
        
        return zoneService.findById(id)
                .map(zone -> new ResponseDto<>(true, zone))
                .onErrorResume(e -> {
                    log.error("Error fetching zone {}: {}", id, e.getMessage());
                    return Mono.just(new ResponseDto<>(false,
                            new ErrorMessage(500, "Error al obtener la zona", e.getMessage())));
                });
    }

    @PutMapping("/zones/{id}")
    @Operation(summary = "Actualizar zona", description = "Endpoint público para actualizar zonas")
    public Mono<ResponseDto<ZoneResponse>> updateZone(@PathVariable String id, @Valid @RequestBody ZoneRequest request) {
        log.info("Updating zone {}: {}", id, request.getZoneName());
        
        return zoneService.update(id, request)
                .map(zone -> new ResponseDto<>(true, zone))
                .onErrorResume(e -> {
                    log.error("Error updating zone {}: {}", id, e.getMessage());
                    return Mono.just(new ResponseDto<>(false,
                            new ErrorMessage(500, "Error al actualizar la zona", e.getMessage())));
                });
    }

    @DeleteMapping("/zones/{id}")
    @Operation(summary = "Eliminar zona", description = "Endpoint público para eliminar zonas")
    public Mono<ResponseDto<String>> deleteZone(@PathVariable String id) {
        log.info("Deleting zone: {}", id);
        
        return zoneService.delete(id)
                .then(Mono.just(new ResponseDto<>(true, "Zona eliminada correctamente")))
                .onErrorResume(e -> {
                    log.error("Error deleting zone {}: {}", id, e.getMessage());
                    return Mono.just(new ResponseDto<>(false,
                            new ErrorMessage(500, "Error al eliminar la zona", e.getMessage())));
                });
    }

    @PatchMapping("/zones/{id}/restore")
    @Operation(summary = "Restaurar zona", description = "Endpoint público para restaurar zonas")
    public Mono<ResponseDto<String>> restoreZone(@PathVariable String id) {
        log.info("Restoring zone: {}", id);
        
        return zoneService.restore(id)
                .then(Mono.just(new ResponseDto<>(true, "Zona restaurada correctamente")))
                .onErrorResume(e -> {
                    log.error("Error restoring zone {}: {}", id, e.getMessage());
                    return Mono.just(new ResponseDto<>(false,
                            new ErrorMessage(500, "Error al restaurar la zona", e.getMessage())));
                });
    }

    @GetMapping("/zones/organization/{organizationId}")
    @Operation(summary = "Obtener zonas por organización", description = "Endpoint público para ver zonas de una organización")
    public Mono<ResponseDto<List<ZoneResponse>>> getZonesByOrganization(@PathVariable String organizationId) {
        log.info("Fetching zones for organization: {}", organizationId);
        
        return zoneService.findByOrganizationId(organizationId)
                .collectList()
                .map(zones -> new ResponseDto<>(true, zones))
                .onErrorResume(e -> {
                    log.error("Error fetching zones for organization {}: {}", organizationId, e.getMessage());
                    return Mono.just(new ResponseDto<>(false,
                            new ErrorMessage(500, "Error al obtener las zonas de la organización", e.getMessage())));
                });
    }

    // ===============================
    // GESTIÓN DE CALLES
    // ===============================

    @PostMapping("/streets")
    @Operation(summary = "Crear calle", description = "Endpoint público para crear calles")
    public Mono<ResponseDto<StreetResponse>> createStreet(@Valid @RequestBody StreetRequest request) {
        log.info("Creating street: {}", request.getStreetName());
        
        return streetService.create(request)
                .map(street -> new ResponseDto<>(true, street))
                .onErrorResume(e -> {
                    log.error("Error creating street: {}", e.getMessage());
                    return Mono.just(new ResponseDto<>(false,
                            new ErrorMessage(500, "Error al crear la calle", e.getMessage())));
                });
    }

    @GetMapping("/streets")
    @Operation(summary = "Listar todas las calles", description = "Endpoint público para ver todas las calles")
    public Mono<ResponseDto<List<StreetResponse>>> getAllStreets() {
        log.info("Fetching all streets");
        
        return streetService.findAll()
                .collectList()
                .map(streets -> new ResponseDto<>(true, streets))
                .onErrorResume(e -> {
                    log.error("Error fetching streets: {}", e.getMessage());
                    return Mono.just(new ResponseDto<>(false,
                            new ErrorMessage(500, "Error al obtener las calles", e.getMessage())));
                });
    }

    @GetMapping("/streets/{id}")
    @Operation(summary = "Obtener calle por ID", description = "Endpoint público para ver una calle específica")
    public Mono<ResponseDto<StreetResponse>> getStreetById(@PathVariable String id) {
        log.info("Fetching street with id: {}", id);
        
        return streetService.findById(id)
                .map(street -> new ResponseDto<>(true, street))
                .onErrorResume(e -> {
                    log.error("Error fetching street {}: {}", id, e.getMessage());
                    return Mono.just(new ResponseDto<>(false,
                            new ErrorMessage(500, "Error al obtener la calle", e.getMessage())));
                });
    }

    @PutMapping("/streets/{id}")
    @Operation(summary = "Actualizar calle", description = "Endpoint público para actualizar calles")
    public Mono<ResponseDto<StreetResponse>> updateStreet(@PathVariable String id, @Valid @RequestBody StreetRequest request) {
        log.info("Updating street {}: {}", id, request.getStreetName());
        
        return streetService.update(id, request)
                .map(street -> new ResponseDto<>(true, street))
                .onErrorResume(e -> {
                    log.error("Error updating street {}: {}", id, e.getMessage());
                    return Mono.just(new ResponseDto<>(false,
                            new ErrorMessage(500, "Error al actualizar la calle", e.getMessage())));
                });
    }

    @DeleteMapping("/streets/{id}")
    @Operation(summary = "Eliminar calle", description = "Endpoint público para eliminar calles")
    public Mono<ResponseDto<String>> deleteStreet(@PathVariable String id) {
        log.info("Deleting street: {}", id);
        
        return streetService.delete(id)
                .then(Mono.just(new ResponseDto<>(true, "Calle eliminada correctamente")))
                .onErrorResume(e -> {
                    log.error("Error deleting street {}: {}", id, e.getMessage());
                    return Mono.just(new ResponseDto<>(false,
                            new ErrorMessage(500, "Error al eliminar la calle", e.getMessage())));
                });
    }

    @PatchMapping("/streets/{id}/restore")
    @Operation(summary = "Restaurar calle", description = "Endpoint público para restaurar calles")
    public Mono<ResponseDto<String>> restoreStreet(@PathVariable String id) {
        log.info("Restoring street: {}", id);
        
        return streetService.restore(id)
                .then(Mono.just(new ResponseDto<>(true, "Calle restaurada correctamente")))
                .onErrorResume(e -> {
                    log.error("Error restoring street {}: {}", id, e.getMessage());
                    return Mono.just(new ResponseDto<>(false,
                            new ErrorMessage(500, "Error al restaurar la calle", e.getMessage())));
                });
    }

    @GetMapping("/streets/zone/{zoneId}")
    @Operation(summary = "Obtener calles por zona", description = "Endpoint público para ver calles de una zona")
    public Mono<ResponseDto<List<StreetResponse>>> getStreetsByZone(@PathVariable String zoneId) {
        log.info("Fetching streets for zone: {}", zoneId);
        
        return streetService.findByZoneId(zoneId)
                .collectList()
                .map(streets -> new ResponseDto<>(true, streets))
                .onErrorResume(e -> {
                    log.error("Error fetching streets for zone {}: {}", zoneId, e.getMessage());
                    return Mono.just(new ResponseDto<>(false,
                            new ErrorMessage(500, "Error al obtener las calles de la zona", e.getMessage())));
                });
    }
    
    // ===============================
    // GESTIÓN DE ORGANIZACIÓN
    // ===============================
    
    @GetMapping("/organization/{organizationId}")
    @Operation(summary = "Ver mi organización", description = "Endpoint público para que un admin vea los detalles de su organización")
    public Mono<ResponseDto<OrganizationResponse>> getMyOrganization(@PathVariable String organizationId) {
        log.info("Admin fetching organization details: {}", organizationId);
        
        return organizationService.findById(organizationId)
                .map(organization -> new ResponseDto<>(true, organization))
                .onErrorResume(e -> {
                    log.error("Error fetching organization {}: {}", organizationId, e.getMessage());
                    return Mono.just(new ResponseDto<>(false,
                            new ErrorMessage(500, "Error al obtener la organización", e.getMessage())));
                });
    }
    
    /*Opcional*/
    @GetMapping("/organization/{organizationId}/summary")
    @Operation(summary = "Resumen de mi organización", description = "Endpoint público para obtener un resumen completo de la organización con zonas y calles")
    public Mono<ResponseDto<Object>> getOrganizationSummary(@PathVariable String organizationId) {
        log.info("Admin fetching organization summary: {}", organizationId);
        
        // Obtener información de la organización junto con sus zonas
        return organizationService.findById(organizationId)
                .flatMap(organization -> 
                    zoneService.findByOrganizationId(organizationId)
                            .collectList()
                            .map(zones -> {
                                // Crear un resumen completo
                                Object summary = java.util.Map.of(
                                        "organization", organization,
                                        "totalZones", zones.size(),
                                        "zones", zones,
                                        "timestamp", java.time.LocalDateTime.now()
                                );
                                return summary;
                            })
                )
                .map(summary -> new ResponseDto<>(true, summary))
                .onErrorResume(e -> {
                    log.error("Error fetching organization summary {}: {}", organizationId, e.getMessage());
                    return Mono.just(new ResponseDto<>(false,
                            new ErrorMessage(500, "Error al obtener el resumen de la organización", e.getMessage())));
                });
    }
}