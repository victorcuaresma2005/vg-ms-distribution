package pe.edu.vallegrande.vgmsorganizations.application.services.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pe.edu.vallegrande.vgmsorganizations.application.services.StreetService;
import pe.edu.vallegrande.vgmsorganizations.domain.models.Street;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.request.StreetRequest;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.response.StreetResponse;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.exception.CustomException;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.repository.StreetRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class StreetServiceImpl implements StreetService {

    private final StreetRepository streetRepository;

    @Override
    public Mono<StreetResponse> create(StreetRequest request) {
        return streetRepository.findFirstByOrderByStreetCodeDesc()
                .map(street -> generateStreetCode(street.getStreetCode()))
                .defaultIfEmpty("CAL001")
                .flatMap(streetCode -> {
                    Street street = Street.builder()
                            .zoneId(request.getZoneId())
                            .streetCode(streetCode)
                            .streetName(request.getStreetName())
                            .streetType(request.getStreetType())
                            .status("ACTIVE")
                            .createdAt(Instant.now())
                            .build();

                    return streetRepository.save(street)
                            .map(this::mapToResponse);
                });
    }

    @Override
    public Flux<StreetResponse> findAll() {
        return streetRepository.findAll()
                .map(this::mapToResponse);
    }

    @Override
    public Mono<StreetResponse> findById(String id) {
        return streetRepository.findById(id)
                .map(this::mapToResponse)
                .switchIfEmpty(Mono.error(new CustomException(404, "Calle no encontrada", "La calle con ID " + id + " no existe")));
    }

    @Override
    public Mono<StreetResponse> update(String id, StreetRequest request) {
        return streetRepository.findById(id)
                .switchIfEmpty(Mono.error(new CustomException(404, "Calle no encontrada", "La calle con ID " + id + " no existe")))
                .flatMap(existingStreet -> {
                    // Mantener el código existente, solo actualizar los otros campos
                    existingStreet.setZoneId(request.getZoneId());
                    existingStreet.setStreetName(request.getStreetName());
                    existingStreet.setStreetType(request.getStreetType());
                    // NO actualizar el streetCode, mantener el original
                    return streetRepository.save(existingStreet);
                })
                .map(this::mapToResponse);
    }

    @Override
    public Mono<Void> delete(String id) {
        return streetRepository.findById(id)
                .switchIfEmpty(Mono.error(new CustomException(404, "Calle no encontrada", "La calle con ID " + id + " no existe")))
                .flatMap(street -> {
                    street.setStatus("INACTIVE");
                    return streetRepository.save(street);
                })
                .then();
    }

    @Override
    public Mono<Void> restore(String id) {
        return streetRepository.findById(id)
                .switchIfEmpty(Mono.error(new CustomException(404, "Calle no encontrada", "La calle con ID " + id + " no existe")))
                .flatMap(street -> {
                    street.setStatus("ACTIVE");
                    return streetRepository.save(street);
                })
                .then();
    }

    @Override
    public Flux<StreetResponse> findByZoneId(String zoneId) {
        return streetRepository.findAllByZoneId(zoneId)
                .map(this::mapToResponse);
    }

    private String generateStreetCode(String lastCode) {
        if (lastCode == null || lastCode.isEmpty()) {
            return "CAL001";
        }
        
        // Extraer el número del código anterior
        String numberPart = lastCode.substring(3); // Quitar "CAL"
        int nextNumber = Integer.parseInt(numberPart) + 1;
        
        // Formatear con ceros a la izquierda
        return String.format("CAL%03d", nextNumber);
    }

    private StreetResponse mapToResponse(Street street) {
        return StreetResponse.builder()
                .streetId(street.getStreetId())
                .zoneId(street.getZoneId())
                .streetCode(street.getStreetCode())
                .streetName(street.getStreetName())
                .streetType(street.getStreetType())
                .status(street.getStatus())
                .createdAt(street.getCreatedAt())
                .build();
    }
}
