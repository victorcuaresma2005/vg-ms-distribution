package pe.edu.vallegrande.vgmsorganizations.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.edu.vallegrande.vgmsorganizations.application.services.impl.OrganizationServiceImpl;
import pe.edu.vallegrande.vgmsorganizations.domain.enums.Constants;
import pe.edu.vallegrande.vgmsorganizations.domain.models.Organization;
import pe.edu.vallegrande.vgmsorganizations.domain.models.Street;
import pe.edu.vallegrande.vgmsorganizations.domain.models.Zone;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.request.OrganizationRequest;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.response.OrganizationResponse;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.repository.OrganizationRepository;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.repository.StreetRepository;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.repository.ZoneRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrganizationServiceImplTest {

    @Mock
    private OrganizationRepository organizationRepository;
    @Mock
    private ZoneRepository zoneRepository;
    @Mock
    private StreetRepository streetRepository;

    @InjectMocks
    private OrganizationServiceImpl organizationService;

    private Organization baseOrg;

    @BeforeEach
    void setUp() {
        baseOrg = Organization.builder()
                .organizationId("org-1")
                .organizationCode("JASS009")
                .organizationName("Org 1")
                .legalRepresentative("Rep 1")
                .address("Dir 1")
                .phone("999")
                .status(Constants.ACTIVE)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
    }

    @ParameterizedTest
    @CsvSource({
        "Org Test 1, Rep Test 1, Address 1, 123456789",
        "Org Test 2, Rep Test 2, Address 2, 987654321",
        "Org Test 3, Rep Test 3, Address 3, 555555555"
    })
    void create_shouldGenerateNextCodeAndSave_withDifferentInputs(String orgName, String legalRep, String address, String phone) {
        System.out.println("Ejecutando: create_shouldGenerateNextCodeAndSave_withDifferentInputs");
        OrganizationRequest request = new OrganizationRequest();
        request.setOrganizationName(orgName);
        request.setLegalRepresentative(legalRep);
        request.setAddress(address);
        request.setPhone(phone);

        Organization last = baseOrg;
        when(organizationRepository.findAll()).thenReturn(Flux.just(last));

        Organization saved = Organization.builder()
                .organizationId("org-2")
                .organizationCode("JASS010")
                .organizationName(request.getOrganizationName())
                .legalRepresentative(request.getLegalRepresentative())
                .address(request.getAddress())
                .phone(request.getPhone())
                .status(Constants.ACTIVE)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        when(organizationRepository.save(any(Organization.class))).thenReturn(Mono.just(saved));

        Mono<OrganizationResponse> result = organizationService.create(request);

        StepVerifier.create(result)
                .expectNextMatches(resp -> "JASS010".equals(resp.getOrganizationCode()) &&
                        request.getOrganizationName().equals(resp.getOrganizationName()))
                .verifyComplete();
    }

    @Test
    void create_shouldGenerateNextCodeAndSave() {
        System.out.println("Ejecutando: create_shouldGenerateNextCodeAndSave");
        OrganizationRequest request = new OrganizationRequest();
        request.setOrganizationName("Nueva Org");
        request.setLegalRepresentative("Nuevo Rep");
        request.setAddress("Nueva Dir");
        request.setPhone("123");

        Organization last = baseOrg;
        when(organizationRepository.findAll()).thenReturn(Flux.just(last));

        Organization saved = Organization.builder()
                .organizationId("org-2")
                .organizationCode("JASS010")
                .organizationName(request.getOrganizationName())
                .legalRepresentative(request.getLegalRepresentative())
                .address(request.getAddress())
                .phone(request.getPhone())
                .status(Constants.ACTIVE)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        when(organizationRepository.save(any(Organization.class))).thenReturn(Mono.just(saved));

        Mono<OrganizationResponse> result = organizationService.create(request);

        StepVerifier.create(result)
                .expectNextMatches(resp -> "JASS010".equals(resp.getOrganizationCode()) &&
                        request.getOrganizationName().equals(resp.getOrganizationName()))
                .verifyComplete();
    }

    @Test
    void findAll_shouldMapNestedZonesAndStreets() {
        System.out.println("Ejecutando: findAll_shouldMapNestedZonesAndStreets");
        when(organizationRepository.findAllByStatus(Constants.ACTIVE))
                .thenReturn(Flux.just(baseOrg));

        Zone zone = Zone.builder()
                .zoneId("z1")
                .organizationId(baseOrg.getOrganizationId())
                .zoneCode("ZN0001")
                .zoneName("Zona 1")
                .description("Desc")
                .status("ACTIVE")
                .createdAt(Instant.now())
                .build();
        when(zoneRepository.findAllByOrganizationId(baseOrg.getOrganizationId()))
                .thenReturn(Flux.just(zone));

        Street street = Street.builder()
                .streetId("s1")
                .zoneId("z1")
                .streetCode("CAL001")
                .streetName("Av 1")
                .streetType("AVENIDA")
                .status("ACTIVE")
                .createdAt(Instant.now())
                .build();
        when(streetRepository.findAllByZoneId("z1")).thenReturn(Flux.just(street));

        StepVerifier.create(organizationService.findAll())
                .expectNextMatches(resp -> resp.getZones() != null && !resp.getZones().isEmpty()
                        && resp.getZones().get(0).getStreets() != null
                        && !resp.getZones().get(0).getStreets().isEmpty())
                .verifyComplete();
    }

    @Test
    void update_shouldKeepCodeAndModifyFields() {
        System.out.println("Ejecutando: update_shouldKeepCodeAndModifyFields");
        when(organizationRepository.findById("org-1")).thenReturn(Mono.just(baseOrg));

        Organization updated = Organization.builder()
                .organizationId(baseOrg.getOrganizationId())
                .organizationCode(baseOrg.getOrganizationCode())
                .organizationName("Modificada")
                .legalRepresentative(baseOrg.getLegalRepresentative())
                .address(baseOrg.getAddress())
                .phone(baseOrg.getPhone())
                .status(baseOrg.getStatus())
                .createdAt(baseOrg.getCreatedAt())
                .updatedAt(Instant.now())
                .build();
        when(organizationRepository.save(any(Organization.class))).thenReturn(Mono.just(updated));
        when(zoneRepository.findAllByOrganizationId(baseOrg.getOrganizationId())).thenReturn(Flux.empty());

        OrganizationRequest req = new OrganizationRequest();
        req.setOrganizationName("Modificada");
        req.setLegalRepresentative("Rep");
        req.setAddress("Dir");
        req.setPhone("111");

        StepVerifier.create(organizationService.update("org-1", req))
                .expectNextMatches(resp -> "JASS009".equals(resp.getOrganizationCode())
                        && "Modificada".equals(resp.getOrganizationName()))
                .verifyComplete();
    }

    @Test
    void delete_shouldSoftDeleteAndComplete() {
        System.out.println("Ejecutando: delete_shouldSoftDeleteAndComplete");
        when(organizationRepository.findById("org-1")).thenReturn(Mono.just(baseOrg));
        when(organizationRepository.save(any(Organization.class)))
                .thenAnswer(inv -> Mono.just(((Organization) inv.getArgument(0))));

        StepVerifier.create(organizationService.delete("org-1"))
                .verifyComplete();
    }
}