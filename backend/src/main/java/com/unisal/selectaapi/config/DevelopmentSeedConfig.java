package com.unisal.selectaapi.config;

import static com.unisal.selectaapi.candidate.entity.LanguageProficiency.AVANCADO;
import static com.unisal.selectaapi.candidate.entity.LanguageProficiency.BASICO;
import static com.unisal.selectaapi.candidate.entity.LanguageProficiency.FLUENTE;
import static com.unisal.selectaapi.candidate.entity.LanguageProficiency.INTERMEDIARIO;
import static com.unisal.selectaapi.vagas.entity.ModalidadeVaga.HIBRIDO;
import static com.unisal.selectaapi.vagas.entity.ModalidadeVaga.PRESENCIAL;
import static com.unisal.selectaapi.vagas.entity.ModalidadeVaga.REMOTO;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import com.unisal.selectaapi.candidate.entity.CandidateCertificate;
import com.unisal.selectaapi.candidate.entity.CandidateExperience;
import com.unisal.selectaapi.candidate.entity.CandidateLanguage;
import com.unisal.selectaapi.candidate.entity.CandidateProfile;
import com.unisal.selectaapi.candidate.entity.CandidateProject;
import com.unisal.selectaapi.candidate.entity.LanguageProficiency;
import com.unisal.selectaapi.candidate.repository.CandidateProfileRepository;
import com.unisal.selectaapi.company.entity.CompanyProfile;
import com.unisal.selectaapi.company.repository.CompanyProfileRepository;
import com.unisal.selectaapi.user.UserRepository;
import com.unisal.selectaapi.user.UserRole;
import com.unisal.selectaapi.user.entity.User;
import com.unisal.selectaapi.vagas.VagaRole;
import com.unisal.selectaapi.vagas.entity.ModalidadeVaga;
import com.unisal.selectaapi.vagas.entity.TipoDeEtapa;
import com.unisal.selectaapi.vagas.entity.Vaga;
import com.unisal.selectaapi.vagas.entity.VagaEtapa;
import com.unisal.selectaapi.vagas.repository.TipoDeEtapaRepository;
import com.unisal.selectaapi.vagas.repository.VagaRepository;

/**
 * Dados de demonstração: empresas reais (apenas nome, setor e descrição pública), 20 vagas
 * ilustrativas e 8 candidatos fictícios com currículo completo.
 *
 * Os candidatos foram montados para "casar" com vagas específicas, permitindo validar a
 * recomendação por embeddings (ver tabela no final da classe).
 *
 * Os e-mails usam o domínio reservado example.com (RFC 2606): nenhuma notificação da
 * plataforma chega a uma empresa ou pessoa real. As vagas são fictícias.
 *
 * Idempotente: usuários são buscados por e-mail e vagas por (empresa, título).
 */
@Configuration
public class DevelopmentSeedConfig {

    private static final String SENHA_EMPRESA = "Teste@123";
    private static final String SENHA_CANDIDATO = "Candidato@123";

    // ------------------------------------------------------------------ registros de dados

    private record EmpresaSeed(String chave, String nome, String email, String setor, String site,
            String cidade, String uf, double lat, double lon, String descricao) {
    }

    private record VagaSeed(String empresa, String titulo, String salario, int quantidade,
            VagaRole categoria, ModalidadeVaga modalidade, String cidade, String uf, double lat, double lon,
            List<String> tags, String descricao, String beneficios, String trilha) {
    }

    private record ExperienciaSeed(String empresa, String cargo, String descricao, LocalDate inicio, LocalDate fim) {
    }

    private record ProjetoSeed(String titulo, String descricao, List<String> ferramentas) {
    }

    private record CertificadoSeed(String nome, String emissor, LocalDate data) {
    }

    private record IdiomaSeed(String idioma, LanguageProficiency nivel) {
    }

    private record CandidatoSeed(String nome, String email, String headline, String resumo,
            String cidade, String uf, String instituicao, String curso, Integer semestre, Integer conclusao,
            List<String> skills, List<ExperienciaSeed> experiencias, List<ProjetoSeed> projetos,
            List<CertificadoSeed> certificados, List<IdiomaSeed> idiomas) {
    }

    // ------------------------------------------------------------------ runner

    @Bean
    CommandLineRunner developmentSeed(
            @Value("${app.seed.enabled:false}") boolean seedEnabled,
            UserRepository userRepository,
            CompanyProfileRepository companyProfileRepository,
            CandidateProfileRepository candidateProfileRepository,
            VagaRepository vagaRepository,
            TipoDeEtapaRepository tipoDeEtapaRepository,
            BCryptPasswordEncoder passwordEncoder) {

        return args -> {
            if (!seedEnabled) {
                return;
            }

            TipoDeEtapa inscricao = systemStage(tipoDeEtapaRepository, "INSCRICAO", "Inscrição", "Candidatura recebida.");
            TipoDeEtapa triagem = systemStage(tipoDeEtapaRepository, "TRIAGEM", "Triagem", "Análise inicial dos candidatos.");
            TipoDeEtapa entrevistaRh = systemStage(tipoDeEtapaRepository, "ENTREVISTA_RH", "Entrevista com RH", "Entrevista para avaliar perfil e alinhamento.");
            TipoDeEtapa testeTecnico = systemStage(tipoDeEtapaRepository, "TESTE_TECNICO", "Teste técnico", "Avaliação de conhecimentos técnicos.");
            TipoDeEtapa entrevistaTecnica = systemStage(tipoDeEtapaRepository, "ENTREVISTA_TECNICA", "Entrevista técnica", "Entrevista para aprofundar conhecimentos técnicos.");
            TipoDeEtapa proposta = systemStage(tipoDeEtapaRepository, "PROPOSTA", "Proposta", "Apresentação da proposta de contratação.");
            TipoDeEtapa encerrada = systemStage(tipoDeEtapaRepository, "ENCERRADA", "Encerrada", "Processo seletivo finalizado.");

            Map<String, List<TipoDeEtapa>> trilhas = Map.of(
                    "TECNICA", List.of(inscricao, triagem, testeTecnico, entrevistaTecnica, proposta, encerrada),
                    "PADRAO", List.of(inscricao, triagem, entrevistaRh, proposta, encerrada),
                    "COMPLETA", List.of(inscricao, triagem, entrevistaRh, entrevistaTecnica, proposta, encerrada));

            Map<String, CompanyProfile> empresas = new HashMap<>();
            for (EmpresaSeed seed : empresas()) {
                empresas.put(seed.chave(), company(userRepository, companyProfileRepository, passwordEncoder, seed));
            }

            for (VagaSeed seed : vagas()) {
                createJobIfAbsent(vagaRepository, empresas.get(seed.empresa()), seed, trilhas.get(seed.trilha()));
            }

            for (CandidatoSeed seed : candidatos()) {
                candidate(candidateProfileRepository, userRepository, passwordEncoder, seed);
            }
        };
    }

    // ------------------------------------------------------------------ empresas

