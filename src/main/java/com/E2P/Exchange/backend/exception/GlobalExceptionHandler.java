package com.E2P.Exchange.backend.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.WebRequest; // Asegúrate de que esta importación sea necesaria o elimínala si no se usa.

import java.time.LocalDateTime; // Asegúrate de que esta importación sea necesaria o elimínala si no se usa.
import java.util.HashMap;
import java.util.Map;
// import java.util.stream.Collectors; // No se usa en el código proporcionado, puedes eliminarlo.


@ControllerAdvice
public class GlobalExceptionHandler { // <-- Abre la llave de la clase GlobalExceptionHandler

    // Maneja excepciones de validación de @Valid
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidationExceptions(
            MethodArgumentNotValidException ex) {
        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(error ->
                errors.put(error.getField(), error.getDefaultMessage()));
        return new ResponseEntity<>(errors, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(UserAlreadyExistsException.class)
    public ResponseEntity<ErrorResponse> handleUserAlreadyExistsException(UserAlreadyExistsException ex) {
        ErrorResponse errorResponse = new ErrorResponse(HttpStatus.CONFLICT.value(), ex.getMessage());
        return new ResponseEntity<>(errorResponse, HttpStatus.CONFLICT);
    }

    @ExceptionHandler(BlockchainApiException.class)
    public ResponseEntity<ErrorResponse> handleBlockchainApiException(BlockchainApiException ex) {
        ErrorResponse errorResponse = new ErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR.value(), "Error al interactuar con el servicio de blockchain: " + ex.getMessage());
        return new ResponseEntity<>(errorResponse, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @ExceptionHandler(UnsupportedTransactionTypeException.class)
    public ResponseEntity<ErrorResponse> handleUnsupportedTransactionTypeException(UnsupportedTransactionTypeException ex) {
        ErrorResponse errorResponse = new ErrorResponse(HttpStatus.BAD_REQUEST.value(), ex.getMessage());
        return new ResponseEntity<>(errorResponse, HttpStatus.BAD_REQUEST);
    }
    @ExceptionHandler(InvalidBlockchainResponseException.class)
    public ResponseEntity<ErrorResponse> handleInvalidBlockchainResponseException(InvalidBlockchainResponseException ex) {
        // Un 500 Internal Server Error es adecuado si es un problema de formato de respuesta
        // de un servicio externo que no esperabas.
        ErrorResponse errorResponse = new ErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR.value(), "Respuesta inválida del servicio de blockchain: " + ex.getMessage());
        return new ResponseEntity<>(errorResponse, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @ExceptionHandler(UnsupportedBlockchainOrCurrencyException.class)
    public ResponseEntity<ErrorResponse> handleUnsupportedBlockchainOrCurrencyException(UnsupportedBlockchainOrCurrencyException ex) {
        // Un 400 Bad Request es apropiado, ya que el cliente intentó una operación
        // con una blockchain/moneda que tu sistema no soporta.
        ErrorResponse errorResponse = new ErrorResponse(HttpStatus.BAD_REQUEST.value(), ex.getMessage());
        return new ResponseEntity<>(errorResponse, HttpStatus.BAD_REQUEST);
    }// <-- ¡Faltaba esta llave de cierre para este método! Ahora la añadimos.

    // --- CLASE ANIDADA PARA LA RESPUESTA DE ERROR ---
    // ... (Tu clase ErrorResponse) ...
    public static class ErrorResponse { // <-- Abre la llave de la clase anidada ErrorResponse
        private int status;
        private String message;

        public ErrorResponse(int status, String message) {
            this.status = status;
            this.message = message;
        }

        public int getStatus() { return status; }
        public void setStatus(int status) { this.status = status; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
    } // <-- Cierra la llave de la clase anidada ErrorResponse

    // --- MANEJO GENÉRICO DE OTRAS EXCEPCIONES ---
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleGlobalException(
            Exception ex, WebRequest request) {
        Map<String, String> errors = new HashMap<>();
        errors.put("message", "An unexpected error occurred: " + ex.getMessage());
        errors.put("details", request.getDescription(false));
        return new ResponseEntity<>(errors, HttpStatus.INTERNAL_SERVER_ERROR);
    }

} // <-- Cierra la llave de la clase GlobalExceptionHandler (había llaves extras al final)

/*
    Comentarios de código que estaban fuera de contexto o comentados:

    // Puedes crear excepciones personalizadas como esta en tu AuthenticationService
    // @ExceptionHandler(UserAlreadyExistsException.class)
    // public ResponseEntity<ErrorResponse> handleUserAlreadyExists(UserAlreadyExistsException ex, WebRequest request) {
    //     ErrorResponse errorResponse = new ErrorResponse(LocalDateTime.now(), HttpStatus.CONFLICT.value(), ex.getMessage(), request.getDescription(false));
    //     return new ResponseEntity<>(errorResponse, HttpStatus.CONFLICT);
    // }

    // Puedes crear una clase ErrorResponse para respuestas estandarizadas
    // @Data // Lombok
    // @AllArgsConstructor // Lombok
    // public class ErrorResponse {
    //     private LocalDateTime timestamp;
    //     private int status;
    //     private String message;
    //     private String path;
    // }
*/
