package com.unisal.selectaapi.recomendacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.sql.ResultSet;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;

import com.unisal.selectaapi.exception.GlobalExceptionHandler;
import com.unisal.selectaapi.recomendacao.config.EmbeddingProperties;
import com.unisal.selectaapi.vagas.controler.VagaController;
import com.unisal.selectaapi.vagas.entity.Vaga;
import com.unisal.selectaapi.vagas.repository.VagaRepository;
import com.unisal.selectaapi.vagas.services.VagaService;

class RecomendacaoDemoControllerTest {

    private static final String SEGREDO = "segredo-de-teste";

    private VagaRecomendacaoService recomendacaoService;
    private MockMvc mvc;

    @BeforeEach
    void configurarMvc() throws Exception {
        var schema = mock(EmbeddingSchemaInitializer.class);
        when(schema.isAvailable()).thenReturn(true);

        var jdbc = mock(NamedParameterJdbcTemplate.class);
        when(jdbc.query(contains("FROM candidate_embeddings"), any(SqlParameterSource.class),
                ArgumentMatchers.<RowMapper<Object>>any())).thenAnswer(chamada -> {
                    var rs = mock(ResultSet.class);
                    when(rs.getString("vetor")).thenReturn("[1]");
                    RowMapper<?> mapper = chamada.getArgument(2);
                    return List.of(mapper.mapRow(rs, 0));
                });
        when(jdbc.queryForList(contains("FROM jobs j"), any(SqlParameterSource.class), eq(UUID.class)))
                .thenReturn(List.of());

        var properties = new EmbeddingProperties("chave-de-teste", "", "text-embedding-3-small", 100);
        recomendacaoService = new VagaRecomendacaoService(jdbc, properties, schema);
        var vagas = mock(VagaRepository.class);
        when(vagas.findAll(ArgumentMatchers.<Specification<Vaga>>any(), any(Pageable.class)))
                .thenReturn(Page.empty());
        var transacoes = mock(PlatformTransactionManager.class);
        when(transacoes.getTransaction(any())).thenAnswer(chamada -> new SimpleTransactionStatus());

        var vagaService = new VagaService(vagas, null, null, null, recomendacaoService, transacoes, null, null);
        mvc = MockMvcBuilders.standaloneSetup(
                new RecomendacaoDemoController(recomendacaoService, SEGREDO),
                new VagaController(vagaService))
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @AfterEach
    void limparAutenticacao() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void rotaFicaIndisponivelQuandoSegredoNaoEstaConfigurado() throws Exception {
        MockMvc mvcDesabilitado = MockMvcBuilders.standaloneSetup(
                new RecomendacaoDemoController(recomendacaoService, ""))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        mvcDesabilitado.perform(put("/internal/recomendacao").header("X-Demo-Secret", SEGREDO)
                .contentType(MediaType.APPLICATION_JSON).content("{\"ativa\":false}"))
                .andExpect(status().isNotFound());
        assertThat(recomendacaoService.isAtiva()).isTrue();
    }

    @Test
    void exigeSegredoCorreto() throws Exception {
        mvc.perform(put("/internal/recomendacao").contentType(MediaType.APPLICATION_JSON)
                .content("{\"ativa\":false}")).andExpect(status().isForbidden());
        mvc.perform(put("/internal/recomendacao").header("X-Demo-Secret", "invalido")
                .contentType(MediaType.APPLICATION_JSON).content("{\"ativa\":false}"))
                .andExpect(status().isForbidden());
        assertThat(recomendacaoService.isAtiva()).isTrue();
    }

    @Test
    void rejeitaCorpoSemEstado() throws Exception {
        mvc.perform(put("/internal/recomendacao").header("X-Demo-Secret", SEGREDO)
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        assertThat(recomendacaoService.isAtiva()).isTrue();
    }

    @Test
    void desligaEReligaAOrdenacaoSemLogin() throws Exception {
        UUID candidato = UUID.randomUUID();
        autenticar(candidato);
        mvc.perform(get("/vagas")).andExpect(header().string("X-Recomendacao", "personalizada"));

        SecurityContextHolder.clearContext();
        mvc.perform(put("/internal/recomendacao").header("X-Demo-Secret", SEGREDO)
                .contentType(MediaType.APPLICATION_JSON).content("{\"ativa\":false}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.ativa").value(false));
        autenticar(candidato);
        mvc.perform(get("/vagas")).andExpect(header().string("X-Recomendacao", "padrao"));

        SecurityContextHolder.clearContext();
        mvc.perform(put("/internal/recomendacao").header("X-Demo-Secret", SEGREDO)
                .contentType(MediaType.APPLICATION_JSON).content("{\"ativa\":true}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.ativa").value(true));
        autenticar(candidato);
        mvc.perform(get("/vagas")).andExpect(header().string("X-Recomendacao", "personalizada"));
    }

    private static void autenticar(UUID id) {
        Jwt jwt = Jwt.withTokenValue("jwt-de-teste").header("alg", "RS256").subject(id.toString()).build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
    }
}