    private static List<EmpresaSeed> empresas() {
        return List.of(
                new EmpresaSeed("NUBANK", "Nubank", "nubank@empresas.example.com", "Serviços financeiros / Fintech",
                        "https://nubank.com.br", "Sao Paulo", "SP", -23.5505, -46.6333,
                        """
                        Banco digital fundado em 2013 em São Paulo, com a missão de simplificar a vida financeira \
                        das pessoas. Oferece conta digital, cartão de crédito, investimentos, seguros e empréstimos \
                        por meio de um aplicativo, com forte cultura de engenharia, uso intensivo de dados e foco \
                        na experiência do cliente."""),
                new EmpresaSeed("IFOOD", "iFood", "ifood@empresas.example.com", "Tecnologia / Delivery",
                        "https://www.ifood.com.br", "Osasco", "SP", -23.5329, -46.7920,
                        """
                        Plataforma brasileira de delivery que conecta consumidores, restaurantes, mercados e \
                        entregadores. Opera em larga escala com produtos digitais, logística de última milha e \
                        times de tecnologia, produto, design e dados trabalhando de forma autônoma."""),
                new EmpresaSeed("TOTVS", "TOTVS", "totvs@empresas.example.com", "Software de gestão (ERP)",
                        "https://www.totvs.com", "Sao Paulo", "SP", -23.5505, -46.6333,
                        """
                        Empresa brasileira de tecnologia especializada em softwares de gestão empresarial (ERP), \
                        com soluções para segmentos como varejo, manufatura, agronegócio, saúde e serviços, além \
                        de frentes de crédito e performance para pequenas e médias empresas."""),
                new EmpresaSeed("MELI", "Mercado Livre", "mercadolivre@empresas.example.com", "E-commerce / Tecnologia",
                        "https://www.mercadolivre.com.br", "Osasco", "SP", -23.5329, -46.7920,
                        """
                        Ecossistema de comércio eletrônico e serviços financeiros da América Latina, com \
                        marketplace, meios de pagamento (Mercado Pago), publicidade e uma das maiores operações \
                        logísticas próprias da região, com centros de distribuição e malha de transporte."""),
                new EmpresaSeed("MAGALU", "Magazine Luiza", "magalu@empresas.example.com", "Varejo",
                        "https://www.magazineluiza.com.br", "Sao Paulo", "SP", -23.5505, -46.6333,
                        """
                        Varejista brasileira multicanal fundada em Franca (SP), com lojas físicas, e-commerce, \
                        marketplace e um laboratório de inovação próprio. Atua com tecnologia, marketing digital \
                        e experiência do cliente para integrar canais online e offline."""),
                new EmpresaSeed("ITAU", "Itaú Unibanco", "itau@empresas.example.com", "Bancos / Serviços financeiros",
                        "https://www.itau.com.br", "Sao Paulo", "SP", -23.5505, -46.6333,
                        """
                        Um dos maiores bancos privados da América Latina, com atuação em varejo, atacado, \
                        investimentos e seguros. Mantém grandes times de tecnologia, dados, risco e compliance \
                        em sua jornada de transformação digital."""),
                new EmpresaSeed("NATURA", "Natura", "natura@empresas.example.com", "Cosméticos e beleza",
                        "https://www.natura.com.br", "Cajamar", "SP", -23.3550, -46.8769,
                        """
                        Empresa brasileira de cosméticos, higiene e beleza, reconhecida pelo modelo de venda \
                        direta por meio de consultoras e pelo compromisso com sustentabilidade, biodiversidade \
                        da Amazônia e relações éticas com comunidades e fornecedores."""),
                new EmpresaSeed("EINSTEIN", "Hospital Israelita Albert Einstein", "einstein@empresas.example.com",
                        "Saúde", "https://www.einstein.br", "Sao Paulo", "SP", -23.5998, -46.7150,
                        """
                        Organização de saúde sem fins lucrativos com sede em São Paulo, referência em assistência \
                        hospitalar de alta complexidade, ensino, pesquisa e inovação em saúde, com atuação também \
                        em gestão de unidades públicas."""),
                new EmpresaSeed("EMBRAER", "Embraer", "embraer@empresas.example.com", "Aeroespacial",
                        "https://embraer.com", "Sao Jose dos Campos", "SP", -23.1896, -45.8841,
                        """
                        Fabricante brasileira de aeronaves com sede em São José dos Campos, atuando nos segmentos \
                        de aviação comercial, executiva, defesa e segurança, além de serviços e suporte. Possui \
                        forte base de engenharia, manufatura e certificação aeronáutica."""),
                new EmpresaSeed("WEG", "WEG", "weg@empresas.example.com", "Equipamentos elétricos / Indústria",
                        "https://www.weg.net", "Jaragua do Sul", "SC", -26.4851, -49.0713,
                        """
                        Fabricante brasileira de motores elétricos, geradores, transformadores, tintas e soluções \
                        de automação industrial, com sede em Jaraguá do Sul (SC) e operações industriais em \
                        diversos países."""),
                new EmpresaSeed("AMBEV", "Ambev", "ambev@empresas.example.com", "Bebidas",
                        "https://www.ambev.com.br", "Sao Paulo", "SP", -23.5505, -46.6333,
                        """
                        Companhia brasileira de bebidas com cervejarias e centros de distribuição em todo o país, \
                        conhecida pela gestão orientada a resultados, programas de trainee e uma das maiores \
                        operações de supply chain e distribuição do Brasil."""));
    }

    // ------------------------------------------------------------------ vagas

