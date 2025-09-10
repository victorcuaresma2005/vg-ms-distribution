package pe.edu.vallegrande.vgmsorganizations.application.services.impl;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import pe.edu.vallegrande.vgmsorganizations.application.services.UserService;
import pe.edu.vallegrande.vgmsorganizations.application.services.ZoneService;
import pe.edu.vallegrande.vgmsorganizations.application.services.StreetService;
import pe.edu.vallegrande.vgmsorganizations.domain.enums.Constants;
import pe.edu.vallegrande.vgmsorganizations.domain.models.User;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.adapter.out.UserAuthClient;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.external.CreateAdminRequest;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.external.CreateAdminResponse;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.external.ValidateUserRequest;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.request.UserCreateRequest;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.response.UserResponse;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.exception.CustomException;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.repository.UserRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;

@Service
@Slf4j
public class UserServiceImpl implements UserService {

    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private UserAuthClient userAuthClient;
    
    @Autowired
    private ZoneService zoneService;
    
    @Autowired
    private StreetService streetService;


    @Override
    public Flux<User> getAll() {
        return userRepository.findAll()
                .doOnNext(user -> log.info("User retrieved: {}", user));
    }

    @Override
    public Flux<User> getAllActive() {
        return userRepository.findAllByStatus(Constants.ACTIVE.name());
    }

    @Override
    public Flux<User> getAllInactive() {
        return userRepository.findAllByStatus(Constants.INACTIVE.name());
    }

    @Override
    public Mono<User> getById(String id) {
        return userRepository.findById(id)
                .switchIfEmpty(Mono.error(new CustomException(
                        HttpStatus.NOT_FOUND.value(),
                        "User not found",
                        "The requested user with id " + id + " was not found")));
    }

    @Override
    public Mono<UserResponse> save(UserCreateRequest request) {
        log.info("Creating user with email: {}", request.getEmail());
        
        return userRepository.existsByEmail(request.getEmail())
                .flatMap(exists -> {
                    if (exists) {
                        return Mono.error(new CustomException(
                                HttpStatus.BAD_REQUEST.value(),
                                "Email already exists",
                                "The email " + request.getEmail() + " is already registered"));
                    }

                    // Validar que el usuario existe en MS-USERS antes de crear localmente
                    return userAuthClient.validateUserByEmail(request.getEmail())
                            .flatMap(validateResponse -> {
                                if (!validateResponse.isExists()) {
                                    log.warn("User not found in MS-USERS: {}", request.getEmail());
                                    return Mono.error(new CustomException(
                                            HttpStatus.BAD_REQUEST.value(),
                                            "User not found in authentication service",
                                            "The user " + request.getEmail() + " must exist in MS-USERS first"));
                                }

                                // Crear usuario local
                                User user = new User();
                                user.setName(request.getName()); // usa el helper method
                                user.setEmail(request.getEmail());
                                user.setPassword("temp_password"); // No tenemos password en el nuevo request
                                user.setCreatedAt(LocalDateTime.now());
                                user.setStatus(Constants.ACTIVE.name());

                                return userRepository.save(user)
                                        .map(savedUser -> {
                                            UserResponse response = new UserResponse();
                                            response.setUserId(savedUser.getUserId());
                                            response.setName(savedUser.getName());
                                            response.setEmail(savedUser.getEmail());
                                            response.setStatus(savedUser.getStatus());
                                            response.setCreatedAt(savedUser.getCreatedAt());
                                            response.setUpdatedAt(savedUser.getUpdatedAt());
                                            return response;
                                        });
                            })
                            .doOnError(error -> log.error("Error validating user in MS-USERS: {}", error.getMessage()));
                });
    }

    @Override
    public Mono<User> update(String id, User user) {
        return userRepository.findById(id)
                .switchIfEmpty(Mono.error(new CustomException(
                        HttpStatus.NOT_FOUND.value(),
                        "User not found",
                        "Cannot update non-existent user with id " + id)))
                .flatMap(existingUser -> {
                    existingUser.setName(user.getName());
                    existingUser.setEmail(user.getEmail());
                    existingUser.setUpdatedAt(LocalDateTime.now());
                    return userRepository.save(existingUser);
                });
    }

    @Override
    public Mono<Void> delete(String id) {
        return userRepository.findById(id)
                .switchIfEmpty(Mono.error(new CustomException(
                        HttpStatus.NOT_FOUND.value(),
                        "User not found",
                        "Cannot delete non-existent user with id " + id)))
                .flatMap(userRepository::delete);
    }

