package pe.edu.vallegrande.vgmsorganizations.application.services.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import pe.edu.vallegrande.vgmsorganizations.domain.enums.Constants;
import pe.edu.vallegrande.vgmsorganizations.domain.models.Organization;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.request.OrganizationRequest;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.response.*;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.repository.*;
import pe.edu.vallegrande.vgmsorganizations.application.services.OrganizationService;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class OrganizationServiceImpl implements OrganizationService {

    private final OrganizationRepository organizationRepository;
    private final ZoneRepository zoneRepository;
    private final StreetRepository streetRepository;

    // Inyectamos las propiedades del archivo de configuración
    @Value("${microservices.users.base-url}")
    private String userServiceUri;
    @Value("${microservices.users.timeout}")
    private int userServiceTimeout;

   @Override
public Mono<OrganizationResponse> create(OrganizationRequest request) {
    return generateNextCode()
            .flatMap(code -> {
                Organization organization = Organization.builder()
                        .organizationCode(code) // Código generado automáticamente
                        .organizationName(request.getOrganizationName())
                        .legalRepresentative(request.getLegalRepresentative())
                        .address(request.getAddress())
                        .phone(request.getPhone())
                        .status(Constants.ACTIVE)
                        .createdAt(Instant.now())
                        .updatedAt(Instant.now())
                        .build();

                return organizationRepository.save(organization);
            })
            .map(saved -> OrganizationResponse.builder()
                    .organizationId(saved.getOrganizationId())
                    .organizationCode(saved.getOrganizationCode())
                    .organizationName(saved.getOrganizationName())
                    .legalRepresentative(saved.getLegalRepresentative())
                    .address(saved.getAddress())
                    .phone(saved.getPhone())
                    .status(saved.getStatus())
                    .build());
}

    @Override
    public Flux<OrganizationResponse> findAll() {
        return organizationRepository.findAllByStatus(Constants.ACTIVE) // Mostrar solo activos
                .flatMap(org -> {
                    // Si la organización no tiene código, generarlo
                    if (org.getOrganizationCode() == null || org.getOrganizationCode().isEmpty()) {
                        return generateNextCode()
                                .flatMap(code -> {
                                    org.setOrganizationCode(code);
                                    return organizationRepository.save(org);
                                });
                    }
                    return Mono.just(org);
                })
                .flatMap(this::mapToOrganizationResponse);
    }

    @Override
    public Mono<OrganizationResponse> findById(String id) {
        return organizationRepository.findById(id)
                .flatMap(this::mapToOrganizationResponse);
    }

    @Override
    public Mono<OrganizationResponse> update(String id, OrganizationRequest request) {
        return organizationRepository.findById(id)
                .flatMap(existing -> {
                    // Mantener el código existente, solo actualizar los otros campos
                    // existing.setOrganizationCode(request.getOrganizationCode()); // NO actualizar el código
                    existing.setOrganizationName(request.getOrganizationName());
                    existing.setLegalRepresentative(request.getLegalRepresentative());
                    existing.setAddress(request.getAddress());
                    existing.setPhone(request.getPhone());
                    existing.setUpdatedAt(Instant.now());
                    return organizationRepository.save(existing);
                })
                .flatMap(this::mapToOrganizationResponse);
    }

    @Override
    public Mono<Void> delete(String id) {
        return organizationRepository.findById(id)
                .switchIfEmpty(Mono.error(new RuntimeException("Organización no encontrada")))
                .flatMap(org -> {
                    org.setStatus(Constants.INACTIVE); // Soft delete
                    org.setUpdatedAt(Instant.now());
                    return organizationRepository.save(org);
                })
                .then();
    }
    @Override
    public Mono<Void> restore(String id) {
        return organizationRepository.findById(id)
                .switchIfEmpty(Mono.error(new RuntimeException("Organización no encontrada")))
                .flatMap(org -> {
                    org.setStatus(Constants.ACTIVE); // Restore
                    org.setUpdatedAt(Instant.now());
                    return organizationRepository.save(org);
                })
                .then();
    }
    private Mono<OrganizationResponse> mapToOrganizationResponse(Organization org) {
        return zoneRepository.findAllByOrganizationId(org.getOrganizationId())
                .flatMap(zone -> streetRepository.findAllByZoneId(zone.getZoneId())
                        .map(street -> StreetResponse.builder()
                                .streetId(street.getStreetId())
                                .zoneId(street.getZoneId())
                                .streetCode(street.getStreetCode())
                                .streetName(street.getStreetName())
                                .streetType(street.getStreetType())
                                .status(street.getStatus())
                                .createdAt(street.getCreatedAt())
                                .build())
                        .collectList()
                        .map(streets -> ZoneResponse.builder()
                                .zoneId(zone.getZoneId())
                                .organizationId(zone.getOrganizationId())
                                .zoneCode(zone.getZoneCode())
                                .zoneName(zone.getZoneName())
                                .description(zone.getDescription())
                                .status(zone.getStatus())
                                .streets(streets)
                                .build()))
                .collectList()
                .map(zones -> OrganizationResponse.builder()
                        .organizationId(org.getOrganizationId())
                        .organizationCode(org.getOrganizationCode())
                        .organizationName(org.getOrganizationName())
                        .legalRepresentative(org.getLegalRepresentative())
                        .address(org.getAddress())
                        .phone(org.getPhone())
                        .status(org.getStatus())
                        .zones(zones)
                        .build());
    }

     private Mono<String> generateNextCode() {
        return organizationRepository.findAll()
                .filter(org -> org.getOrganizationCode() != null && !org.getOrganizationCode().isEmpty())
                .sort((s1, s2) -> s2.getOrganizationCode().compareTo(s1.getOrganizationCode()))
                .next()
                .map(last -> {
                    String lastCode = last.getOrganizationCode();
                    if (lastCode != null && lastCode.startsWith("JASS")) {
                        try {
                            int number = Integer.parseInt(lastCode.replace("JASS", ""));
                            return String.format("JASS%03d", number + 1);
                        } catch (NumberFormatException e) {
                            return "JASS001";
                        }
                    }
                    return "JASS001";
                })
                .defaultIfEmpty("JASS001");
    }



}