    private static List<VagaSeed> vagas() {
        return List.of(
                // ---- Backend Java (alvo: Lucas Ferreira)
                new VagaSeed("NUBANK", "Engenheiro(a) de Software Backend Pleno", "12500.00", 3,
                        VagaRole.DESENVOLVIMENTO_SOFTWARE, HIBRIDO, "Sao Paulo", "SP", -23.5505, -46.6333,
                        List.of("Java", "Kotlin", "Microsserviços", "Kafka", "AWS", "Backend"),
                        """
                        Buscamos uma pessoa engenheira backend para construir e evoluir microsserviços que \
                        sustentam produtos de conta e crédito usados por milhões de clientes.

                        Responsabilidades:
                        - Desenvolver APIs e serviços distribuídos em Java/Kotlin;
                        - Projetar integrações assíncronas com Kafka e filas;
                        - Escrever testes automatizados (unitários e de integração) e participar de code reviews;
                        - Monitorar serviços em produção (métricas, logs e alertas) e atuar em incidentes.

                        Requisitos:
                        - Experiência sólida com Java ou Kotlin e frameworks como Spring Boot;
                        - Bancos relacionais (PostgreSQL) e modelagem de dados;
                        - Conhecimento de Docker e nuvem (AWS);
                        - Boas práticas: SOLID, Clean Code, testes.

                        Diferenciais: programação funcional, Clojure, experiência com sistemas financeiros.""",
                        "Plano de saúde e odontológico, vale-refeição flexível, stock options, auxílio home office, licença parental estendida.",
                        "TECNICA"),
                new VagaSeed("IFOOD", "Desenvolvedor(a) Java Pleno - Pedidos", "10800.00", 2,
                        VagaRole.DESENVOLVIMENTO_SOFTWARE, REMOTO, "Osasco", "SP", -23.5329, -46.7920,
                        List.of("Java", "Spring Boot", "PostgreSQL", "RabbitMQ", "Docker", "APIs REST"),
                        """
                        O time de Pedidos é responsável pelo fluxo que vai da finalização da compra até a \
                        confirmação no restaurante. Procuramos uma pessoa desenvolvedora backend para evoluir \
                        esse domínio com foco em resiliência e performance.

                        Você vai:
                        - Desenvolver APIs REST com Java 17+ e Spring Boot;
                        - Trabalhar com mensageria (RabbitMQ/SQS) e processamento assíncrono;
                        - Otimizar consultas em PostgreSQL e estratégias de cache com Redis;
                        - Escrever testes com JUnit e Mockito e manter pipelines de CI/CD.

                        Requisitos: experiência com Spring (Web, Data JPA, Security), Git, Docker e \
                        versionamento de APIs. Diferenciais: observabilidade, Kubernetes, arquitetura orientada \
                        a eventos.""",
                        "Vale-refeição iFood, plano de saúde, Gympass, trabalho 100% remoto, auxílio internet.",
                        "TECNICA"),
                new VagaSeed("TOTVS", "Desenvolvedor(a) Java Júnior - Plataforma ERP", "6200.00", 4,
                        VagaRole.DESENVOLVIMENTO_SOFTWARE, HIBRIDO, "Sao Paulo", "SP", -23.5505, -46.6333,
                        List.of("Java", "Spring", "SQL", "ERP", "Júnior"),
                        """
                        Oportunidade para quem está no início da carreira e quer crescer desenvolvendo módulos \
                        de um ERP usado por milhares de empresas.

                        Atividades:
                        - Implementar novas funcionalidades e corrigir bugs em serviços Java;
                        - Criar endpoints REST e consultas SQL;
                        - Participar de cerimônias ágeis (Scrum) e pareamento com pessoas seniores.

                        Requisitos: Java, orientação a objetos, SQL, Git. Desejável: Spring Boot, testes \
                        unitários, cursando ou formado(a) em Ciência da Computação, ADS ou Engenharia.""",
                        "Plano de saúde, vale-alimentação, PLR, trilhas de capacitação, horário flexível.",
                        "TECNICA"),

                // ---- Frontend (alvo: Mariana Costa)
                new VagaSeed("MELI", "Desenvolvedor(a) Frontend React Sênior", "14000.00", 2,
                        VagaRole.DESENVOLVIMENTO_SOFTWARE, HIBRIDO, "Osasco", "SP", -23.5329, -46.7920,
                        List.of("React", "TypeScript", "Next.js", "Acessibilidade", "Frontend", "Web Performance"),
                        """
                        Procuramos uma pessoa frontend sênior para o time de Checkout, responsável pela \
                        experiência de compra de milhões de usuários.

                        Responsabilidades:
                        - Construir interfaces com React, TypeScript e Next.js;
                        - Garantir acessibilidade (WCAG) e performance (Core Web Vitals);
                        - Evoluir o design system junto ao time de design;
                        - Escrever testes com Jest, Testing Library e Cypress.

                        Requisitos: experiência avançada com React e TypeScript, gerenciamento de estado, \
                        consumo de APIs REST/GraphQL, CSS moderno. Diferenciais: micro frontends, SSR.""",
                        "Plano de saúde, vale-refeição, bônus anual, auxílio educação, desconto em compras.",
                        "TECNICA"),
                new VagaSeed("MAGALU", "Desenvolvedor(a) Frontend Pleno - E-commerce", "9500.00", 2,
                        VagaRole.DESENVOLVIMENTO_SOFTWARE, REMOTO, "Sao Paulo", "SP", -23.5505, -46.6333,
                        List.of("React", "Next.js", "TypeScript", "Tailwind", "SEO", "Frontend"),
                        """
                        Venha construir as páginas de produto e busca do nosso e-commerce.

                        Você vai:
                        - Desenvolver componentes reutilizáveis em React/Next.js com TypeScript;
                        - Trabalhar com SEO técnico, renderização no servidor e otimização de imagens;
                        - Implementar testes de componentes e acompanhar métricas de conversão;
                        - Colaborar com designers no Figma e com o time de backend.

                        Requisitos: React, TypeScript, HTML semântico, CSS/Tailwind, Git. Diferenciais: \
                        Next.js App Router, testes A/B, acessibilidade.""",
                        "Plano de saúde, vale-alimentação, desconto em produtos, auxílio home office.",
                        "TECNICA"),

                // ---- Dados (alvo: Rafael Almeida)
                new VagaSeed("NUBANK", "Cientista de Dados - Risco de Crédito", "15000.00", 2,
                        VagaRole.CIENCIA_DE_DADOS_IA, HIBRIDO, "Sao Paulo", "SP", -23.5505, -46.6333,
                        List.of("Python", "Machine Learning", "Estatística", "SQL", "Risco de crédito", "scikit-learn"),
                        """
                        O time de Risco de Crédito desenvolve modelos que definem limites e aprovações para \
                        milhões de clientes.

                        Responsabilidades:
                        - Desenvolver e monitorar modelos de machine learning (classificação, survival, boosting);
                        - Realizar análises exploratórias e testes A/B;
                        - Traduzir resultados em recomendações de negócio;
                        - Colaborar com engenharia para colocar modelos em produção.

                        Requisitos: Python (pandas, scikit-learn, XGBoost/LightGBM), SQL avançado, estatística \
                        e inferência. Diferenciais: Spark, MLOps, mestrado em área quantitativa.""",
                        "Plano de saúde, stock options, vale-refeição flexível, orçamento para cursos e conferências.",
                        "TECNICA"),
                new VagaSeed("ITAU", "Engenheiro(a) de Dados Pleno", "12000.00", 3,
                        VagaRole.CIENCIA_DE_DADOS_IA, HIBRIDO, "Sao Paulo", "SP", -23.5505, -46.6333,
                        List.of("Python", "Spark", "SQL", "AWS", "Airflow", "ETL"),
                        """
                        Buscamos pessoa engenheira de dados para construir pipelines que alimentam modelos e \
                        painéis de negócio.

                        Atividades:
                        - Desenvolver pipelines batch e streaming com Python e Spark;
                        - Orquestrar fluxos com Airflow e garantir qualidade de dados;
                        - Modelar dados em data lake/lakehouse na AWS (S3, Glue, Athena);
                        - Apoiar cientistas de dados na disponibilização de features.

                        Requisitos: Python, SQL, Spark, conceitos de modelagem dimensional. Diferenciais: dbt, \
                        Terraform, certificação AWS.""",
                        "Plano de saúde, PLR, vale-refeição, previdência privada, modelo híbrido.",
                        "TECNICA"),

                // ---- UX (alvo: Juliana Rocha)
                new VagaSeed("IFOOD", "Product Designer Pleno", "10500.00", 1,
                        VagaRole.DESIGN_UX_UI, REMOTO, "Osasco", "SP", -23.5329, -46.7920,
                        List.of("Figma", "UX", "UI", "Design System", "Pesquisa com usuários", "Prototipação"),
                        """
                        Procuramos uma pessoa Product Designer para a área de Restaurantes, cuidando da \
                        experiência de parceiros que gerenciam cardápios e pedidos.

                        Responsabilidades:
                        - Conduzir o processo de design de ponta a ponta: descoberta, ideação, prototipação e testes;
                        - Criar fluxos, wireframes e protótipos de alta fidelidade no Figma;
                        - Contribuir com o design system e garantir consistência visual;
                        - Planejar e conduzir entrevistas e testes de usabilidade.

                        Requisitos: portfólio com cases de produto digital, domínio de Figma, noções de \
                        acessibilidade e métricas de produto.""",
                        "Vale-refeição iFood, plano de saúde, trabalho remoto, auxílio equipamento.",
                        "PADRAO"),
                new VagaSeed("MAGALU", "UX Researcher", "8800.00", 1,
                        VagaRole.DESIGN_UX_UI, HIBRIDO, "Sao Paulo", "SP", -23.5505, -46.6333,
                        List.of("UX Research", "Testes de usabilidade", "Entrevistas", "Jornada do cliente", "Figma"),
                        """
                        Vaga para pessoa pesquisadora de UX que vai investigar a jornada de compra omnichannel \
                        (loja física + app).

                        Você vai:
                        - Planejar e conduzir pesquisas qualitativas e quantitativas;
                        - Mapear jornadas, personas e oportunidades;
                        - Facilitar workshops com produto, design e negócio;
                        - Comunicar insights de forma clara para lideranças.

                        Requisitos: experiência com entrevistas, testes de usabilidade, surveys e síntese de \
                        dados. Diferenciais: formação em Design, Psicologia ou Ciências Sociais.""",
                        "Plano de saúde, vale-alimentação, desconto em produtos, horário flexível.",
                        "PADRAO"),

                // ---- Enfermagem (alvo: Camila Santos)
                new VagaSeed("EINSTEIN", "Enfermeiro(a) Assistencial - UTI Adulto", "7800.00", 4,
                        VagaRole.ENFERMAGEM, PRESENCIAL, "Sao Paulo", "SP", -23.5998, -46.7150,
                        List.of("Enfermagem", "UTI", "Terapia intensiva", "COREN", "Cuidados críticos"),
                        """
                        Buscamos enfermeiro(a) para atuação em Unidade de Terapia Intensiva adulto.

                        Atividades:
                        - Prestar assistência a pacientes críticos, incluindo ventilação mecânica e drogas vasoativas;
                        - Realizar a Sistematização da Assistência de Enfermagem (SAE);
                        - Liderar e supervisionar a equipe técnica do plantão;
                        - Atuar em protocolos de segurança do paciente e controle de infecção.

                        Requisitos: graduação em Enfermagem, COREN ativo, experiência em UTI ou pronto-socorro. \
                        Desejável: pós-graduação em Terapia Intensiva, certificação BLS/ACLS.""",
                        "Plano de saúde, vale-alimentação, auxílio creche, bolsa de estudos, escala 12x36.",
                        "COMPLETA"),
                new VagaSeed("EINSTEIN", "Enfermeiro(a) de Centro Cirúrgico", "7500.00", 2,
                        VagaRole.ENFERMAGEM, PRESENCIAL, "Sao Paulo", "SP", -23.5998, -46.7150,
                        List.of("Enfermagem", "Centro cirúrgico", "Instrumentação", "COREN", "Segurança do paciente"),
                        """
                        Oportunidade para enfermeiro(a) no Centro Cirúrgico, atuando no perioperatório.

                        Responsabilidades:
                        - Planejar e coordenar a assistência no pré, trans e pós-operatório;
                        - Aplicar o checklist de cirurgia segura;
                        - Gerenciar materiais, OPME e fluxo de salas;
                        - Supervisionar técnicos de enfermagem e instrumentadores.

                        Requisitos: graduação em Enfermagem, COREN ativo. Desejável: especialização em Centro \
                        Cirúrgico, RPA e CME.""",
                        "Plano de saúde, vale-alimentação, programa de desenvolvimento, previdência privada.",
                        "COMPLETA"),

                // ---- Engenharia (alvo: Pedro Henrique)
                new VagaSeed("EMBRAER", "Engenheiro(a) Aeronáutico - Estruturas", "11500.00", 2,
                        VagaRole.ENGENHARIA_AERONAUTICA, PRESENCIAL, "Sao Jose dos Campos", "SP", -23.1896, -45.8841,
                        List.of("Engenharia aeronáutica", "Análise estrutural", "Elementos finitos", "CATIA", "Nastran"),
                        """
                        Buscamos engenheiro(a) para a área de Estruturas, atuando no desenvolvimento e \
                        certificação de aeronaves.

                        Responsabilidades:
                        - Realizar análises estáticas e de fadiga por elementos finitos (Nastran/Patran);
                        - Modelar componentes estruturais em CATIA V5;
                        - Elaborar relatórios técnicos para certificação junto às autoridades aeronáuticas;
                        - Interagir com manufatura e fornecedores na solução de problemas.

                        Requisitos: Engenharia Aeronáutica ou Mecânica, conhecimento em resistência dos \
                        materiais e FEM, inglês avançado.""",
                        "Plano de saúde, PLR, restaurante no local, transporte fretado, previdência privada.",
                        "COMPLETA"),
                new VagaSeed("EMBRAER", "Engenheiro(a) de Manufatura", "9800.00", 2,
                        VagaRole.ENGENHARIA_MECANICA, PRESENCIAL, "Sao Jose dos Campos", "SP", -23.1896, -45.8841,
                        List.of("Engenharia mecânica", "Manufatura", "Lean", "Processos de fabricação", "CATIA"),
                        """
                        Vaga para engenheiro(a) de manufatura na linha de montagem estrutural.

                        Atividades:
                        - Definir e otimizar processos de fabricação e montagem;
                        - Elaborar instruções de trabalho e ferramental;
                        - Conduzir projetos de melhoria contínua (Lean, Kaizen, 5S);
                        - Analisar não conformidades com ferramentas da qualidade (8D, Ishikawa).

                        Requisitos: Engenharia Mecânica, Aeronáutica ou de Produção, leitura de desenho \
                        técnico, CATIA ou SolidWorks, inglês intermediário.""",
                        "Plano de saúde, PLR, restaurante no local, transporte fretado.",
                        "COMPLETA"),
                new VagaSeed("WEG", "Engenheiro(a) de Manutenção Industrial", "9000.00", 1,
                        VagaRole.MANUTENCAO_INDUSTRIAL, PRESENCIAL, "Jaragua do Sul", "SC", -26.4851, -49.0713,
                        List.of("Manutenção industrial", "Engenharia mecânica", "TPM", "Confiabilidade", "PCM"),
                        """
                        Responsável pela gestão da manutenção de linhas de fabricação de motores elétricos.

                        Responsabilidades:
                        - Implantar planos de manutenção preventiva e preditiva;
                        - Conduzir análises de falha e indicadores de confiabilidade (MTBF, MTTR);
                        - Atuar com TPM e PCM;
                        - Gerir prestadores de serviço e orçamento da área.

                        Requisitos: Engenharia Mecânica, Elétrica ou de Produção, vivência em ambiente fabril. \
                        Disponibilidade para residir em Jaraguá do Sul.""",
                        "Plano de saúde, PLR, restaurante, auxílio mudança, previdência privada.",
                        "PADRAO"),

                // ---- Marketing (alvo: Beatriz Lima)
                new VagaSeed("NATURA", "Analista de Marketing Digital e CRM", "7200.00", 1,
                        VagaRole.MARKETING_DIGITAL, HIBRIDO, "Cajamar", "SP", -23.3550, -46.8769,
                        List.of("Marketing digital", "CRM", "Automação de marketing", "E-mail marketing", "Segmentação"),
                        """
                        Buscamos analista para estruturar a régua de relacionamento com consumidores e \
                        consultoras.

                        Atividades:
                        - Planejar e executar campanhas de CRM (e-mail, push, WhatsApp);
                        - Segmentar bases e criar jornadas em ferramentas de automação (Salesforce Marketing Cloud, RD Station);
                        - Acompanhar KPIs de engajamento, conversão e retenção;
                        - Rodar testes A/B de comunicação.

                        Requisitos: experiência com CRM e automação de marketing, Google Analytics, Excel \
                        avançado. Diferenciais: SQL, interesse em sustentabilidade e beleza.""",
                        "Plano de saúde, vale-refeição, desconto em produtos, PLR, horário flexível.",
                        "PADRAO"),
                new VagaSeed("MAGALU", "Analista de Mídia de Performance", "6800.00", 2,
                        VagaRole.MARKETING_DIGITAL, HIBRIDO, "Sao Paulo", "SP", -23.5505, -46.6333,
                        List.of("Mídia paga", "Google Ads", "Meta Ads", "Performance", "Google Analytics 4"),
                        """
                        Venha gerenciar campanhas de mídia paga que impulsionam as vendas do e-commerce.

                        Você vai:
                        - Planejar, executar e otimizar campanhas em Google Ads, Meta Ads e TikTok Ads;
                        - Analisar ROAS, CAC e funil de conversão no GA4;
                        - Montar dashboards e relatórios para o time comercial;
                        - Testar criativos e públicos.

                        Requisitos: experiência com mídia de performance, GA4, Excel/Sheets. Diferenciais: \
                        Looker Studio, SQL, experiência em varejo.""",
                        "Plano de saúde, vale-alimentação, desconto em produtos, bônus por resultado.",
                        "PADRAO"),

                // ---- Logística (alvo: Thiago Martins)
                new VagaSeed("MELI", "Analista de Logística - Centro de Distribuição", "6500.00", 3,
                        VagaRole.LOGISTICA, PRESENCIAL, "Cajamar", "SP", -23.3550, -46.8769,
                        List.of("Logística", "WMS", "Armazenagem", "Indicadores", "Excel", "Lean"),
                        """
                        Atuação em um dos maiores centros de distribuição do país.

                        Responsabilidades:
                        - Acompanhar indicadores de recebimento, armazenagem, picking e expedição;
                        - Analisar dados de produtividade em Excel/SQL e propor melhorias;
                        - Apoiar a gestão de turnos e o planejamento de capacidade;
                        - Conduzir projetos de melhoria contínua.

                        Requisitos: Engenharia, Administração ou Logística, experiência com WMS, Excel \
                        avançado. Diferenciais: Power BI, Lean Six Sigma.""",
                        "Plano de saúde, vale-refeição, transporte fretado, PLR.",
                        "PADRAO"),
                new VagaSeed("AMBEV", "Analista de Supply Chain", "7000.00", 2,
                        VagaRole.SUPPLY_CHAIN, HIBRIDO, "Sao Paulo", "SP", -23.5505, -46.6333,
                        List.of("Supply chain", "S&OP", "Planejamento de demanda", "Distribuição", "Power BI"),
                        """
                        Buscamos analista para o planejamento integrado de demanda e abastecimento.

                        Atividades:
                        - Conduzir o processo de S&OP com áreas comercial e industrial;
                        - Planejar estoques e abastecimento de centros de distribuição;
                        - Construir modelos de previsão e dashboards em Power BI;
                        - Identificar oportunidades de redução de custo logístico.

                        Requisitos: experiência em planejamento ou logística, Excel avançado, Power BI. \
                        Diferenciais: SAP, Python, inglês intermediário.""",
                        "Plano de saúde, vale-refeição, PLR agressiva, produtos da companhia.",
                        "PADRAO"),

                // ---- Vagas "distratoras" (nenhum candidato é alvo direto)
                new VagaSeed("ITAU", "Analista de Compliance e Prevenção à Lavagem de Dinheiro", "8500.00", 1,
                        VagaRole.COMPLIANCE, HIBRIDO, "Sao Paulo", "SP", -23.5505, -46.6333,
                        List.of("Compliance", "PLD", "Regulatório", "Banco Central", "Direito"),
                        """
                        Atuação no time de Prevenção à Lavagem de Dinheiro (PLD/FT).

                        Responsabilidades:
                        - Analisar alertas de operações suspeitas e elaborar dossiês;
                        - Acompanhar normas do Banco Central e do COAF;
                        - Apoiar auditorias internas e externas;
                        - Revisar políticas e treinamentos de compliance.

                        Requisitos: Direito, Administração, Economia ou Contábeis, experiência em compliance \
                        bancário. Diferenciais: certificação CPA-20 ou CPLD.""",
                        "Plano de saúde, PLR, vale-refeição, previdência privada.",
                        "PADRAO"),
                new VagaSeed("AMBEV", "Analista Financeiro - FP&A", "7600.00", 1,
                        VagaRole.FINANCEIRO, HIBRIDO, "Sao Paulo", "SP", -23.5505, -46.6333,
                        List.of("FP&A", "Orçamento", "Finanças", "Excel", "Análise de resultados"),
                        """
                        Vaga para analista de planejamento financeiro (FP&A).

                        Atividades:
                        - Elaborar orçamento anual e forecasts;
                        - Analisar DRE, variações e indicadores de rentabilidade;
                        - Preparar apresentações para a diretoria;
                        - Apoiar projetos de redução de custos.

                        Requisitos: Economia, Administração, Contábeis ou Engenharia, Excel avançado, \
                        conhecimento de contabilidade gerencial. Diferenciais: SAP, Power BI.""",
                        "Plano de saúde, vale-refeição, PLR, produtos da companhia.",
                        "PADRAO"));
    }

