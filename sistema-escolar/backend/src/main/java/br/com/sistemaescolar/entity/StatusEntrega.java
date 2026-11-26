package br.com.sistemaescolar.entity;

/**
 * Status calculado (não persistido) da entrega de um relatório por um professor destinatário.
 * É derivado do prazo da solicitação e da existência de um relatório enviado pelo professor.
 */
public enum StatusEntrega {
    ENTREGUE,
    PENDENTE,
    ATRASADO
}