    @Override
    public Mono<User> activate(String id) {
        return changeStatus(id, Constants.ACTIVE.name());
    }

    @Override
    public Mono<User> deactivate(String id) {
        return changeStatus(id, Constants.INACTIVE.name());
    }

    private Mono<User> changeStatus(String id, String status) {
        return userRepository.findById(id)
                .switchIfEmpty(Mono.error(new CustomException(
                        HttpStatus.NOT_FOUND.value(),
                        "User not found",
                        "Cannot change status of non-existent user with id " + id)))
                .flatMap(user -> {
                    user.setStatus(status);
                    user.setUpdatedAt(LocalDateTime.now());
                    return userRepository.save(user);
                });
    }

    @Override
    public Mono<CreateAdminResponse> createAdmin(UserCreateRequest userRequest, String organizationId) {
        log.info("Creating admin user for organization {}: {}", organizationId, userRequest.getEmail());
        
        // Obtener la primera zona y calle de la organización para completar la request
        return zoneService.findByOrganizationId(organizationId)
                .next() // Tomar la primera zona
                .flatMap(zone -> 
                    streetService.findByZoneId(zone.getZoneId())
                            .next() // Tomar la primera calle
                            .map(street -> {
                                // Crear la solicitud con los datos reales del usuario
                                return CreateAdminRequest.builder()
                                        .firstName(userRequest.getFirstName())
                                        .lastName(userRequest.getLastName())
                                        .documentType(userRequest.getDocumentType())
                                        .documentNumber(userRequest.getDocumentNumber())
                                        .email(userRequest.getEmail())
                                        .phone(userRequest.getPhone())
                                        .address(userRequest.getAddress())
                                        .organizationId(organizationId)
                                        .streetId(street.getStreetId()) // ID real de la calle
                                        .zoneId(zone.getZoneId()) // ID real de la zona
                                        .roles(userRequest.getRoles() != null ? userRequest.getRoles() : java.util.Arrays.asList("ADMIN"))
                                        .build();
                            })
                            .switchIfEmpty(Mono.fromSupplier(() -> {
                                // Si no hay calles, usar solo la zona real
                                return CreateAdminRequest.builder()
                                        .firstName(userRequest.getFirstName())
                                        .lastName(userRequest.getLastName())
                                        .documentType(userRequest.getDocumentType())
                                        .documentNumber(userRequest.getDocumentNumber())
                                        .email(userRequest.getEmail())
                                        .phone(userRequest.getPhone())
                                        .address(userRequest.getAddress())
                                        .organizationId(organizationId)
                                        .streetId("pending") // Marcador para calle pendiente
                                        .zoneId(zone.getZoneId()) // ID real de la zona
                                        .roles(userRequest.getRoles() != null ? userRequest.getRoles() : java.util.Arrays.asList("ADMIN"))
                                        .build();
                            }))
                )
                .switchIfEmpty(Mono.fromSupplier(() -> {
                    // Si no hay zonas, crear con organización solamente
                    log.warn("No zones found for organization {}, creating admin without zone/street", organizationId);
                    return CreateAdminRequest.builder()
                            .firstName(userRequest.getFirstName())
                            .lastName(userRequest.getLastName())
                            .documentType(userRequest.getDocumentType())
                            .documentNumber(userRequest.getDocumentNumber())
                            .email(userRequest.getEmail())
                            .phone(userRequest.getPhone())
                            .address(userRequest.getAddress())
                            .organizationId(organizationId)
                            .streetId("pending")
                            .zoneId("pending")
                            .roles(userRequest.getRoles() != null ? userRequest.getRoles() : java.util.Arrays.asList("ADMIN"))
                            .build();
                }))
                .doOnNext(request -> {
                    log.info("Sending CreateAdminRequest to MS-USERS: firstName={}, lastName={}, email={}, documentType={}, documentNumber={}, phone={}, address={}, organizationId={}, zoneId={}, streetId={}, roles={}", 
                            request.getFirstName(), request.getLastName(), request.getEmail(), 
                            request.getDocumentType(), request.getDocumentNumber(), request.getPhone(), 
                            request.getAddress(), request.getOrganizationId(), request.getZoneId(), 
                            request.getStreetId(), request.getRoles());
                })
                .flatMap(request -> userAuthClient.createAdmin(request, organizationId))
                .doOnSuccess(response -> log.info("Admin user created successfully in MS-USERS: {}", response.getUserId()))
                .doOnError(error -> log.error("Error creating admin user in MS-USERS: {}", error.getMessage()));
    }
    // Removed helper methods as we now use firstName/lastName directly
}