    // ------------------------------------------------------------------ candidatos

    private static List<CandidatoSeed> candidatos() {
        return List.of(
                new CandidatoSeed("Lucas Ferreira", "lucas.ferreira@candidatos.example.com",
                        "Desenvolvedor Backend Java | Spring Boot | Microsserviços",
                        """
                        Desenvolvedor backend com 4 anos de experiência construindo APIs REST e microsserviços \
                        em Java e Spring Boot. Trabalho com PostgreSQL, mensageria (RabbitMQ e Kafka), Docker e \
                        AWS. Gosto de código testável, arquitetura limpa e de acompanhar o sistema em produção \
                        com métricas e logs. Busco atuar em produtos de alta escala, preferencialmente no setor \
                        financeiro ou de e-commerce.""",
                        "Sao Paulo", "SP", "Universidade Presbiteriana Mackenzie", "Ciência da Computação", null, 2021,
                        List.of("Java", "Spring Boot", "Kotlin", "PostgreSQL", "RabbitMQ", "Kafka", "Docker", "AWS",
                                "JUnit", "Microsserviços", "APIs REST", "Git"),
                        List.of(
                                new ExperienciaSeed("Fintech Pagare", "Desenvolvedor Backend Pleno",
                                        "Desenvolvimento de microsserviços de pagamentos (PIX e boleto) em Java 17 e Spring Boot, "
                                                + "integrações via Kafka, redução de 40% na latência de conciliação.",
                                        LocalDate.of(2023, 2, 1), null),
                                new ExperienciaSeed("SoftHouse Atlântico", "Desenvolvedor Java Júnior",
                                        "Manutenção de APIs REST para clientes do varejo, criação de testes com JUnit e Mockito "
                                                + "e migração de aplicações monolíticas para Docker.",
                                        LocalDate.of(2021, 1, 1), LocalDate.of(2023, 1, 31))),
                        List.of(
                                new ProjetoSeed("API de carteira digital",
                                        "API de carteira com transferências, extrato e idempotência, publicada com Docker Compose.",
                                        List.of("Java", "Spring Boot", "PostgreSQL", "Docker", "Testcontainers")),
                                new ProjetoSeed("Processador de eventos de pedidos",
                                        "Consumidor Kafka com retry e dead-letter queue para processamento de pedidos.",
                                        List.of("Kotlin", "Kafka", "Spring Boot"))),
                        List.of(new CertificadoSeed("Oracle Certified Professional: Java SE 17 Developer", "Oracle", LocalDate.of(2023, 8, 10)),
                                new CertificadoSeed("AWS Certified Cloud Practitioner", "Amazon Web Services", LocalDate.of(2022, 11, 5))),
                        List.of(new IdiomaSeed("Português", FLUENTE), new IdiomaSeed("Inglês", AVANCADO))),

                new CandidatoSeed("Mariana Costa", "mariana.costa@candidatos.example.com",
                        "Desenvolvedora Frontend | React | TypeScript | Next.js",
                        """
                        Desenvolvedora frontend apaixonada por interfaces rápidas e acessíveis. Há 5 anos \
                        construo aplicações web com React, TypeScript e Next.js, sempre de perto com o time de \
                        design. Tenho experiência com design systems, testes automatizados (Jest, Testing \
                        Library, Cypress) e otimização de Core Web Vitals em e-commerce.""",
                        "Campinas", "SP", "Universidade Estadual de Campinas (Unicamp)", "Sistemas de Informação", null, 2020,
                        List.of("React", "TypeScript", "Next.js", "JavaScript", "HTML", "CSS", "Tailwind", "Jest",
                                "Cypress", "Acessibilidade", "Figma", "Web Performance"),
                        List.of(
                                new ExperienciaSeed("Loja Viva E-commerce", "Desenvolvedora Frontend Sênior",
                                        "Liderança técnica da migração do site para Next.js, melhoria de 35% no LCP e "
                                                + "criação de um design system com Storybook.",
                                        LocalDate.of(2022, 6, 1), null),
                                new ExperienciaSeed("Agência Pixel Norte", "Desenvolvedora Frontend",
                                        "Desenvolvimento de landing pages e dashboards em React para clientes de diversos setores.",
                                        LocalDate.of(2019, 3, 1), LocalDate.of(2022, 5, 31))),
                        List.of(
                                new ProjetoSeed("Design system acessível",
                                        "Biblioteca de componentes React com foco em WCAG 2.1 AA, documentada em Storybook.",
                                        List.of("React", "TypeScript", "Storybook", "Acessibilidade")),
                                new ProjetoSeed("Catálogo de produtos com SSR",
                                        "Vitrine com Next.js, renderização no servidor e busca facetada.",
                                        List.of("Next.js", "TypeScript", "Tailwind"))),
                        List.of(new CertificadoSeed("Meta Front-End Developer", "Meta / Coursera", LocalDate.of(2023, 4, 20))),
                        List.of(new IdiomaSeed("Português", FLUENTE), new IdiomaSeed("Inglês", AVANCADO),
                                new IdiomaSeed("Espanhol", INTERMEDIARIO))),

                new CandidatoSeed("Rafael Almeida", "rafael.almeida@candidatos.example.com",
                        "Cientista de Dados | Machine Learning | Python | SQL",
                        """
                        Cientista de dados com formação em Estatística e 4 anos de experiência em modelagem \
                        preditiva. Desenvolvo modelos de classificação e regressão com Python, scikit-learn e \
                        LightGBM, construo pipelines de dados com Spark e Airflow e comunico resultados para \
                        áreas de negócio. Tenho interesse especial em risco de crédito e detecção de fraude.""",
                        "Belo Horizonte", "MG", "Universidade Federal de Minas Gerais (UFMG)", "Estatística", null, 2020,
                        List.of("Python", "SQL", "pandas", "scikit-learn", "LightGBM", "Spark", "Airflow", "Estatística",
                                "Machine Learning", "AWS", "Power BI"),
                        List.of(
                                new ExperienciaSeed("Crédito Fácil Financeira", "Cientista de Dados Pleno",
                                        "Desenvolvimento de modelo de score de crédito com LightGBM que reduziu a inadimplência "
                                                + "em 12%; monitoramento de drift e retreino automatizado.",
                                        LocalDate.of(2022, 4, 1), null),
                                new ExperienciaSeed("Instituto de Pesquisa Mineiro", "Analista de Dados",
                                        "Análises estatísticas, construção de ETLs em Python/SQL e dashboards em Power BI.",
                                        LocalDate.of(2020, 2, 1), LocalDate.of(2022, 3, 31))),
                        List.of(
                                new ProjetoSeed("Detecção de fraude em transações",
                                        "Modelo de detecção de fraude com dados desbalanceados, SMOTE e avaliação por AUC-PR.",
                                        List.of("Python", "scikit-learn", "XGBoost")),
                                new ProjetoSeed("Pipeline de dados públicos",
                                        "Pipeline em Airflow que ingere dados abertos e publica um lakehouse em Parquet.",
                                        List.of("Airflow", "Spark", "AWS S3"))),
                        List.of(new CertificadoSeed("AWS Certified Data Engineer - Associate", "Amazon Web Services", LocalDate.of(2024, 3, 15)),
                                new CertificadoSeed("Machine Learning Specialization", "DeepLearning.AI / Coursera", LocalDate.of(2021, 9, 1))),
                        List.of(new IdiomaSeed("Português", FLUENTE), new IdiomaSeed("Inglês", AVANCADO))),

                new CandidatoSeed("Juliana Rocha", "juliana.rocha@candidatos.example.com",
                        "Product Designer | UX/UI | Pesquisa com usuários",
                        """
                        Product designer com 5 anos de experiência em produtos digitais B2C e B2B. Atuo de ponta \
                        a ponta no processo de design: pesquisa com usuários, definição de problemas, fluxos, \
                        prototipação no Figma e testes de usabilidade. Contribuí com design systems e acredito em \
                        decisões guiadas por dados qualitativos e quantitativos.""",
                        "Sao Paulo", "SP", "Universidade de São Paulo (USP)", "Design", null, 2019,
                        List.of("Figma", "UX Research", "UI Design", "Prototipação", "Design System",
                                "Testes de usabilidade", "Design Thinking", "Acessibilidade", "Mixpanel"),
                        List.of(
                                new ExperienciaSeed("App Saúde+", "Product Designer Pleno",
                                        "Redesenho do fluxo de agendamento, aumentando a conversão em 18%; condução de "
                                                + "entrevistas e testes de usabilidade quinzenais.",
                                        LocalDate.of(2021, 8, 1), null),
                                new ExperienciaSeed("Studio Forma", "UI Designer",
                                        "Criação de interfaces para aplicativos e sites, guias de estilo e protótipos interativos.",
                                        LocalDate.of(2019, 1, 1), LocalDate.of(2021, 7, 31))),
                        List.of(new ProjetoSeed("Pesquisa de jornada omnichannel",
                                "Estudo de jornada de compra combinando entrevistas, diário de uso e survey com 600 respostas.",
                                List.of("UX Research", "Miro", "Figma"))),
                        List.of(new CertificadoSeed("Google UX Design Professional Certificate", "Google / Coursera", LocalDate.of(2020, 10, 1))),
                        List.of(new IdiomaSeed("Português", FLUENTE), new IdiomaSeed("Inglês", INTERMEDIARIO))),

                new CandidatoSeed("Camila Santos", "camila.santos@candidatos.example.com",
                        "Enfermeira | Terapia Intensiva | COREN-SP ativo",
                        """
                        Enfermeira com 6 anos de experiência em ambiente hospitalar, sendo 4 em UTI adulto. \
                        Experiência em pacientes críticos, ventilação mecânica, drogas vasoativas e liderança de \
                        equipes técnicas em plantões 12x36. Comprometida com protocolos de segurança do paciente, \
                        humanização do cuidado e educação continuada.""",
                        "Sao Paulo", "SP", "Escola de Enfermagem da USP", "Enfermagem", null, 2018,
                        List.of("Terapia intensiva", "SAE", "Ventilação mecânica", "Segurança do paciente",
                                "Liderança de equipe", "BLS", "ACLS", "Controle de infecção"),
                        List.of(
                                new ExperienciaSeed("Hospital São Lucas da Zona Sul", "Enfermeira de UTI Adulto",
                                        "Assistência a pacientes críticos, supervisão de 6 técnicos por plantão e atuação "
                                                + "na comissão de controle de infecção hospitalar.",
                                        LocalDate.of(2020, 5, 1), null),
                                new ExperienciaSeed("Pronto-Socorro Municipal Vila Nova", "Enfermeira Assistencial",
                                        "Atendimento de urgência e emergência, classificação de risco (Manchester).",
                                        LocalDate.of(2018, 3, 1), LocalDate.of(2020, 4, 30))),
                        List.of(),
                        List.of(new CertificadoSeed("Pós-graduação em Terapia Intensiva", "Faculdade de Ciências da Saúde", LocalDate.of(2021, 12, 15)),
                                new CertificadoSeed("ACLS - Suporte Avançado de Vida em Cardiologia", "American Heart Association", LocalDate.of(2024, 2, 10))),
                        List.of(new IdiomaSeed("Português", FLUENTE), new IdiomaSeed("Inglês", BASICO))),

                new CandidatoSeed("Pedro Henrique Oliveira", "pedro.oliveira@candidatos.example.com",
                        "Engenheiro Mecânico | Análise Estrutural | CATIA | FEM",
                        """
                        Engenheiro mecânico com ênfase em projeto e análise estrutural. Tenho 3 anos de \
                        experiência com modelagem 3D em CATIA V5, análises por elementos finitos (Nastran/Patran \
                        e ANSYS) e elaboração de relatórios técnicos. Também atuei em melhoria contínua na \
                        manufatura com ferramentas Lean. Busco oportunidades no setor aeroespacial.""",
                        "Sao Jose dos Campos", "SP", "Universidade Federal de São Paulo (Unifesp)", "Engenharia Mecânica", null, 2021,
                        List.of("CATIA V5", "Nastran", "Patran", "ANSYS", "Elementos finitos", "Resistência dos materiais",
                                "Lean Manufacturing", "Desenho técnico", "MATLAB"),
                        List.of(
                                new ExperienciaSeed("AeroParts Usinagem de Precisão", "Engenheiro de Projetos",
                                        "Projeto de dispositivos e componentes usinados para a indústria aeronáutica, "
                                                + "análises estruturais por FEM e interface com clientes.",
                                        LocalDate.of(2022, 1, 1), null),
                                new ExperienciaSeed("Metalúrgica Vale do Paraíba", "Estagiário de Engenharia",
                                        "Apoio em projetos Kaizen e elaboração de instruções de trabalho.",
                                        LocalDate.of(2020, 6, 1), LocalDate.of(2021, 12, 31))),
                        List.of(new ProjetoSeed("Análise de fadiga em suporte de trem de pouso",
                                "Trabalho de conclusão de curso com análise de fadiga por elementos finitos.",
                                List.of("Nastran", "Patran", "CATIA V5"))),
                        List.of(new CertificadoSeed("Lean Six Sigma Green Belt", "Instituto de Qualidade", LocalDate.of(2022, 9, 1))),
                        List.of(new IdiomaSeed("Português", FLUENTE), new IdiomaSeed("Inglês", AVANCADO))),

                new CandidatoSeed("Beatriz Lima", "beatriz.lima@candidatos.example.com",
                        "Analista de Marketing Digital | CRM | Mídia de Performance",
                        """
                        Profissional de marketing digital com 4 anos de experiência em CRM, automação de \
                        marketing e mídia paga. Estruturei réguas de relacionamento em Salesforce Marketing Cloud \
                        e RD Station e gerenciei campanhas em Google Ads e Meta Ads com foco em ROAS. Trabalho \
                        orientada a dados, com GA4, Looker Studio e testes A/B.""",
                        "Sao Paulo", "SP", "ESPM", "Publicidade e Propaganda", null, 2020,
                        List.of("CRM", "Automação de marketing", "Salesforce Marketing Cloud", "RD Station", "Google Ads",
                                "Meta Ads", "Google Analytics 4", "Looker Studio", "Testes A/B", "E-mail marketing"),
                        List.of(
                                new ExperienciaSeed("Bela Pele Cosméticos", "Analista de CRM",
                                        "Criação de jornadas de relacionamento e reativação, aumentando a recompra em 22%.",
                                        LocalDate.of(2022, 3, 1), null),
                                new ExperienciaSeed("Agência Clique Certo", "Assistente de Mídia Paga",
                                        "Gestão de campanhas de performance para e-commerces de moda e varejo.",
                                        LocalDate.of(2020, 1, 1), LocalDate.of(2022, 2, 28))),
                        List.of(new ProjetoSeed("Régua de boas-vindas omnichannel",
                                "Jornada de onboarding com e-mail, push e WhatsApp segmentada por comportamento.",
                                List.of("Salesforce Marketing Cloud", "SQL", "Testes A/B"))),
                        List.of(new CertificadoSeed("Google Ads Search Certification", "Google", LocalDate.of(2024, 1, 20)),
                                new CertificadoSeed("Certificação em Inbound Marketing", "HubSpot Academy", LocalDate.of(2021, 6, 1))),
                        List.of(new IdiomaSeed("Português", FLUENTE), new IdiomaSeed("Inglês", INTERMEDIARIO))),

                new CandidatoSeed("Thiago Martins", "thiago.martins@candidatos.example.com",
                        "Analista de Logística e Supply Chain | WMS | S&OP | Power BI",
                        """
                        Engenheiro de produção com 5 anos de experiência em logística e supply chain. Atuei em \
                        centros de distribuição com WMS, gestão de indicadores de armazenagem e expedição, e no \
                        processo de S&OP e planejamento de demanda. Uso Excel avançado, SQL e Power BI para \
                        apoiar decisões e conduzo projetos de melhoria com Lean Six Sigma.""",
                        "Jundiai", "SP", "Faculdade de Tecnologia (Fatec) Jundiaí", "Engenharia de Produção", null, 2019,
                        List.of("Logística", "Supply Chain", "WMS", "S&OP", "Planejamento de demanda", "Power BI",
                                "Excel avançado", "SQL", "SAP", "Lean Six Sigma"),
                        List.of(
                                new ExperienciaSeed("TransRápido Logística", "Analista de Logística Pleno",
                                        "Gestão de indicadores de CD com 40 mil pedidos/dia, implantação de novo layout de "
                                                + "picking com ganho de 15% de produtividade.",
                                        LocalDate.of(2021, 7, 1), null),
                                new ExperienciaSeed("Distribuidora Paulista de Alimentos", "Assistente de Planejamento",
                                        "Apoio ao processo de S&OP, previsão de demanda e controle de estoques no SAP.",
                                        LocalDate.of(2019, 2, 1), LocalDate.of(2021, 6, 30))),
                        List.of(new ProjetoSeed("Dashboard de produtividade do CD",
                                "Painel em Power BI integrado ao WMS com indicadores por turno e operador.",
                                List.of("Power BI", "SQL", "Excel"))),
                        List.of(new CertificadoSeed("Lean Six Sigma Green Belt", "Instituto de Qualidade", LocalDate.of(2022, 5, 1))),
                        List.of(new IdiomaSeed("Português", FLUENTE), new IdiomaSeed("Inglês", INTERMEDIARIO),
                                new IdiomaSeed("Espanhol", BASICO))));
    }

