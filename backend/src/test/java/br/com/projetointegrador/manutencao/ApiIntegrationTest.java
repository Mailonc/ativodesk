package br.com.projetointegrador.manutencao;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:manutencao-tests;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@Transactional
class ApiIntegrationTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void cadastraComputadorERecusaPatrimonioDuplicadoSemDiferenciarMaiusculas() throws Exception {
        String computador = """
                {"patrimonio":"ti-001","marca":"Dell","modelo":"Latitude","numeroSerie":"SN-1","localizacao":"Sala 1"}
                """;
        mockMvc.perform(post("/api/computadores").contentType(MediaType.APPLICATION_JSON).content(computador))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.patrimonio").value("TI-001"));
        mockMvc.perform(post("/api/computadores").contentType(MediaType.APPLICATION_JSON)
                        .content(computador.replace("ti-001", "TI-001")))
                .andExpect(status().isConflict());
    }

    @Test
    void rejeitaComputadorSemCamposObrigatorios() throws Exception {
        mockMvc.perform(post("/api/computadores").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").exists());
    }

    @Test
    void encaminhaRotasDoAngularParaOIndiceDaAplicacao() throws Exception {
        mockMvc.perform(get("/computadores"))
                .andExpect(forwardedUrl("/index.html"));
        mockMvc.perform(get("/manutencoes"))
                .andExpect(forwardedUrl("/index.html"));
    }

    @Test
    void cadastraComImagemPadraoSemDependerDaPesquisaExterna() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/computadores").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"patrimonio":"TI-SEM-IMAGEM","marca":"Marca QA","modelo":"Modelo QA",
                                 "numeroSerie":"SN-SEM-IMAGEM","localizacao":"Sala QA","imagemPadrao":true}
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        assertTrue(objectMapper.readTree(result.getResponse().getContentAsString()).get("imagem").isNull());
    }

    @Test
    void pesquisaAtualizaComputadorERefleteNoDashboard() throws Exception {
        String sufixo = UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
        String patrimonio = "QA-" + sufixo;
        String numeroSerie = "SN-" + sufixo;
        long totalAntes = objectMapper.readTree(mockMvc.perform(get("/api/dashboard"))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString())
                .get("totalComputadores").asLong();

        MvcResult created = mockMvc.perform(post("/api/computadores").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"patrimonio":"%s","marca":"Lenovo","modelo":"ThinkPad","numeroSerie":"%s","localizacao":"Sala QA"}
                                """.formatted(patrimonio, numeroSerie)))
                .andExpect(status().isCreated())
                .andReturn();
        long computerId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/computadores").param("busca", numeroSerie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].patrimonio").value(patrimonio));

        mockMvc.perform(put("/api/computadores/{id}", computerId).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"patrimonio":"%s","marca":"Lenovo","modelo":"ThinkPad X1","numeroSerie":"%s","localizacao":"Sala QA"}
                                """.formatted(patrimonio, numeroSerie)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modelo").value("ThinkPad X1"));

        mockMvc.perform(get("/api/computadores/{id}", computerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modelo").value("ThinkPad X1"));
        mockMvc.perform(get("/api/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalComputadores").value(totalAntes + 1));
        mockMvc.perform(get("/api/computadores").header("Origin", "http://localhost:4200"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:4200"));
    }

    @Test
    void permitePreflightCorsDoNavegadorIntegradoDoVsCode() throws Exception {
        mockMvc.perform(options("/api/computadores")
                        .header("Origin", "http://localhost:43607")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:43607"))
                .andExpect(header().string("Access-Control-Allow-Methods", org.hamcrest.Matchers.containsString("POST")));
    }

    @Test
    void registraManutencaoVinculadaEExigeDadosParaConcluir() throws Exception {
        MvcResult computerResult = mockMvc.perform(post("/api/computadores").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"patrimonio":"TI-002","marca":"Lenovo","modelo":"ThinkPad","numeroSerie":"SN-2","localizacao":"Sala 2"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long computerId = objectMapper.readTree(computerResult.getResponse().getContentAsString()).get("id").asLong();

        MvcResult maintenanceResult = mockMvc.perform(post("/api/manutencoes").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"computadorId":%d,"defeito":"Não liga","dataAbertura":"2026-12-01","dataConclusao":null,"solucao":null,"status":"PENDENTE"}
                                """.formatted(computerId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.patrimonio").value("TI-002"))
                .andReturn();
        long maintenanceId = objectMapper.readTree(maintenanceResult.getResponse().getContentAsString()).get("id").asLong();

        String inProgress = """
                {"computadorId":%d,"defeito":"Não liga","dataAbertura":"2026-12-01","dataConclusao":null,"solucao":null,"status":"EM_MANUTENCAO"}
                """.formatted(computerId);
        mockMvc.perform(put("/api/manutencoes/{id}", maintenanceId).contentType(MediaType.APPLICATION_JSON).content(inProgress))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EM_MANUTENCAO"));
        mockMvc.perform(get("/api/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.emManutencao").value(1));

        String incomplete = """
                {"computadorId":%d,"defeito":"Não liga","dataAbertura":"2026-12-01","dataConclusao":null,"solucao":null,"status":"CONCLUIDA"}
                """.formatted(computerId);
        mockMvc.perform(put("/api/manutencoes/{id}", maintenanceId).contentType(MediaType.APPLICATION_JSON).content(incomplete))
                .andExpect(status().isConflict());

        String complete = """
                {"computadorId":%d,"defeito":"Não liga","dataAbertura":"2026-12-01","dataConclusao":"2026-12-02","solucao":"Fonte substituída","status":"CONCLUIDA"}
                """.formatted(computerId);
        mockMvc.perform(put("/api/manutencoes/{id}", maintenanceId).contentType(MediaType.APPLICATION_JSON).content(complete))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONCLUIDA"))
                .andExpect(jsonPath("$.solucao").value("Fonte substituída"));
        mockMvc.perform(get("/api/computadores/{id}/manutencoes", computerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(maintenanceId));
        mockMvc.perform(get("/api/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalManutencoes").value(1))
                .andExpect(jsonPath("$.concluidas").value(1));
    }

    @Test
    void persistePrevisaoDeSaidaERejeitaDataAnteriorAEntrada() throws Exception {
        MvcResult computerResult = mockMvc.perform(post("/api/computadores").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"patrimonio":"TI-PREVISAO","marca":"Dell","modelo":"Latitude","numeroSerie":"SN-PREVISAO","localizacao":"Sala QA"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long computerId = objectMapper.readTree(computerResult.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/manutencoes").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"computadorId":%d,"defeito":"Tela sem imagem","dataAbertura":"2026-12-10",
                                 "previsaoSaida":"2026-12-09","dataConclusao":null,"solucao":null,"status":"PENDENTE"}
                                """.formatted(computerId)))
                .andExpect(status().isConflict());

        MvcResult result = mockMvc.perform(post("/api/manutencoes").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"computadorId":%d,"defeito":"Tela sem imagem","dataAbertura":"2026-12-10",
                                 "previsaoSaida":"2026-12-15","dataConclusao":null,"solucao":null,"status":"PENDENTE"}
                                """.formatted(computerId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.previsaoSaida").value("2026-12-15"))
                .andReturn();

        long maintenanceId = objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
        mockMvc.perform(get("/api/manutencoes/{id}", maintenanceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.previsaoSaida").value("2026-12-15"));
    }
}
