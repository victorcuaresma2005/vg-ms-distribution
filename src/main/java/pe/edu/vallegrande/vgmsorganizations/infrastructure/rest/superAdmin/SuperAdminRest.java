package pe.edu.vallegrande.vgmsorganizations.infrastructure.rest.superAdmin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.response.OrganizationWithAdminsResponse;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.response.CreateAdminUnifiedResponse;
import reactor.core.publisher.Mono;

import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;

@PreAuthorize("hasRole('SUPER_ADMIN')")
@RequestMapping("/api/management")
@Tag(name = "Super Admin Management", description = "Endpoints para administración (requiere rol super_admin)")
@Slf4j
@RequiredArgsConstructor
@RestController
public class SuperAdminRest {

	private final OrganizationService organizationService;
	private final UserService userService;
	@PostMapping("/organizations")
	@Operation(summary = "Crear organización", description = "Crea una nueva organización.")
	public Mono<ResponseDto<OrganizationResponse>> createOrganization(
			@Valid @RequestBody OrganizationRequest request) {
		log.debug("Creating organization: {}", request.getOrganizationName());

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
	@Operation(summary = "Listar todas las organizaciones", description = "Obtiene una lista de todas las organizaciones.")
	public Mono<ResponseDto<List<OrganizationResponse>>> getAllOrganizations() {
		log.debug("Fetching all organizations");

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

	@GetMapping("/organizations/admins")
	@Operation(summary = "Listar organizaciones con sus administradores", description = "Obtiene una lista de todas las organizaciones y los administradores asociados a cada una.")
	public Mono<ResponseDto<List<OrganizationWithAdminsResponse>>> getOrganizationsWithAdmins() {
		log.debug("Fetching all organizations with their admins");

		return organizationService.getOrganizationsWithAdmins()
				.collectList()
				.map(result -> new ResponseDto<>(true, result))
				.onErrorResume(e -> {
					log.error("Error fetching organizations with admins: {}", e.getMessage());
					return Mono.just(new ResponseDto<>(false,
							new ErrorMessage(HttpStatus.INTERNAL_SERVER_ERROR.value(),
									"Error fetching organizations with admins",
									e.getMessage())));
				});
	}

	@GetMapping("/organizations/{id}")
	@Operation(summary = "Ver organización por ID", description = "Obtiene los detalles de una organización específica.")
	public Mono<ResponseDto<OrganizationResponse>> getOrganizationById(
			@PathVariable String id) {
		log.debug("Fetching organization with ID: {}", id);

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

	@PostMapping("/organizations/{id}/create-admin")
	@Operation(summary = "Crear administrador para una organización", description = "Crea un usuario administrador para una organización específica.")
	public Mono<CreateAdminUnifiedResponse> createAdmin(
			@PathVariable String id,
			@Valid @RequestBody UserCreateRequest request) {
		log.debug("Creating admin for organization {}: {}", id, request.getEmail());

		return userService.createAdmin(request, id)
				.map(adminResponse -> {
					if (adminResponse != null && adminResponse.getUserId() != null) {
						CreateAdminUnifiedResponse.UserInfo userInfo = new CreateAdminUnifiedResponse.UserInfo(
								adminResponse.getUserId(),
								null,
								adminResponse.getEmail() != null ? adminResponse.getEmail() : request.getEmail(),
								null,
								null,
								adminResponse.getOrganizationId(),
								null,
								null,
								null
						);

						CreateAdminUnifiedResponse.DataSection data = new CreateAdminUnifiedResponse.DataSection(
								null,
								null,
								"Bearer",
								3600,
								0,
								userInfo
						);

						return new CreateAdminUnifiedResponse(
								true,
								"Login exitoso",
								data,
								java.time.OffsetDateTime.now().toString()
						);
					} else {
						throw new org.springframework.web.server.ResponseStatusException(
								org.springframework.http.HttpStatus.BAD_REQUEST,
								"Error creating admin"
						);
					}
				});
	}

	@PutMapping("/organizations/{id}")
	@Operation(summary = "Actualizar organización", description = "Actualiza los datos de una organización existente.")
	public Mono<ResponseDto<OrganizationResponse>> updateOrganization(
			@PathVariable String id,
			@Valid @RequestBody OrganizationRequest request) {
		log.debug("Updating organization with ID: {}", id);

		return organizationService.update(id, request)
				.map(organization -> new ResponseDto<>(true, organization))
				.onErrorResume(e -> {
					log.error("Error updating organization {}: {}", id, e.getMessage());
					return Mono.just(new ResponseDto<>(false,
							new ErrorMessage(HttpStatus.BAD_REQUEST.value(),
									"Error updating organization",
									e.getMessage())));
				});
	}

	@DeleteMapping("/organizations/{id}")
	@Operation(summary = "Eliminar organización", description = "Desactiva (eliminado lógico) una organización.")
	public Mono<ResponseDto<String>> deleteOrganization(
			@PathVariable String id) {
		log.debug("Deleting organization with ID: {}", id);

		return organizationService.delete(id)
				.then(Mono.just(new ResponseDto<>(true, "Organization deleted successfully")))
				.onErrorResume(e -> {
					log.error("Error deleting organization {}: {}", id, e.getMessage());
					return Mono.just(new ResponseDto<>(false,
							new ErrorMessage(HttpStatus.BAD_REQUEST.value(),
									"Error deleting organization",
									e.getMessage())));
				});
	}

	@PatchMapping("/organizations/{id}/restore")
	@Operation(summary = "Restaurar organización", description = "Restaura una organización que fue eliminada lógicamente.")
	public Mono<ResponseDto<String>> restoreOrganization(
			@PathVariable String id) {
		log.debug("Restoring organization with ID: {}", id);

		return organizationService.restore(id)
				.then(Mono.just(new ResponseDto<>(true, "Organization restored successfully")))
				.onErrorResume(e -> {
					log.error("Error restoring organization {}: {}", id, e.getMessage());
					return Mono.just(new ResponseDto<>(false,
							new ErrorMessage(HttpStatus.BAD_REQUEST.value(),
									"Error restoring organization",
									e.getMessage())));
				});
	}

	@GetMapping("/organizations/statistics")
	@Operation(summary = "Estadísticas generales", description = "Obtiene estadísticas generales sobre las organizaciones.")
	public Mono<ResponseDto<Object>> getStatistics() {
		log.debug("Fetching general statistics");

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