    // ------------------------------------------------------------------ persistência

    private TipoDeEtapa systemStage(TipoDeEtapaRepository repository, String codigo, String nome, String descricao) {
        return repository.findByCodigoAndCompanyProfileIsNull(codigo)
                .orElseGet(() -> {
                    TipoDeEtapa etapa = new TipoDeEtapa(null, nome, descricao);
                    etapa.setCodigo(codigo);
                    return repository.save(etapa);
                });
    }

    private CompanyProfile company(UserRepository userRepository, CompanyProfileRepository companyProfileRepository,
            BCryptPasswordEncoder passwordEncoder, EmpresaSeed seed) {

        User user = userRepository.findByEmail(seed.email()).orElseGet(() -> userRepository.save(new User(
                seed.nome(), seed.email(), passwordEncoder.encode(SENHA_EMPRESA), UserRole.COMPANY.name(), true)));

        return companyProfileRepository.findByUserId(user.getId()).orElseGet(() -> {
            CompanyProfile profile = new CompanyProfile(user, seed.nome());
            profile.setIndustry(seed.setor());
            profile.setWebsite(seed.site());
            profile.setCity(seed.cidade());
            profile.setState(seed.uf());
            profile.setDescription(seed.descricao());

            
            profile.setLogoUrl(avatarUrl("initials", seed.nome()));
            profile.setLatitude(seed.lat());
            profile.setLongitude(seed.lon());
            return companyProfileRepository.save(profile);
        });
    }

