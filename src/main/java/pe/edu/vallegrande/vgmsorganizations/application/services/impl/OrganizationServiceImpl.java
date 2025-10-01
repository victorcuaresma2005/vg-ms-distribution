package pe.edu.vallegrande.vgmsorganizations.application.services.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import pe.edu.vallegrande.vgmsorganizations.domain.enums.Constants;
import pe.edu.vallegrande.vgmsorganizations.domain.models.Organization;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.request.OrganizationRequest;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.response.*;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.repository.*;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.adapter.out.UserAuthClient;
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
    private final UserRepository userRepository;
    private final UserAuthClient userAuthClient;


    @Value("${microservices.users.base-url}")
    private String userServiceUri;
    @Value("${microservices.users.timeout:10000}")
    private int userServiceTimeout;

    @Override
    public Mono<OrganizationResponse> create(OrganizationRequest request) {
        return generateNextCode()
                .flatMap(code -> {
                    Organization organization = Organization.builder()
                            .organizationCode(code)
                            .organizationName(request.getOrganizationName())
                            .legalRepresentative(request.getLegalRepresentative())
                            .address(request.getAddress())
                            .phone(request.getPhone())
                            .logo(request.getLogo()) // Guardar el logo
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
                        .logo(saved.getLogo()) // Devolver el logo
                        .status(saved.getStatus())
                        .createdAt(saved.getCreatedAt())
                        .updatedAt(saved.getUpdatedAt())
                        .build());
    }

    @Override
    public Flux<OrganizationResponse> findAll() {
        return organizationRepository.findAllByStatus(Constants.ACTIVE)
                .flatMap(org -> {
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
                    existing.setOrganizationName(request.getOrganizationName());
                    existing.setLegalRepresentative(request.getLegalRepresentative());
                    existing.setAddress(request.getAddress());
                    existing.setPhone(request.getPhone());
                    existing.setLogo(request.getLogo()); // Actualizar el logo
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
                    org.setStatus(Constants.INACTIVE);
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
                    org.setStatus(Constants.ACTIVE);
                    org.setUpdatedAt(Instant.now());
                    return organizationRepository.save(org);
                })
                .then();
    }

    @Override
    public Flux<OrganizationWithAdminsResponse> getOrganizationsWithAdmins() {
        return organizationRepository.findAll().flatMap(organization ->
                userAuthClient.getAdminsByOrganizationId(organization.getOrganizationId())
                        .map(user -> AdminUserResponse.builder()
                                .userId(user.getId())
                                .name(user.getFirstName() + " " + user.getLastName())
                                .email(user.getEmail())
                                .status(user.getStatus())
                                .build())
                        .collectList()
                        .map(admins -> OrganizationWithAdminsResponse.builder()
                                .organizationId(organization.getOrganizationId())
                                .organizationCode(organization.getOrganizationCode())
                                .organizationName(organization.getOrganizationName())
                                .legalRepresentative(organization.getLegalRepresentative())
                                .address(organization.getAddress())
                                .phone(organization.getPhone())
                                .logo(organization.getLogo())
                                .status(organization.getStatus())
                                .createdAt(organization.getCreatedAt())
                                .updatedAt(organization.getUpdatedAt())
                                .admins(admins)
                                .build())
        );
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
                        .logo(org.getLogo()) // Devolver el logo
                        .status(org.getStatus())
                        .createdAt(org.getCreatedAt())
                        .updatedAt(org.getUpdatedAt())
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
