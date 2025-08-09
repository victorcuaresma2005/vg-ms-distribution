package pe.edu.vallegrande.vgmsorganizations.infrastructure.rest;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import pe.edu.vallegrande.vgmsorganizations.domain.models.Street;
import pe.edu.vallegrande.vgmsorganizations.domain.models.Zone;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.ErrorMessage;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.ResponseDto;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.request.OrganizationRequest;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.response.OrganizationResponse;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.repository.StreetRepository;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.repository.ZoneRepository;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.service.OrganizationService;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

@CrossOrigin("*")
@RestController
@RequestMapping("/api/v1/organizations")
@RequiredArgsConstructor
public class OrganizationRest {

    private final OrganizationService organizationService;
    private final ZoneRepository zoneRepository;
    private final StreetRepository streetRepository;

    //Metodo para crear una organización
    @PostMapping
    public Mono<ResponseDto<OrganizationResponse>> create(@RequestBody OrganizationRequest request) {
        return organizationService.create(request)
                .map(response -> new ResponseDto<>(true, response))
                .onErrorResume(e -> Mono.just(
                        new ResponseDto<>(false,
                                new ErrorMessage(500, "Error al crear la organización", e.getMessage()))
                ));
    }
    //Metodo para Listar las organizaciones 
    @GetMapping
    public Mono<ResponseDto<List<OrganizationResponse>>> findAll() {
        return organizationService.findAll()
                .collectList()
                .map(responses -> new ResponseDto<>(true, responses))
                .onErrorResume(e -> Mono.just(
                        new ResponseDto<>(false,
                                new ErrorMessage(500, "Error al obtener las organizaciones", e.getMessage()))
                ));
    }

    @GetMapping("/{id}")
    public Mono<ResponseDto<OrganizationResponse>> findById(@PathVariable String id) {
        return organizationService.findById(id)
                .map(response -> new ResponseDto<>(true, response))
                .onErrorResume(e -> Mono.just(
                        new ResponseDto<>(false,
                                new ErrorMessage(500, "Error al obtener la organización", e.getMessage()))
                ));
    }
    //Metodo para editar una organización
    @PutMapping("/{id}")
    public Mono<ResponseDto<OrganizationResponse>> update(@PathVariable String id, @RequestBody OrganizationRequest request) {
        return organizationService.update(id, request)
                .map(response -> new ResponseDto<>(true, response))
                .onErrorResume(e -> Mono.just(
                        new ResponseDto<>(false,
                                new ErrorMessage(500, "Error al actualizar la organización", e.getMessage()))
                ));
    }
    //Metodo para Eliminar logicamente una organización
    @DeleteMapping("/delete/{id}")
    public Mono<ResponseDto<Void>> delete(@PathVariable String id) {
        return organizationService.delete(id)
                .then(Mono.just(new ResponseDto<Void>(true, (Void) null)))
                .onErrorResume(e -> Mono.just(
                        new ResponseDto<Void>(false,
                                new ErrorMessage(500, "Error al eliminar la organización", e.getMessage()))
                ));
    }

    @PatchMapping("/restore/{id}")
    public Mono<ResponseDto<Void>> restore(@PathVariable String id) {
        return organizationService.restore(id)
                .then(Mono.just(new ResponseDto<Void>(true, (Void) null)))
                .onErrorResume(e -> Mono.just(
                        new ResponseDto<>(false,
                                new ErrorMessage(500, "Error al restaurar la organización", e.getMessage()))
                ));
    }
    //Endpoint 1: Zonas de una organizacion
    @GetMapping("/{orgId}/zones")
    public Mono<ResponseDto<List<Zone>>> getZonesByOrganization(@PathVariable String orgId) {
        return zoneRepository.findAll()
                .filter(zone -> zone.getOrganizationId().equals(orgId))
                .collectList()
                .map(zones -> new ResponseDto<>(true, zones))
                .onErrorResume(e -> Mono.just(
                        new ResponseDto<>(false,
                                new ErrorMessage(500, "Error al obtener las zonas", e.getMessage()))
                ));
    }

    // 🔹 Endpoint 2: Calles de una organización
    @GetMapping("/{orgId}/streets")
    public Mono<ResponseDto<List<Street>>> getStreetsByOrganization(@PathVariable String orgId) {
        return streetRepository.findAll()
                .filter(street -> street.getZoneId() != null)
                .collectList()
                .map(streets -> new ResponseDto<>(true, streets))
                .onErrorResume(e -> Mono.just(
                        new ResponseDto<>(false,
                                new ErrorMessage(500, "Error al obtener las calles", e.getMessage()))
                ));
    }

}