    private void createJobIfAbsent(VagaRepository vagaRepository, CompanyProfile company, VagaSeed seed,
            List<TipoDeEtapa> etapas) {

        boolean exists = vagaRepository.findByEmpresaId(company.getId()).stream()
                .anyMatch(job -> job.getTitulo().equals(seed.titulo()));
        if (exists) {
            return;
        }

        Vaga job = new Vaga();
        job.setTitulo(seed.titulo());
        job.setSalario(new BigDecimal(seed.salario()));
        job.setQuantidadeVagas(seed.quantidade());
        job.setDescricao(seed.descricao());
        job.setBeneficios(seed.beneficios());
        job.setEmpresa(company);
        job.setCidade(seed.cidade());
        job.setEstado(seed.uf());
        job.setLatitude(seed.lat());
        job.setLongitude(seed.lon());
        job.setCategoria(seed.categoria());
        job.setModalidade(seed.modalidade());
        job.setMetaTags(new java.util.ArrayList<>(seed.tags()));
        job.setAtiva(true);
        java.util.List<VagaEtapa> vagaEtapas = new java.util.ArrayList<>();
        for (int i = 0; i < etapas.size(); i++) {
            vagaEtapas.add(new VagaEtapa(job, etapas.get(i), i + 1));
        }
        job.setEtapas(vagaEtapas);
        vagaRepository.save(job);
    }

