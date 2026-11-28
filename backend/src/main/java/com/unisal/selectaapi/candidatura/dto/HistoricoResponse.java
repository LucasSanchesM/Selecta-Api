package com.unisal.selectaapi.candidatura.dto;

import java.time.Instant;
import java.util.UUID;

import com.unisal.selectaapi.candidatura.entity.StatusCandidatura;

/**
 * Evento do histórico da candidatura.
 *
 * As etapas são expostas apenas por id e nome: a entidade TipoDeEtapa não deve
 * ser serializada, pois leva junto o perfil da empresa e o usuário dono.
 *
 * {@code observacao} é a mensagem visível ao candidato. {@code notaInterna} só é
 * preenchida quando quem consulta é a empresa; para o candidato vem sempre null.
 */
public record HistoricoResponse(

        UUID id,
        UUID etapaAnterior,
        String etapaAnteriorDescricao,
        UUID etapaNova,
        String etapaNovaDescricao,
        StatusCandidatura statusAnterior,
        StatusCandidatura statusNovo,
        String observacao,
        String notaInterna,
        String autorNome,
        Instant createdAt

) {
}
