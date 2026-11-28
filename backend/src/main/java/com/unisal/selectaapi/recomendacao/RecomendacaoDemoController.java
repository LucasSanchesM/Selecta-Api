package com.unisal.selectaapi.recomendacao;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import com.unisal.selectaapi.exception.BusinessException;

import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@Hidden
@RestController
public class RecomendacaoDemoController {

    private final VagaRecomendacaoService recomendacaoService;
    private final byte[] segredo;

    public RecomendacaoDemoController(VagaRecomendacaoService recomendacaoService,
            @Value("${recomendacao.demo.secret}") String segredo) {
    this.recomendacaoService = recomendacaoService;
        this.segredo = segredo.isBlank() ? new byte[0] : segredo.getBytes(StandardCharsets.UTF_8);
    }

    @PutMapping("/internal/recomendacao")
    public EstadoRecomendacao alterar(
            @RequestHeader(name = "X-Demo-Secret", required = false) String segredoInformado,
            @Valid @RequestBody EstadoRecomendacao estado) {
        if (segredo.length == 0) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "Recurso não encontrado");
        }
        if (segredoInformado == null
                || !MessageDigest.isEqual(segredo, segredoInformado.getBytes(StandardCharsets.UTF_8))) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "Acesso negado");
        }

        recomendacaoService.definirOrdenacaoHabilitada(estado.ativa());
        return estado;
    }

    public record EstadoRecomendacao(@NotNull Boolean ativa) {
    }
}