    private void candidate(CandidateProfileRepository candidateProfileRepository, UserRepository userRepository,
            BCryptPasswordEncoder passwordEncoder, CandidatoSeed seed) {

        User user = userRepository.findByEmail(seed.email()).orElseGet(() -> userRepository.save(new User(
                seed.nome(), seed.email(), passwordEncoder.encode(SENHA_CANDIDATO), UserRole.CANDIDATE.name(), true)));

        if (candidateProfileRepository.findByUserId(user.getId()).isPresent()) {
            return;
        }

        CandidateProfile profile = new CandidateProfile(user);
        profile.setHeadline(seed.headline());
        profile.setSummary(seed.resumo());
        profile.setCity(seed.cidade());
        profile.setState(seed.uf());
        profile.setInstitution(seed.instituicao());
        profile.setCourse(seed.curso());
        profile.setCurrentSemester(seed.semestre());
        profile.setExpectedGraduationYear(seed.conclusao());
        profile.setProfileImageUrl(avatarUrl("notionists", seed.nome()));
        profile.setSkills(new java.util.ArrayList<>(seed.skills()));

        seed.experiencias().forEach(exp -> profile.getExperiences().add(new CandidateExperience(
                profile, exp.empresa(), exp.cargo(), exp.descricao(), exp.inicio(), exp.fim(), exp.fim() == null)));
        seed.projetos().forEach(proj -> profile.getProjects().add(new CandidateProject(
                profile, proj.titulo(), proj.descricao(), null, new java.util.ArrayList<>(proj.ferramentas()))));
        seed.certificados().forEach(cert -> profile.getCertificates().add(new CandidateCertificate(
                profile, cert.nome(), cert.emissor(), cert.data(), null)));
        seed.idiomas().forEach(idioma -> profile.getLanguages().add(new CandidateLanguage(
                profile, idioma.idioma(), idioma.nivel())));

        candidateProfileRepository.save(profile);
    }

    private static String avatarUrl(String estilo, String seed) {
        return "https://api.dicebear.com/9.x/" + estilo + "/png?seed="
                + URLEncoder.encode(seed, StandardCharsets.UTF_8).replace("+", "%20");
    }

    /*
     * Resultado esperado da recomendação (top vagas para cada candidato):
     *
     *  Lucas Ferreira   -> Backend Nubank, Java iFood, Java TOTVS
     *  Mariana Costa    -> Frontend Mercado Livre, Frontend Magalu
     *  Rafael Almeida   -> Cientista de Dados Nubank, Engenheiro de Dados Itaú
     *  Juliana Rocha    -> Product Designer iFood, UX Researcher Magalu
     *  Camila Santos    -> Enfermagem UTI e Centro Cirúrgico Einstein
     *  Pedro Henrique   -> Estruturas e Manufatura Embraer, Manutenção WEG
     *  Beatriz Lima     -> Marketing/CRM Natura, Mídia de Performance Magalu
     *  Thiago Martins   -> Logística Mercado Livre, Supply Chain Ambev
     *
     *  Compliance Itaú e FP&A Ambev são "distratoras": não devem aparecer no topo de ninguém.
     */
}
