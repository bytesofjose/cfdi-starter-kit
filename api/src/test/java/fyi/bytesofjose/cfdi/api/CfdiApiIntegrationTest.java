package fyi.bytesofjose.cfdi.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import fyi.bytesofjose.cfdi.pac.CfdiUuid;
import fyi.bytesofjose.cfdi.stamp.FolioStore;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
    "spring.datasource.url=jdbc:h2:mem:cfdiapi;DB_CLOSE_DELAY=-1",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.datasource.driver-class-name=org.h2.Driver"
})
class CfdiApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private FolioStore folioStore;

    @Test
    @DisplayName("AC2: el stamp via API persiste el folio en el almacen y devuelve su UUID")
    void stampPersistsFolio() throws Exception {
        String uuid = stampValid();

        assertThat(CfdiUuid.parse(uuid).orElseThrow().value()).isEqualTo(uuid);
        assertThat(folioStore.findByUuid(CfdiUuid.parse(uuid).orElseThrow())).isPresent();
    }

    @Test
    @DisplayName("Verify despues del stamp devuelve estado timbrado")
    void verifyAfterStampReturnsTimbrado() throws Exception {
        String uuid = stampValid();

        mockMvc.perform(get("/api/verify/{uuid}", uuid))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.uuid").value(uuid))
                .andExpect(jsonPath("$.estado").value("timbrado"));
    }

    @Test
    @DisplayName("Cancel con motivo 02 voltea el estado a cancelado y verify lo refleja")
    void cancelFlipsEstado() throws Exception {
        String uuid = stampValid();

        mockMvc.perform(post("/api/cancel/{uuid}", uuid)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"02\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("cancelado"));

        mockMvc.perform(get("/api/verify/{uuid}", uuid))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("cancelado"));
    }

    @Test
    @DisplayName("Receptor desconocido devuelve 400 VALIDATION tipado")
    void unknownReceptorReturnsValidation() throws Exception {
        mockMvc.perform(post("/api/stamp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(stampBody("XAXX010101000")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION"));
    }

    @Test
    @DisplayName("Verify de UUID desconocido devuelve 404 NOT_FOUND tipado")
    void verifyUnknownReturnsNotFound() throws Exception {
        mockMvc.perform(get("/api/verify/{uuid}", "11111111-1111-1111-1111-111111111111"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    private String stampValid() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/stamp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(stampBody("BBB020202BBB")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("timbrado"))
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.uuid");
    }

    private String stampBody(String receptorRfc) {
        return """
                {"emisorRfc":"AAA010101AAA","receptorRfc":"%s","total":100.00,"concepto":"Venta"}"""
                .formatted(receptorRfc);
    }
}
