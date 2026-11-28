package com.unisal.selectaapi.candidatura.service;

import java.util.List;
import java.util.Comparator;

import org.springframework.stereotype.Component;

import com.unisal.selectaapi.candidate.entity.CandidateProfile;
import com.unisal.selectaapi.candidatura.dto.CandidaturaDetalheResponse;
import com.unisal.selectaapi.candidatura.dto.CandidaturaResponse;
import com.unisal.selectaapi.candidatura.dto.AgendamentoEmpresaResponse;
import com.unisal.selectaapi.candidatura.dto.AgendamentoResponse;
import com.unisal.selectaapi.candidatura.dto.FeedbackResponse;
import com.unisal.selectaapi.candidatura.dto.HistoricoResponse;
import com.unisal.selectaapi.candidatura.entity.Candidatura;
import com.unisal.selectaapi.candidatura.entity.CandidaturaAgendamento;
import com.unisal.selectaapi.candidatura.entity.CandidaturaFeedback;
import com.unisal.selectaapi.candidatura.entity.CandidaturaHistorico;
import com.unisal.selectaapi.candidatura.entity.EtapaProcesso;
import com.unisal.selectaapi.company.entity.CompanyProfile;
import com.unisal.selectaapi.vagas.entity.Vaga;
import com.unisal.selectaapi.vagas.entity.VagaEtapa;
import com.unisal.selectaapi.vagas.dto.EtapaVagaResponse;

@Component
public class CandidaturaMapper {

    public CandidaturaResponse toResponse(Candidatura candidatura, long totalFeedbacks, boolean companyView) {
        Vaga vaga = candidatura.getVaga();
        CompanyProfile empresa = vaga.getEmpresa();
        CandidateProfile candidato = candidatura.getCandidato();
        var preferences = candidato.getUser().getPreferences();
        List<VagaEtapa> etapasConfiguradas = vaga.getEtapas().stream()
            .sorted(Comparator.comparing(VagaEtapa::getOrdem))
            .toList();
        List<EtapaVagaResponse> etapasVaga = etapasConfiguradas.stream()
                .map(etapa -> new EtapaVagaResponse(
                        etapa.getEtapa().getId(),
                        etapa.getEtapa().getNome(),
                        etapa.getEtapa().getDescricao(),
                        etapa.getOrdem()
                ))
                .toList();

        return new CandidaturaResponse(
                candidatura.getId(),
                vaga.getId(),
                vaga.getTitulo(),
                empresa.getId(),
                empresa.getCompanyName(),
                empresa.getLogoUrl(),
                candidato.getId(),
                candidato.getUser().getId(),
                candidato.getUser().getName(),
                !companyView || preferences.showEmail() ? candidato.getUser().getEmail() : null,
                candidato.getHeadline(),
                !companyView || preferences.showPhoto() ? candidato.getProfileImageUrl() : null,
                candidatura.getEtapaAtual().getId(),
                candidatura.getEtapaAtual().getNome(),
                etapasVaga,
                candidatura.getStatus(),
                candidatura.getStatus().getDescricao(),
                candidatura.getCartaApresentacao(),
                !companyView || preferences.showResume() ? candidatura.getCurriculoUrl() : null,
                candidatura.getMotivoEncerramento(),
                totalFeedbacks,
                candidatura.getFinalizadaEm(),
                candidatura.getCreatedAt(),
                candidatura.getUpdatedAt());
    }

    public CandidaturaDetalheResponse toDetalheResponse(Candidatura candidatura,
            List<CandidaturaHistorico> historico,
            List<CandidaturaFeedback> feedbacks,
            List<CandidaturaAgendamento> agendamentos, boolean companyView) {

        return new CandidaturaDetalheResponse(
                toResponse(candidatura, feedbacks.size(), companyView),
                historico.stream().map(item -> toHistoricoResponse(item, companyView)).toList(),
                feedbacks.stream().map(this::toFeedbackResponse).toList(),
                agendamentos.stream().map(this::toAgendamentoResponse).toList());
    }

    /**
     * @param companyView quando false (candidato), a nota interna é omitida.
     */
    public HistoricoResponse toHistoricoResponse(CandidaturaHistorico historico, boolean companyView) {
        var etapaAnterior = historico.getEtapaAnterior();
        var etapaNova = historico.getEtapaNova();
        return new HistoricoResponse(
                historico.getId(),
                etapaAnterior != null ? etapaAnterior.getId() : null,
                etapaAnterior != null ? etapaAnterior.getNome() : null,
                etapaNova.getId(),
                etapaNova.getNome(),
                historico.getStatusAnterior(),
                historico.getStatusNovo(),
                historico.getObservacao(),
                companyView ? historico.getNotaInterna() : null,
                historico.getAutorNome(),
                historico.getCreatedAt());
    }

    public FeedbackResponse toFeedbackResponse(CandidaturaFeedback feedback) {
        return new FeedbackResponse(
                feedback.getId(),
                feedback.getCandidatura().getId(),
                feedback.getEtapa().getId(),
                feedback.getEtapa().getNome(),
                feedback.getTitulo(),
                feedback.getMensagem(),
                feedback.getNota(),
                feedback.getAutorNome(),
                feedback.getCreatedAt(),
                feedback.getUpdatedAt());
    }

    public AgendamentoResponse toAgendamentoResponse(CandidaturaAgendamento agendamento) {
        return new AgendamentoResponse(
                agendamento.getId(),
                agendamento.getCandidatura().getId(),
                agendamento.getEtapa().getId(),
                agendamento.getEtapa().getNome(),
                agendamento.getTitulo(),
                agendamento.getMensagem(),
                agendamento.getInicio(),
                agendamento.getDuracaoMinutos(),
                agendamento.getLink(),
                agendamento.getStatus(),
                agendamento.getStatus().getDescricao(),
                agendamento.getCriadoPorUserId(),
                agendamento.getCriadoPorNome(),
                agendamento.getMotivoCancelamento(),
                agendamento.getCreatedAt(),
                agendamento.getUpdatedAt());
    }

    /** Linha da listagem geral da empresa: reunião + candidato + vaga (respeitando a privacidade do candidato). */
    public AgendamentoEmpresaResponse toAgendamentoEmpresaResponse(CandidaturaAgendamento agendamento) {
        Candidatura candidatura = agendamento.getCandidatura();
        CandidateProfile candidato = candidatura.getCandidato();
        var user = candidato.getUser();
        var preferences = user.getPreferences();

        return new AgendamentoEmpresaResponse(
                agendamento.getId(),
                candidatura.getId(),
                candidatura.getStatus(),
                candidatura.getVaga().getId(),
                candidatura.getVaga().getTitulo(),
                user.getId(),
                user.getName(),
                preferences.showEmail() ? user.getEmail() : null,
                candidato.getHeadline(),
                preferences.showPhoto() ? candidato.getProfileImageUrl() : null,
                agendamento.getEtapa().getId(),
                agendamento.getEtapa().getNome(),
                agendamento.getTitulo(),
                agendamento.getMensagem(),
                agendamento.getInicio(),
                agendamento.getDuracaoMinutos(),
                agendamento.getLink(),
                agendamento.getStatus(),
                agendamento.getStatus().getDescricao(),
                agendamento.getCriadoPorUserId(),
                agendamento.getCriadoPorNome(),
                agendamento.getMotivoCancelamento(),
                agendamento.getCreatedAt(),
                agendamento.getUpdatedAt());
    }
}
