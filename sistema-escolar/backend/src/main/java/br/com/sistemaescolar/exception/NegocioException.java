package br.com.sistemaescolar.exception;

/** Violação de regra de negócio ou dado inválido (HTTP 400). */
public class NegocioException extends RuntimeException {
    public NegocioException(String mensagem) {
        super(mensagem);
    }
}
