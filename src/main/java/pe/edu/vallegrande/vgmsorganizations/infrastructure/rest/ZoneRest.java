package pe.edu.vallegrande.vgmsorganizations.infrastructure.rest;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import pe.edu.vallegrande.vgmsorganizations.application.services.ZoneService;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.ErrorMessage;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.ResponseDto;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.request.ZoneRequest;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.response.ZoneResponse;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

@CrossOrigin("*")
@RestController
@RequestMapping("/api/v1/zones")
@RequiredArgsConstructor
public class ZoneRest {

    private final ZoneService zoneService;

    @PostMapping
    public Mono<ResponseDto<ZoneResponse>> create(@RequestBody ZoneRequest request) {
        return zoneService.create(request)
                .map(response -> new ResponseDto<>(true, response))
                .onErrorResume(e -> Mono.just(
                        new ResponseDto<>(false,
                                new ErrorMessage(500, "Error al crear la zona", e.getMessage()))
                ));
    }

    @GetMapping
    public Mono<ResponseDto<List<ZoneResponse>>> findAll() {
        return zoneService.findAll()
                .collectList()
                .map(responses -> new ResponseDto<>(true, responses))
                .onErrorResume(e -> Mono.just(
                        new ResponseDto<>(false,
                                new ErrorMessage(500, "Error al obtener las zonas", e.getMessage()))
                ));
    }

    @GetMapping("/{id}")
    public Mono<ResponseDto<ZoneResponse>> findById(@PathVariable String id) {
        return zoneService.findById(id)
                .map(response -> new ResponseDto<>(true, response))
                .onErrorResume(e -> Mono.just(
                        new ResponseDto<>(false,
                                new ErrorMessage(500, "Error al obtener la zona", e.getMessage()))
                ));
    }

    @PutMapping("/{id}")
    public Mono<ResponseDto<ZoneResponse>> update(@PathVariable String id, @RequestBody ZoneRequest request) {
        return zoneService.update(id, request)
                .map(response -> new ResponseDto<>(true, response))
                .onErrorResume(e -> Mono.just(
                        new ResponseDto<>(false,
                                new ErrorMessage(500, "Error al actualizar la zona", e.getMessage()))
                ));
    }

    @DeleteMapping("/delete/{id}")
    public Mono<ResponseDto<Void>> delete(@PathVariable String id) {
        return zoneService.delete(id)
                .then(Mono.just(new ResponseDto<Void>(true, (Void) null)))
                .onErrorResume(e -> Mono.just(
                        new ResponseDto<Void>(false,
                                new ErrorMessage(500, "Error al eliminar la zona", e.getMessage()))
                ));
    }

    @PatchMapping("/restore/{id}")
    public Mono<ResponseDto<Void>> restore(@PathVariable String id) {
        return zoneService.restore(id)
                .then(Mono.just(new ResponseDto<Void>(true, (Void) null)))
                .onErrorResume(e -> Mono.just(
                        new ResponseDto<Void>(false,
                                new ErrorMessage(500, "Error al restaurar la zona", e.getMessage()))
                ));
    }

    @GetMapping("/organization/{organizationId}")
    public Mono<ResponseDto<List<ZoneResponse>>> findByOrganizationId(@PathVariable String organizationId) {
        return zoneService.findByOrganizationId(organizationId)
                .collectList()
                .map(responses -> new ResponseDto<>(true, responses))
                .onErrorResume(e -> Mono.just(
                        new ResponseDto<>(false,
                                new ErrorMessage(500, "Error al obtener las zonas de la organización", e.getMessage()))
                ));
    }
}
