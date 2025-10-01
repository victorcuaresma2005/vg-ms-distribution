package pe.edu.vallegrande.vgmsorganizations.infrastructure.rest.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.web.bind.annotation.*;
import pe.edu.vallegrande.vgmsorganizations.application.services.OrganizationService;
import pe.edu.vallegrande.vgmsorganizations.application.services.StreetService;
import pe.edu.vallegrande.vgmsorganizations.application.services.ZoneService;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.ErrorMessage;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.ResponseDto;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.request.StreetRequest;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.request.ZoneRequest;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.response.OrganizationResponse;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.response.StreetResponse;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.response.ZoneResponse;
import reactor.core.publisher.Mono;

import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;

@PreAuthorize("hasRole('ADMIN')")
@CrossOrigin("*")
@RestController
@RequestMapping("/api/admin")
@Tag(name = "Admin Management", description = "Endpoints para gestión de zonas y calles (requiere rol admin)")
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
	@Operation(summary = "Crear zona", description = "Crea una nueva zona.")
	public Mono<ResponseDto<ZoneResponse>> createZone(@Valid @RequestBody ZoneRequest request) {
		log.debug("Creating zone: {}", request.getZoneName());
		return zoneService.create(request)
				.map(zone -> new ResponseDto<>(true, zone))
				.onErrorResume(e -> {
					log.error("Error creating zone: {}", e.getMessage());
					return Mono.just(new ResponseDto<>(false,
							new ErrorMessage(500, "Error al crear la zona", e.getMessage())));
				});
	}

	@GetMapping("/zones")
	@Operation(summary = "Listar todas las zonas", description = "Obtiene una lista de todas las zonas.")
	public Mono<ResponseDto<List<ZoneResponse>>> getAllZones() {
		log.debug("Fetching all zones");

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
	@Operation(summary = "Obtener zona por ID", description = "Obtiene los detalles de una zona específica.")
	public Mono<ResponseDto<ZoneResponse>> getZoneById(@PathVariable String id) {
		log.debug("Fetching zone with id: {}", id);

		return zoneService.findById(id)
				.map(zone -> new ResponseDto<>(true, zone))
				.onErrorResume(e -> {
					log.error("Error fetching zone {}: {}", id, e.getMessage());
					return Mono.just(new ResponseDto<>(false,
							new ErrorMessage(500, "Error al obtener la zona", e.getMessage())));
				});
	}

	@PutMapping("/zones/{id}")
	@Operation(summary = "Actualizar zona", description = "Actualiza los datos de una zona existente.")
	public Mono<ResponseDto<ZoneResponse>> updateZone(@PathVariable String id, @Valid @RequestBody ZoneRequest request) {
		log.debug("Updating zone {}: {}", id, request.getZoneName());

		return zoneService.update(id, request)
				.map(zone -> new ResponseDto<>(true, zone))
				.onErrorResume(e -> {
					log.error("Error updating zone {}: {}", id, e.getMessage());
					return Mono.just(new ResponseDto<>(false,
							new ErrorMessage(500, "Error al actualizar la zona", e.getMessage())));
				});
	}

	@DeleteMapping("/zones/{id}")
	@Operation(summary = "Eliminar zona", description = "Desactiva (eliminado lógico) una zona.")
	public Mono<ResponseDto<String>> deleteZone(@PathVariable String id) {
		log.debug("Deleting zone: {}", id);

		return zoneService.delete(id)
				.then(Mono.just(new ResponseDto<>(true, "Zona eliminada correctamente")))
				.onErrorResume(e -> {
					log.error("Error deleting zone {}: {}", id, e.getMessage());
					return Mono.just(new ResponseDto<>(false,
							new ErrorMessage(500, "Error al eliminar la zona", e.getMessage())));
				});
	}

	@PatchMapping("/zones/{id}/restore")
	@Operation(summary = "Restaurar zona", description = "Restaura una zona que fue eliminada lógicamente.")
	public Mono<ResponseDto<String>> restoreZone(@PathVariable String id) {
		log.debug("Restoring zone: {}", id);

		return zoneService.restore(id)
				.then(Mono.just(new ResponseDto<>(true, "Zona restaurada correctamente")))
				.onErrorResume(e -> {
					log.error("Error restoring zone {}: {}", id, e.getMessage());
					return Mono.just(new ResponseDto<>(false,
							new ErrorMessage(500, "Error al restaurar la zona", e.getMessage())));
				});
	}

	@GetMapping("/zones/organization/{organizationId}")
	@Operation(summary = "Obtener zonas por organización", description = "Obtiene las zonas que pertenecen a una organización específica.")
	public Mono<ResponseDto<List<ZoneResponse>>> getZonesByOrganization(@PathVariable String organizationId) {
		log.debug("Fetching zones for organization: {}", organizationId);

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
	@Operation(summary = "Crear calle", description = "Crea una nueva calle.")
	public Mono<ResponseDto<StreetResponse>> createStreet(@Valid @RequestBody StreetRequest request) {
		log.debug("Creating street: {}", request.getStreetName());

		return streetService.create(request)
				.map(street -> new ResponseDto<>(true, street))
				.onErrorResume(e -> {
					log.error("Error creating street: {}", e.getMessage());
					return Mono.just(new ResponseDto<>(false,
							new ErrorMessage(500, "Error al crear la calle", e.getMessage())));
				});
	}

	@GetMapping("/streets")
	@Operation(summary = "Listar todas las calles", description = "Obtiene una lista de todas las calles.")
	public Mono<ResponseDto<List<StreetResponse>>> getAllStreets() {
		log.debug("Fetching all streets");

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
	@Operation(summary = "Obtener calle por ID", description = "Obtiene los detalles de una calle específica.")
	public Mono<ResponseDto<StreetResponse>> getStreetById(@PathVariable String id) {
		log.debug("Fetching street with id: {}", id);

		return streetService.findById(id)
				.map(street -> new ResponseDto<>(true, street))
				.onErrorResume(e -> {
					log.error("Error fetching street {}: {}", id, e.getMessage());
					return Mono.just(new ResponseDto<>(false,
							new ErrorMessage(500, "Error al obtener la calle", e.getMessage())));
				});
	}

	@PutMapping("/streets/{id}")
	@Operation(summary = "Actualizar calle", description = "Actualiza los datos de una calle existente.")
	public Mono<ResponseDto<StreetResponse>> updateStreet(@PathVariable String id, @Valid @RequestBody StreetRequest request) {
		log.debug("Updating street {}: {}", id, request.getStreetName());

		return streetService.update(id, request)
				.map(street -> new ResponseDto<>(true, street))
				.onErrorResume(e -> {
					log.error("Error updating street {}: {}", id, e.getMessage());
					return Mono.just(new ResponseDto<>(false,
							new ErrorMessage(500, "Error al actualizar la calle", e.getMessage())));
				});
	}

	@DeleteMapping("/streets/{id}")
	@Operation(summary = "Eliminar calle", description = "Desactiva (eliminado lógico) una calle.")
	public Mono<ResponseDto<String>> deleteStreet(@PathVariable String id) {
		log.debug("Deleting street: {}", id);

		return streetService.delete(id)
				.then(Mono.just(new ResponseDto<>(true, "Calle eliminada correctamente")))
				.onErrorResume(e -> {
					log.error("Error deleting street {}: {}", id, e.getMessage());
					return Mono.just(new ResponseDto<>(false,
							new ErrorMessage(500, "Error al eliminar la calle", e.getMessage())));
				});
	}

	@PatchMapping("/streets/{id}/restore")
	@Operation(summary = "Restaurar calle", description = "Restaura una calle que fue eliminada lógicamente.")
	public Mono<ResponseDto<String>> restoreStreet(@PathVariable String id) {
		log.debug("Restoring street: {}", id);

		return streetService.restore(id)
				.then(Mono.just(new ResponseDto<>(true, "Calle restaurada correctamente")))
				.onErrorResume(e -> {
					log.error("Error restoring street {}: {}", id, e.getMessage());
					return Mono.just(new ResponseDto<>(false,
							new ErrorMessage(500, "Error al restaurar la calle", e.getMessage())));
				});
	}

	@GetMapping("/streets/zone/{zoneId}")
	@Operation(summary = "Obtener calles por zona", description = "Obtiene las calles que pertenecen a una zona específica.")
	public Mono<ResponseDto<List<StreetResponse>>> getStreetsByZone(@PathVariable String zoneId) {
		log.debug("Fetching streets for zone: {}", zoneId);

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
	// GESTIÓN DE ORGANIZACIÓN (VISTA DE ADMIN)
	// ===============================

	@GetMapping("/organization/{organizationId}")
	@Operation(summary = "Ver mi organización", description = "Permite a un admin ver los detalles de su propia organización.")
	public Mono<ResponseDto<OrganizationResponse>> getMyOrganization(@PathVariable String organizationId) {
		log.debug("Admin fetching organization details: {}", organizationId);

		return organizationService.findById(organizationId)
				.map(organization -> new ResponseDto<>(true, organization))
				.onErrorResume(e -> {
					log.error("Error fetching organization {}: {}", organizationId, e.getMessage());
					return Mono.just(new ResponseDto<>(false,
							new ErrorMessage(500, "Error al obtener la organización", e.getMessage())));
				});
	}

	@GetMapping("/organization/{organizationId}/summary")
	@Operation(summary = "Resumen de mi organización", description = "Permite a un admin obtener un resumen de su organización, incluyendo zonas y calles.")
	public Mono<ResponseDto<Object>> getOrganizationSummary(@PathVariable String organizationId) {
		log.debug("Admin fetching organization summary: {}", organizationId);

		return organizationService.findById(organizationId)
				.flatMap(organization ->
						zoneService.findByOrganizationId(organizationId)
								.collectList()
								.map(zones -> {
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