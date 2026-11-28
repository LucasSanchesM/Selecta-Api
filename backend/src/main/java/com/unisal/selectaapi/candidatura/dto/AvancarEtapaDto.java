package com.unisal.selectaapi.candidatura.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * @param observacao  mensagem ao candidato: aparece no histórico dele, na notificação e no e-mail
 * @param notaInterna anotação da equipe: fica só no histórico visto pela empresa
 */
public record AvancarEtapaDto(

        @NotNull(message = "etapa é obrigatória") UUID etapaId,

        @Size(max = 2000, message = "a mensagem ao candidato deve ter no máximo 2000 caracteres") String observacao,

        @Size(max = 2000, message = "a nota interna deve ter no máximo 2000 caracteres") String notaInterna

) {
}
