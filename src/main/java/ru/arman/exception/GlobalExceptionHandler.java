package ru.arman.exception;

import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.net.URI;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler({ProfileNotFoundException.class,
            CustomerContactNotFoundException.class,
            CustomerAddressNotFoundException.class,
            ContactChangeNotFoundException.class})
    public ProblemDetail handleResourceNotFound(
            RuntimeException exception,
            HttpServletRequest request
    ) {
        return createProblemDetail(
                HttpStatus.NOT_FOUND,
                exception.getMessage(),
                request
        );
    }

    @ExceptionHandler(ProfileAlreadyExistsException.class)
    public ProblemDetail handleProfileAlreadyExists(
            ProfileAlreadyExistsException exception,
            HttpServletRequest request
    ) {
        return createProblemDetail(
                HttpStatus.CONFLICT,
                exception.getMessage(),
                request
        );
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidationException(
            MethodArgumentNotValidException exception,
            HttpServletRequest request
    ) {
        ProblemDetail problem = createProblemDetail(
                HttpStatus.BAD_REQUEST,
                "Ошибка валидации запроса",
                request
        );

        Map<String, String> fieldErrors = new LinkedHashMap<>();

        for (FieldError error : exception.getBindingResult().getFieldErrors()) {
            fieldErrors.putIfAbsent(
                    error.getField(),
                    error.getDefaultMessage()
            );
        }

        problem.setProperty("fieldErrors", fieldErrors);

        return problem;
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail handleTypeMismatch(
            MethodArgumentTypeMismatchException exception,
            HttpServletRequest request
    ) {
        String message;

        if (exception.getRequiredType() != null
                && exception.getRequiredType().equals(java.util.UUID.class)) {
            message = "Параметр '%s' должен содержать корректный UUID"
                    .formatted(exception.getName());
        } else {
            message = "Параметр '%s' имеет недопустимое значение"
                    .formatted(exception.getName());
        }

        return createProblemDetail(
                HttpStatus.BAD_REQUEST,
                message,
                request
        );
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ProblemDetail handleOptimisticLockingFailure(
            OptimisticLockingFailureException exception,
            HttpServletRequest request
    ) {
        return createProblemDetail(
                HttpStatus.CONFLICT,
                "Профиль был изменён другим запросом. Обновите данные и повторите операцию",
                request
        );
    }

    @ExceptionHandler(EntityNotFoundException.class)
    public ProblemDetail handleEntityNotFoundException(
            EntityNotFoundException exception,
            HttpServletRequest request
    ) {
        return createProblemDetail(
                HttpStatus.NOT_FOUND,
                exception.getMessage(),
                request
        );
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleIllegalArgumentException(
            IllegalArgumentException exception,
            HttpServletRequest request
    ) {
        return createProblemDetail(
                HttpStatus.BAD_REQUEST,
                exception.getMessage(),
                request
        );
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleDataIntegrityViolation(
            DataIntegrityViolationException exception,
            HttpServletRequest request
    ) {
        Throwable cause = exception;

        while (cause != null) {
            if (cause instanceof ConstraintViolationException violationException) {
                String constraintName = violationException.getConstraintName();

                if ("uk_customer_profiles_customer_id".equals(constraintName)) {
                    return createProblemDetail(
                            HttpStatus.CONFLICT,
                            "Профиль клиента уже существует",
                            request
                    );
                }
                if ("uk_customer_contacts_primary".equals(constraintName)) {
                    return createProblemDetail(
                            HttpStatus.CONFLICT,
                            "Основной контакт этого типа уже существует",
                            request
                    );
                }
                if ("uk_customer_addresses_primary".equals(constraintName)) {
                    return createProblemDetail(
                            HttpStatus.CONFLICT,
                            "Основной адрес этого типа уже существует",
                            request
                    );
                }

                if ("uk_contact_change_requests_active".equals(constraintName)) {
                    return createProblemDetail(
                            HttpStatus.CONFLICT,
                            "У контакта уже есть активная заявка на изменение",
                            request
                    );
                }
            }

            cause = cause.getCause();
        }

        return createProblemDetail(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Ошибка целостности данных",
                request
        );
    }

    private ProblemDetail createProblemDetail(
            HttpStatus status,
            String detail,
            HttpServletRequest request
    ) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                status,
                detail
        );

        problem.setTitle(status.getReasonPhrase());
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("timestamp", Instant.now());

        return problem;
    }
}