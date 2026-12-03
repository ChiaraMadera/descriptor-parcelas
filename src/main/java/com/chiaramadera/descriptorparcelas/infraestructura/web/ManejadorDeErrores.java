package com.chiaramadera.descriptorparcelas.infraestructura.web;

import com.chiaramadera.descriptorparcelas.aplicacion.FormatoNoSoportadoException;
import com.chiaramadera.descriptorparcelas.aplicacion.puertos.LectorNoDisponibleException;
import com.chiaramadera.descriptorparcelas.aplicacion.puertos.PlanoInvalidoException;
import com.chiaramadera.descriptorparcelas.infraestructura.web.dto.ErrorDto;
import java.lang.System.Logger.Level;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

/**
 * Traduce las excepciones a errores JSON con un código fijo y un mensaje en español, sin términos técnicos (diseño 06).
 */
@RestControllerAdvice
public class ManejadorDeErrores {

    static final String FORMATO_NO_SOPORTADO = "FORMATO_NO_SOPORTADO";
    static final String ARCHIVO_INVALIDO = "ARCHIVO_INVALIDO";
    static final String ARCHIVO_MUY_GRANDE = "ARCHIVO_MUY_GRANDE";
    static final String DATOS_INVALIDOS = "DATOS_INVALIDOS";
    static final String LECTOR_NO_DISPONIBLE = "LECTOR_NO_DISPONIBLE";
    static final String ERROR_INTERNO = "ERROR_INTERNO";

    private static final System.Logger LOG = System.getLogger(ManejadorDeErrores.class.getName());
    private static final String FALTA_EL_ARCHIVO = "Falta el archivo del plano.";

    @ExceptionHandler(FormatoNoSoportadoException.class)
    ResponseEntity<ErrorDto> formatoNoSoportado(FormatoNoSoportadoException e) {
        return error(HttpStatus.BAD_REQUEST, FORMATO_NO_SOPORTADO, e.getMessage(), List.of());
    }

    @ExceptionHandler(PlanoInvalidoException.class)
    ResponseEntity<ErrorDto> planoInvalido(PlanoInvalidoException e) {
        return error(HttpStatus.BAD_REQUEST, ARCHIVO_INVALIDO, e.getMessage(), List.of());
    }

    /** Falta en esta PC el programa que lee el formato (el conversor de DWG): no es culpa del archivo. */
    @ExceptionHandler(LectorNoDisponibleException.class)
    ResponseEntity<ErrorDto> lectorNoDisponible(LectorNoDisponibleException e) {
        return error(HttpStatus.SERVICE_UNAVAILABLE, LECTOR_NO_DISPONIBLE, e.getMessage(), List.of());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ResponseEntity<ErrorDto> archivoMuyGrande(MaxUploadSizeExceededException e) {
        return error(
                HttpStatus.CONTENT_TOO_LARGE,
                ARCHIVO_MUY_GRANDE,
                "El archivo pesa más de 20 MB. Revisá que sea el plano correcto.",
                List.of());
    }

    /** Pedido sin el archivo, o que no es un formulario con archivos. */
    @ExceptionHandler({MissingServletRequestPartException.class, MultipartException.class})
    ResponseEntity<ErrorDto> faltaElArchivo(Exception e) {
        return error(HttpStatus.BAD_REQUEST, DATOS_INVALIDOS, FALTA_EL_ARCHIVO, List.of("archivo"));
    }

    /** Datos que no cumplen las validaciones de los DTO: se listan los campos con su problema. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ErrorDto> datosInvalidos(MethodArgumentNotValidException e) {
        List<String> campos = e.getBindingResult().getFieldErrors().stream()
                .map(ManejadorDeErrores::describir)
                .sorted()
                .toList();
        return error(HttpStatus.BAD_REQUEST, DATOS_INVALIDOS, "Faltan datos o hay datos inválidos.", campos);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ErrorDto> jsonIlegible(HttpMessageNotReadableException e) {
        return error(
                HttpStatus.BAD_REQUEST,
                DATOS_INVALIDOS,
                "Los datos enviados no tienen el formato esperado.",
                List.of());
    }

    /** El modelo rechaza la parcela (por ejemplo, vértices repetidos); sus mensajes ya están en español. */
    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<ErrorDto> parcelaInvalida(IllegalArgumentException e) {
        String mensaje = e.getMessage() == null ? "Los datos de la parcela no son válidos." : e.getMessage();
        return error(HttpStatus.BAD_REQUEST, DATOS_INVALIDOS, mensaje, List.of());
    }

    /** Cualquier otro error no previsto: se registra para diagnóstico y se responde sin detalles técnicos. */
    @ExceptionHandler(Exception.class)
    ResponseEntity<ErrorDto> errorInesperado(Exception e) throws Exception {
        if (e instanceof ErrorResponse) {
            throw e;
        }
        LOG.log(Level.ERROR, "Error inesperado al atender un pedido", e);
        return error(
                HttpStatus.INTERNAL_SERVER_ERROR,
                ERROR_INTERNO,
                "Ocurrió un error inesperado al procesar el pedido.",
                List.of());
    }

    private static String describir(FieldError error) {
        return error.getField() + ": " + error.getDefaultMessage();
    }

    private static ResponseEntity<ErrorDto> error(
            HttpStatus estado, String codigo, String mensaje, List<String> campos) {
        return ResponseEntity.status(estado).body(new ErrorDto(codigo, mensaje, campos));
    }
}
