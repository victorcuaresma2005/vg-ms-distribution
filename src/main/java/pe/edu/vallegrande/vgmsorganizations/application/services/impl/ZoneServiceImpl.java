package pe.edu.vallegrande.vgmsorganizations.application.services.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pe.edu.vallegrande.vgmsorganizations.application.services.ZoneService;
import pe.edu.vallegrande.vgmsorganizations.domain.models.Zone;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.request.ZoneRequest;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.response.ZoneResponse;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.exception.CustomException;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.repository.ZoneRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class ZoneServiceImpl implements ZoneService {

    private final ZoneRepository zoneRepository;

    @Override
    public Mono<ZoneResponse> create(ZoneRequest request) {
        return zoneRepository.findFirstByOrderByZoneCodeDesc()
                .map(zone -> generateZoneCode(zone.getZoneCode()))
                .defaultIfEmpty("ZN0001")
                .flatMap(zoneCode -> {
                    Zone zone = Zone.builder()
                            .organizationId(request.getOrganizationId())
                            .zoneCode(zoneCode)
                            .zoneName(request.getZoneName())
                            .description(request.getDescription())
                            .status("ACTIVE")
                            .createdAt(Instant.now())
                            .build();

                    return zoneRepository.save(zone)
                            .map(this::mapToResponse);
                });
    }

    @Override
    public Flux<ZoneResponse> findAll() {
        return zoneRepository.findAll()
                .map(this::mapToResponse);
    }

    @Override
    public Mono<ZoneResponse> findById(String id) {
        return zoneRepository.findById(id)
                .map(this::mapToResponse)
                .switchIfEmpty(Mono.error(new CustomException(404, "Zona no encontrada", "La zona con ID " + id + " no existe")));
    }

    @Override
    public Mono<ZoneResponse> update(String id, ZoneRequest request) {
        return zoneRepository.findById(id)
                .switchIfEmpty(Mono.error(new CustomException(404, "Zona no encontrada", "La zona con ID " + id + " no existe")))
                .flatMap(existingZone -> {
                    // Mantener el código existente, solo actualizar los otros campos
                    existingZone.setOrganizationId(request.getOrganizationId());
                    existingZone.setZoneName(request.getZoneName());
                    existingZone.setDescription(request.getDescription());
                    // NO actualizar el zoneCode, mantener el original
                    return zoneRepository.save(existingZone);
                })
                .map(this::mapToResponse);
    }

    @Override
    public Mono<Void> delete(String id) {
        return zoneRepository.findById(id)
                .switchIfEmpty(Mono.error(new CustomException(404, "Zona no encontrada", "La zona con ID " + id + " no existe")))
                .flatMap(zone -> {
                    zone.setStatus("INACTIVE");
                    return zoneRepository.save(zone);
                })
                .then();
    }

    @Override
    public Mono<Void> restore(String id) {
        return zoneRepository.findById(id)
                .switchIfEmpty(Mono.error(new CustomException(404, "Zona no encontrada", "La zona con ID " + id + " no existe")))
                .flatMap(zone -> {
                    zone.setStatus("ACTIVE");
                    return zoneRepository.save(zone);
                })
                .then();
    }

    @Override
    public Flux<ZoneResponse> findByOrganizationId(String organizationId) {
        return zoneRepository.findAllByOrganizationId(organizationId)
                .map(this::mapToResponse);
    }

    private String generateZoneCode(String lastCode) {
        if (lastCode == null || lastCode.isEmpty()) {
            return "ZN0001";
        }
        
        // Extraer el número del código anterior
        String numberPart = lastCode.substring(2); // Quitar "ZN"
        int nextNumber = Integer.parseInt(numberPart) + 1;
        
        // Formatear con ceros a la izquierda
        return String.format("ZN%04d", nextNumber);
    }

    private ZoneResponse mapToResponse(Zone zone) {
        return ZoneResponse.builder()
                .zoneId(zone.getZoneId())
                .organizationId(zone.getOrganizationId())
                .zoneCode(zone.getZoneCode())
                .zoneName(zone.getZoneName())
                .description(zone.getDescription())
                .status(zone.getStatus())
                .build();
    }
} 