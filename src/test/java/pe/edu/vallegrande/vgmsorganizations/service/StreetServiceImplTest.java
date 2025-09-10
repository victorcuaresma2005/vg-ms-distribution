package pe.edu.vallegrande.vgmsorganizations.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.edu.vallegrande.vgmsorganizations.application.services.impl.StreetServiceImpl;
import pe.edu.vallegrande.vgmsorganizations.domain.models.Street;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.request.StreetRequest;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.exception.CustomException;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.repository.StreetRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StreetServiceImplTest {

    @Mock
    private StreetRepository streetRepository;

    @InjectMocks
    private StreetServiceImpl streetService;

    @Test
    void create_shouldGenerateCodeAndSave() {
        System.out.println("Ejecutando: street create_shouldGenerateCodeAndSave");
        when(streetRepository.findFirstByOrderByStreetCodeDesc()).thenReturn(Mono.just(Street.builder().streetCode("CAL009").build()));
        StreetRequest request = new StreetRequest();
        request.setZoneId("z1");
        request.setStreetName("Av Test");
        request.setStreetType("AVENIDA");

        when(streetRepository.save(any(Street.class))).thenAnswer(inv -> {
            Street s = inv.getArgument(0);
            s.setStreetId("s1");
            s.setCreatedAt(Instant.now());
            return Mono.just(s);
        });

        StepVerifier.create(streetService.create(request))
                .expectNextMatches(resp -> resp.getStreetCode().equals("CAL010") && resp.getStreetName().equals("Av Test"))
                .verifyComplete();
    }

    @Test
    void findById_shouldErrorWhenNotFound() {
        System.out.println("Ejecutando: street findById_shouldErrorWhenNotFound");
        when(streetRepository.findById("x")).thenReturn(Mono.empty());
        StepVerifier.create(streetService.findById("x"))
                .expectErrorSatisfies(err -> assertTrue(err instanceof CustomException))
                .verify();
    }

    @Test
    void update_shouldKeepCodeAndUpdateFields() {
        System.out.println("Ejecutando: street update_shouldKeepCodeAndUpdateFields");
        Street existing = Street.builder().streetId("s1").zoneId("z1").streetCode("CAL007").streetName("A").streetType("AV").status("ACTIVE").build();
        when(streetRepository.findById("s1")).thenReturn(Mono.just(existing));
        when(streetRepository.save(any(Street.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StreetRequest req = new StreetRequest();
        req.setZoneId("z2");
        req.setStreetName("B");
        req.setStreetType("JR");

        StepVerifier.create(streetService.update("s1", req))
                .expectNextMatches(resp -> resp.getStreetCode().equals("CAL007") && resp.getStreetName().equals("B"))
                .verifyComplete();
    }

    @Test
    void delete_shouldSetInactive() {
        System.out.println("Ejecutando: street delete_shouldSetInactive");
        Street existing = Street.builder().streetId("s1").streetCode("CAL001").status("ACTIVE").build();
        when(streetRepository.findById("s1")).thenReturn(Mono.just(existing));
        when(streetRepository.save(any(Street.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(streetService.delete("s1")).verifyComplete();
    }
} 