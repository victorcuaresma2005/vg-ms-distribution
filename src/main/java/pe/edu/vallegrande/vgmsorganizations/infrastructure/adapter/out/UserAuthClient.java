package pe.edu.vallegrande.vgmsorganizations.infrastructure.adapter.out;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.ErrorMessage;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.external.CreateAdminRequest;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.external.CreateAdminResponse;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.external.ValidateUserRequest;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.external.ValidateUserResponse;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.external.msusers.ApiResponse;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.external.msusers.MsUsersUserCreationResponse;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.dto.external.msusers.MsUsersUserInfo;
import pe.edu.vallegrande.vgmsorganizations.infrastructure.exception.CustomException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.util.List;

/**
 * Cliente para comunicarse con el microservicio MS-USERS
 * Maneja las operaciones de creación de administradores y validación de usuarios
 */
@Component
@Slf4j
public class UserAuthClient {

    private final WebClient webClient;
    
    @Value("${microservices.users.endpoints.create-admin}")
    private String createAdminEndpoint;
    
    @Value("${microservices.users.endpoints.validate}")
    private String validateEndpoint;

    public UserAuthClient(@Qualifier("msUsersWebClient") WebClient webClient) {
        this.webClient = webClient;
    }

    public Flux<MsUsersUserInfo> getAdminsByOrganizationId(String organizationId) {
        String url = "https://lab.vallegrande.edu.pe/jass/ms-users/internal/organizations/" + organizationId + "/admins";
        return webClient
                .get()
                .uri(url)
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<ApiResponse<List<MsUsersUserInfo>>>() {})
                .flatMapMany(apiResponse -> {
                    if (apiResponse.isSuccess() && apiResponse.getData() != null) {
                        return Flux.fromIterable(apiResponse.getData());
                    } else {
                        return Flux.empty();
                    }
                });
    }

    /**
     * Crea un usuario administrador en el servicio MS-USERS
     * 
     * @param request Datos del administrador a crear
     * @param organizationId ID de la organización
     * @return Respuesta con los datos del administrador creado
     */
    public Mono<CreateAdminResponse> createAdmin(CreateAdminRequest request, String organizationId) {
        log.debug("Creating admin user in MS-USERS: {}", request.getEmail());
        
        // Construir la URL con el organizationId
        String url = createAdminEndpoint.replace("{organizationId}", organizationId);
        log.debug("Calling MS-USERS with endpoint: {}", url);
        
        return webClient
                .post()
                .uri(url)
                .bodyValue(request)
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<ApiResponse<MsUsersUserCreationResponse>>() {})
                .flatMap(apiResponse -> {
                    if (apiResponse != null && apiResponse.isSuccess() && apiResponse.getData() != null) {
                        MsUsersUserCreationResponse userCreationData = apiResponse.getData();
                        MsUsersUserInfo userInfo = userCreationData.getUserInfo();

                        // La condición de éxito ahora verifica si userInfo tiene un ID (id o userCode)
                        if (userInfo != null && (userInfo.getId() != null || userInfo.getUserCode() != null)) {
                            String userIdToUse = userInfo.getId() != null ? userInfo.getId() : userInfo.getUserCode();
                            log.debug("Admin user created successfully in MS-USERS: id={}, email={}",
                                    userIdToUse, userInfo.getEmail());

                            return Mono.just(CreateAdminResponse.builder()
                                    .userId(userIdToUse)
                                    .name(userInfo.getName())
                                    .email(userInfo.getEmail())
                                    .success(apiResponse.isSuccess())
                                    .message(apiResponse.getMessage())
                                    .build());
                        } else {
                            // Si API response es success pero userInfo o un ID válido (id/userCode) es null
                            log.error("MS-USERS returned success but missing user info or a valid ID (id/userCode): {}", apiResponse);
                            return Mono.error(new CustomException(
                                    HttpStatus.INTERNAL_SERVER_ERROR.value(),
                                    "Error from MS-USERS",
                                    "MS-USERS returned success but missing user info or a valid ID (id/userCode)."));
                        }
                    } else {
                        // Si API response no es success o data es null
                        log.error("MS-USERS returned failure or null data: {}", apiResponse);
                        String errorMessage = "MS-USERS returned failure.";
                        String errorDetails = "No details available.";
                        HttpStatus httpStatus = HttpStatus.BAD_REQUEST; // Default

                        if (apiResponse != null) {
                            if (apiResponse.getMessage() != null) {
                                errorMessage = apiResponse.getMessage();
                            }
                            if (apiResponse.getError() != null) {
                                if (apiResponse.getError().getMessage() != null) {
                                    errorDetails = apiResponse.getError().getMessage();
                                }
                                if (apiResponse.getError().getErrorCode() != 0) {
                                    try {
                                        httpStatus = HttpStatus.valueOf(apiResponse.getError().getErrorCode());
                                    } catch (IllegalArgumentException e) {
                                        log.warn("Invalid HTTP status code from MS-USERS: {}", apiResponse.getError().getErrorCode());
                                        httpStatus = HttpStatus.INTERNAL_SERVER_ERROR; // Fallback
                                    }
                                }
                            }
                        }

                        return Mono.error(new CustomException(
                                httpStatus.value(),
                                errorMessage,
                                errorDetails));
                    }
                })
                .doOnError(error -> {
                    log.error("Error creating admin user: {}", error.getMessage(), error);
                })
                .onErrorResume(WebClientResponseException.class, ex -> {
                    log.error("WebClient error - Status: {}, Response: {}",
                            ex.getStatusCode(), ex.getResponseBodyAsString());
                    return Mono.error(this.mapWebClientException(ex));
                })
                .onErrorResume(Exception.class, ex -> {
                    log.error("General error creating admin user: {}", ex.getMessage(), ex);
                    return Mono.error(new CustomException(
                            HttpStatus.INTERNAL_SERVER_ERROR.value(),
                            "Error communicating with MS-USERS",
                            "Failed to create admin user: " + ex.getMessage()));
                });
    }

    /**
     * Valida la existencia de un usuario en el servicio MS-USERS
     * 
     * @param request Datos del usuario a validar
     * @return Respuesta con el resultado de la validación
     */
    public Mono<ValidateUserResponse> validateUser(ValidateUserRequest request) {
        log.debug("Validating user in MS-USERS: {}", request.getEmail());
        
        return webClient
                .post()
                .uri(validateEndpoint)
                .bodyValue(request)
                .retrieve()
                .bodyToMono(ValidateUserResponse.class)
                .doOnSuccess(response -> log.debug("User validation completed: exists={}", response.isExists()))
                .doOnError(error -> log.error("Error validating user: {}", error.getMessage()))
                .retryWhen(Retry.backoff(3, Duration.ofSeconds(1))
                        .filter(throwable -> !(throwable instanceof WebClientResponseException.BadRequest)))
                .onErrorMap(WebClientResponseException.class, this::mapWebClientException)
                .onErrorMap(Exception.class, ex -> new CustomException(
                        HttpStatus.INTERNAL_SERVER_ERROR.value(),
                        "Error communicating with MS-USERS",
                        "Failed to validate user: " + ex.getMessage()));
    }

    /**
     * Valida la existencia de un usuario por email
     * 
     * @param email Email del usuario a validar
     * @return Respuesta con el resultado de la validación
     */
    public Mono<ValidateUserResponse> validateUserByEmail(String email) {
        ValidateUserRequest request = new ValidateUserRequest();
        request.setEmail(email);
        return validateUser(request);
    }

    /**
     * Valida la existencia de un usuario por ID
     * 
     * @param userId ID del usuario a validar
     * @return Respuesta con el resultado de la validación
     */
    public Mono<ValidateUserResponse> validateUserById(String userId) {
        ValidateUserRequest request = new ValidateUserRequest();
        request.setUserId(userId);
        return validateUser(request);
    }

    /**
     * Mapea las excepciones de WebClient a excepciones personalizadas
     * 
     * @param ex Excepción de WebClient
     * @return Excepción personalizada mapeada
     */
    private CustomException mapWebClientException(WebClientResponseException ex) {
        String errorMessage = "MS-USERS service error";
        
        switch (ex.getStatusCode().value()) {
            case 400:
                errorMessage = "Bad request to MS-USERS service";
                break;
            case 404:
                errorMessage = "MS-USERS service endpoint not found";
                break;
            case 500:
                errorMessage = "MS-USERS service internal error";
                break;
            case 503:
                errorMessage = "MS-USERS service unavailable";
                break;
            default:
                errorMessage = "MS-USERS service returned error: " + ex.getStatusCode();
        }
        
        return new CustomException(
                ex.getStatusCode().value(),
                errorMessage,
                ex.getResponseBodyAsString());
    }
}