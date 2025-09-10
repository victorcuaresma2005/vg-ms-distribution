package pe.edu.vallegrande.vgmsorganizations.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.edu.vallegrande.vgmsorganizations.application.services.impl.ZoneServiceImpl;
import pe.edu.vallegrande.vgmsorganizations.domain.models.Zone;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.request.ZoneRequest;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.response.ZoneResponse;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.exception.CustomException;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.repository.ZoneRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ZoneServiceImplTest {

    @Mock
    private ZoneRepository zoneRepository;

    @InjectMocks
    private ZoneServiceImpl zoneService;

    @Test
    void create_shouldGenerateCodeAndSave() {
        System.out.println("Ejecutando: zone create_shouldGenerateCodeAndSave");
        when(zoneRepository.findFirstByOrderByZoneCodeDesc()).thenReturn(Mono.just(Zone.builder().zoneCode("ZN0009").build()));
        ZoneRequest request = new ZoneRequest();
        request.setOrganizationId("org-1");
        request.setZoneName("Zona Test");
        request.setDescription("Desc");

        when(zoneRepository.save(any(Zone.class))).thenAnswer(inv -> {
            Zone z = inv.getArgument(0);
            z.setZoneId("z-1");
            z.setCreatedAt(Instant.now());
            return Mono.just(z);
        });

        StepVerifier.create(zoneService.create(request))
                .expectNextMatches(resp -> resp.getZoneCode().equals("ZN0010") && resp.getZoneName().equals("Zona Test"))
                .verifyComplete();
    }

    @Test
    void findById_shouldErrorWhenNotFound() {
        System.out.println("Ejecutando: zone findById_shouldErrorWhenNotFound");
        when(zoneRepository.findById("x")).thenReturn(Mono.empty());

        StepVerifier.create(zoneService.findById("x"))
                .expectErrorSatisfies(err -> assertTrue(err instanceof CustomException))
                .verify();
    }

    @Test
    void update_shouldKeepCodeAndUpdateFields() {
        System.out.println("Ejecutando: zone update_shouldKeepCodeAndUpdateFields");
        Zone existing = Zone.builder().zoneId("z1").organizationId("org-1").zoneCode("ZN0007").zoneName("Z").description("D").status("ACTIVE").build();
        when(zoneRepository.findById("z1")).thenReturn(Mono.just(existing));
        when(zoneRepository.save(any(Zone.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        ZoneRequest req = new ZoneRequest();
        req.setOrganizationId("org-2");
        req.setZoneName("Z2");
        req.setDescription("D2");

        StepVerifier.create(zoneService.update("z1", req))
                .expectNextMatches(resp -> resp.getZoneCode().equals("ZN0007") && resp.getZoneName().equals("Z2"))
                .verifyComplete();
    }

    @Test
    void delete_shouldSetInactive() {
        System.out.println("Ejecutando: zone delete_shouldSetInactive");
        Zone existing = Zone.builder().zoneId("z1").zoneCode("ZN0001").status("ACTIVE").build();
        when(zoneRepository.findById("z1")).thenReturn(Mono.just(existing));
        when(zoneRepository.save(any(Zone.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(zoneService.delete("z1")).verifyComplete();
    }
} 