package pe.edu.vallegrande.vgmsorganizations.infrastructure.rest;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import pe.edu.vallegrande.vgmsorganizations.application.services.StreetService;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.ErrorMessage;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.ResponseDto;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.request.StreetRequest;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.response.StreetResponse;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

@CrossOrigin("*")
@RestController
@RequestMapping("/api/v1/streets")
@RequiredArgsConstructor
public class StreetRest {

    private final StreetService streetService;

    @PostMapping
    public Mono<ResponseDto<StreetResponse>> create(@RequestBody StreetRequest request) {
        return streetService.create(request)
                .map(response -> new ResponseDto<>(true, response))
                .onErrorResume(e -> Mono.just(
                        new ResponseDto<>(false,
                                new ErrorMessage(500, "Error al crear la calle", e.getMessage()))
                ));
    }

    @GetMapping
    public Mono<ResponseDto<List<StreetResponse>>> findAll() {
        return streetService.findAll()
                .collectList()
                .map(responses -> new ResponseDto<>(true, responses))
                .onErrorResume(e -> Mono.just(
                        new ResponseDto<>(false,
                                new ErrorMessage(500, "Error al obtener las calles", e.getMessage()))
                ));
    }

    @GetMapping("/{id}")
    public Mono<ResponseDto<StreetResponse>> findById(@PathVariable String id) {
        return streetService.findById(id)
                .map(response -> new ResponseDto<>(true, response))
                .onErrorResume(e -> Mono.just(
                        new ResponseDto<>(false,
                                new ErrorMessage(500, "Error al obtener la calle", e.getMessage()))
                ));
    }

    @PutMapping("/{id}")
    public Mono<ResponseDto<StreetResponse>> update(@PathVariable String id, @RequestBody StreetRequest request) {
        return streetService.update(id, request)
                .map(response -> new ResponseDto<>(true, response))
                .onErrorResume(e -> Mono.just(
                        new ResponseDto<>(false,
                                new ErrorMessage(500, "Error al actualizar la calle", e.getMessage()))
                ));
    }

    @DeleteMapping("/delete/{id}")
    public Mono<ResponseDto<Void>> delete(@PathVariable String id) {
        return streetService.delete(id)
                .then(Mono.just(new ResponseDto<Void>(true, (Void) null)))
                .onErrorResume(e -> Mono.just(
                        new ResponseDto<Void>(false,
                                new ErrorMessage(500, "Error al eliminar la calle", e.getMessage()))
                ));
    }

    @PatchMapping("/restore/{id}")
    public Mono<ResponseDto<Void>> restore(@PathVariable String id) {
        return streetService.restore(id)
                .then(Mono.just(new ResponseDto<Void>(true, (Void) null)))
                .onErrorResume(e -> Mono.just(
                        new ResponseDto<Void>(false,
                                new ErrorMessage(500, "Error al restaurar la calle", e.getMessage()))
                ));
    }

    @GetMapping("/zone/{zoneId}")
    public Mono<ResponseDto<List<StreetResponse>>> findByZoneId(@PathVariable String zoneId) {
        return streetService.findByZoneId(zoneId)
                .collectList()
                .map(responses -> new ResponseDto<>(true, responses))
                .onErrorResume(e -> Mono.just(
                        new ResponseDto<>(false,
                                new ErrorMessage(500, "Error al obtener las calles de la zona", e.getMessage()))
                ));
    }
}
