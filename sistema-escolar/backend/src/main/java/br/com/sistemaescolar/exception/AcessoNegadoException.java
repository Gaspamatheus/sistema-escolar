package br.com.sistemaescolar.exception;

/** O usuário autenticado não tem permissão sobre o recurso solicitado (HTTP 403). */
public class AcessoNegadoException extends RuntimeException {
    public AcessoNegadoException(String mensagem) {
        super(mensagem);
    }
}
