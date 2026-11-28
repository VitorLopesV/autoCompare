package br.com.autocompare.comum;

import java.util.LinkedHashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

/** Converte as exceções em respostas {@link ErroApi}. */
@RestControllerAdvice
@Slf4j
public class ApiExceptionHandler {

  @ExceptionHandler(NaoEncontradoException.class)
  ResponseEntity<ErroApi> naoEncontrado(NaoEncontradoException e) {
    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ErroApi.de(e.getMessage()));
  }

  @ExceptionHandler(ConflitoException.class)
  ResponseEntity<ErroApi> conflito(ConflitoException e) {
    return ResponseEntity.status(HttpStatus.CONFLICT).body(ErroApi.de(e.getMessage()));
  }

  @ExceptionHandler(NaoProcessavelException.class)
  ResponseEntity<ErroApi> naoProcessavel(NaoProcessavelException e) {
    return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(ErroApi.de(e.getMessage()));
  }

  @ExceptionHandler(RequisicaoInvalidaException.class)
  ResponseEntity<ErroApi> invalida(RequisicaoInvalidaException e) {
    return ResponseEntity.badRequest().body(new ErroApi(e.getMessage(), e.getCampos()));
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  ResponseEntity<ErroApi> validacao(MethodArgumentNotValidException e) {
    Map<String, String> campos = new LinkedHashMap<>();
    for (FieldError erro : e.getBindingResult().getFieldErrors()) {
      campos.putIfAbsent(erro.getField(), erro.getDefaultMessage());
    }
    return ResponseEntity.badRequest().body(new ErroApi("Há campos inválidos.", campos));
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  ResponseEntity<ErroApi> corpoIlegivel(HttpMessageNotReadableException e) {
    return ResponseEntity.badRequest()
        .body(
            ErroApi.de("Os dados enviados não puderam ser lidos. Confira os valores informados."));
  }

  @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  ResponseEntity<ErroApi> tipoInvalido(MethodArgumentTypeMismatchException e) {
    return ResponseEntity.badRequest()
        .body(ErroApi.de("Valor inválido para '" + e.getName() + "'."));
  }

  @ExceptionHandler(MissingServletRequestParameterException.class)
  ResponseEntity<ErroApi> parametroAusente(MissingServletRequestParameterException e) {
    return ResponseEntity.badRequest()
        .body(ErroApi.de("Informe o parâmetro '" + e.getParameterName() + "'."));
  }

  @ExceptionHandler(MissingServletRequestPartException.class)
  ResponseEntity<ErroApi> parteAusente(MissingServletRequestPartException e) {
    return ResponseEntity.badRequest()
        .body(ErroApi.de("Envie os arquivos no campo '" + e.getRequestPartName() + "'."));
  }

  @ExceptionHandler(MaxUploadSizeExceededException.class)
  ResponseEntity<ErroApi> arquivoGrande(MaxUploadSizeExceededException e) {
    return ResponseEntity.status(HttpStatus.CONTENT_TOO_LARGE)
        .body(ErroApi.de("Arquivo maior que o permitido (10 MB por foto)."));
  }

  @ExceptionHandler(Exception.class)
  ResponseEntity<ErroApi> inesperado(Exception e) {
    if (e instanceof ErrorResponse resposta) {
      return ResponseEntity.status(resposta.getStatusCode())
          .body(ErroApi.de(resposta.getBody().getDetail()));
    }
    log.error("Erro inesperado", e);
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
        .body(ErroApi.de("O servidor teve um problema. Seus dados estão seguros; tente de novo."));
  }
}
