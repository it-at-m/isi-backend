package de.muenchen.isi.api.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import de.muenchen.isi.TestConstants;
import de.muenchen.isi.api.advice.RestExceptionHandler;
import de.muenchen.isi.api.dto.common.PlatzverteilungEintragDto;
import de.muenchen.isi.api.dto.infrastruktureinrichtung.GrundschuleDto;
import de.muenchen.isi.api.dto.infrastruktureinrichtung.HausFuerKinderDto;
import de.muenchen.isi.api.dto.infrastruktureinrichtung.HortDto;
import de.muenchen.isi.api.dto.infrastruktureinrichtung.InfrastruktureinrichtungDto;
import de.muenchen.isi.api.dto.infrastruktureinrichtung.KindergartenDto;
import de.muenchen.isi.api.dto.infrastruktureinrichtung.KinderkrippeDto;
import de.muenchen.isi.api.dto.infrastruktureinrichtung.NachbarschaftstreffDto;
import de.muenchen.isi.api.dto.infrastruktureinrichtung.SchuleDto;
import de.muenchen.isi.api.dto.infrastruktureinrichtung.TagesheimDto;
import de.muenchen.isi.api.mapper.InfrastruktureinrichtungApiMapper;
import de.muenchen.isi.domain.exception.EntityIsReferencedException;
import de.muenchen.isi.domain.exception.EntityNotFoundException;
import de.muenchen.isi.domain.exception.InvalidTypeException;
import de.muenchen.isi.domain.exception.OptimisticLockingException;
import de.muenchen.isi.domain.exception.ReportingException;
import de.muenchen.isi.domain.model.infrastruktureinrichtung.InfrastruktureinrichtungModel;
import de.muenchen.isi.domain.service.BauvorhabenService;
import de.muenchen.isi.domain.service.InfrastruktureinrichtungService;
import de.muenchen.isi.infrastructure.entity.enums.lookup.AnlassPlanung;
import de.muenchen.isi.infrastructure.entity.enums.lookup.Einrichtungstraeger;
import de.muenchen.isi.infrastructure.entity.enums.lookup.InfrastruktureinrichtungTyp;
import de.muenchen.isi.infrastructure.entity.enums.lookup.StatusInfrastruktureinrichtung;
import de.muenchen.isi.infrastructure.entity.enums.lookup.UncertainBoolean;
import de.muenchen.isi.infrastructure.repository.InfrastruktureinrichtungRepository;
import de.muenchen.isi.security.AuthenticationUtils;
import io.micrometer.tracing.Tracer;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc(addFilters = false)
@WebMvcTest(controllers = InfrastruktureinrichtungController.class)
@Import(RestExceptionHandler.class)
@ActiveProfiles(profiles = { TestConstants.SPRING_UNIT_TEST_PROFILE, TestConstants.SPRING_NO_SECURITY_PROFILE })
class InfrastruktureinrichtungControllerTest {

    @org.springframework.boot.test.context.TestConfiguration
    static class TestConfig {

        @org.springframework.context.annotation.Bean
        public com.fasterxml.jackson.databind.ObjectMapper objectMapper() {
            final var mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            // auto-detect and register available modules (JSR310, Jdk8, ParameterNames, ...)
            mapper.findAndRegisterModules();
            mapper.configure(com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
            return mapper;
        }
    }

    // RestExceptionHandler depends on Tracer
    @MockitoBean
    private Tracer tracer;

    // RequestResponseLoggingFilter depends on AuthenticationUtils
    @MockitoBean
    private AuthenticationUtils authenticationUtils;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private InfrastruktureinrichtungService infrastruktureinrichtungService;

    @MockitoBean
    private BauvorhabenService bauvorhabenService;

    @MockitoBean
    private InfrastruktureinrichtungApiMapper infrastruktureinrichtungApiMapper;

    @MockitoBean
    private InfrastruktureinrichtungRepository infrastruktureinrichtungRepository;

    @Test
    void getInfrastruktureinrichtungById_shouldReturnOk() throws Exception {
        final var id = UUID.randomUUID();
        final InfrastruktureinrichtungModel model = mock(InfrastruktureinrichtungModel.class);
        final InfrastruktureinrichtungDto dto = new NachbarschaftstreffDto();
        dto.setId(id);
        dto.setNameEinrichtung("Test-Einrichtung");

        when(this.infrastruktureinrichtungService.getInfrastruktureinrichtungById(eq(id))).thenReturn(model);
        when(this.infrastruktureinrichtungApiMapper.model2Dto(eq(model))).thenReturn(dto);

        this.mockMvc
            .perform(get("/infrastruktureinrichtung/" + id))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.id").value(id.toString()))
            .andExpect(jsonPath("$.nameEinrichtung").value("Test-Einrichtung"));
    }

    @Test
    void getInfrastruktureinrichtungById_whenNotFound_shouldReturn404() throws Exception {
        final var id = UUID.randomUUID();
        when(this.infrastruktureinrichtungService.getInfrastruktureinrichtungById(eq(id))).thenThrow(
            new EntityNotFoundException("not found")
        );

        this.mockMvc.perform(get("/infrastruktureinrichtung/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void createInfrastruktureinrichtung_shouldReturnCreated() throws Exception {
        final GrundschuleDto request = new GrundschuleDto();
        request.setSchule(new SchuleDto());
        request.getSchule().setAnzahlKlassen(4);
        request.getSchule().setAnzahlPlaetze(40);
        request.getSchule().setEinrichtungstraeger(Einrichtungstraeger.STAEDTISCHE_EINRICHTUNG);
        request.setInfrastruktureinrichtungTyp(InfrastruktureinrichtungTyp.GRUNDSCHULE);
        request.setNameEinrichtung("Grundschule");
        request.setStatus(StatusInfrastruktureinrichtung.BESTAND);
        request.setAnlassPlanung(AnlassPlanung.SCHLIESSUNG);

        final InfrastruktureinrichtungModel model = mock(InfrastruktureinrichtungModel.class);
        final InfrastruktureinrichtungDto savedDto = new GrundschuleDto();
        savedDto.setId(UUID.randomUUID());
        savedDto.setNameEinrichtung("Grundschule");

        when(this.infrastruktureinrichtungApiMapper.dto2Model(any(InfrastruktureinrichtungDto.class))).thenReturn(
            model
        );
        when(this.infrastruktureinrichtungService.saveInfrastruktureinrichtung(eq(model))).thenReturn(model);
        when(this.infrastruktureinrichtungApiMapper.model2Dto(eq(model))).thenReturn(savedDto);

        this.mockMvc
            .perform(
                post("/infrastruktureinrichtung")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(this.objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(savedDto.getId().toString()))
            .andExpect(jsonPath("$.nameEinrichtung").value("Grundschule"));
    }

    @Test
    void createInfrastruktureinrichtungBedarfsmeldungSozialplanung_Grundschule_shouldReturnForbidden() throws Exception {
        final GrundschuleDto request = new GrundschuleDto();
        request.setSchule(new SchuleDto());
        request.getSchule().setAnzahlKlassen(4);
        request.getSchule().setAnzahlPlaetze(40);
        request.getSchule().setEinrichtungstraeger(Einrichtungstraeger.STAEDTISCHE_EINRICHTUNG);
        request.setInfrastruktureinrichtungTyp(InfrastruktureinrichtungTyp.GRUNDSCHULE);
        request.setNameEinrichtung("Grundschule");
        request.setStatus(StatusInfrastruktureinrichtung.BESTAND);
        request.setAnlassPlanung(AnlassPlanung.SCHLIESSUNG);

        this.mockMvc
            .perform(
                post("/infrastruktureinrichtung/bedarfsmeldung_sozialplanung")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(this.objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isForbidden())
            .andExpect(result ->
                Assertions.assertTrue(
                    result.getResolvedException() instanceof InvalidTypeException,
                    () -> "Expected InvalidTypeException but was: " + result.getResolvedException()
                )
            );
    }

    @Test
    void createInfrastruktureinrichtungBedarfsmeldungKitaSchuleFlaeche_shouldReturnForbidden() throws Exception {
        final NachbarschaftstreffDto request = new NachbarschaftstreffDto();
        request.setInfrastruktureinrichtungTyp(InfrastruktureinrichtungTyp.NACHBARSCHAFTSTREFF);
        request.setNameEinrichtung("ASZ Riem");
        request.setStatus(StatusInfrastruktureinrichtung.UNGESICHERTE_PLANUNG);
        request.setSobonRelevant(UncertainBoolean.FALSE);
        request.setAnlassPlanung(AnlassPlanung.NEUBAU_BAU_GB);

        this.mockMvc
            .perform(
                post("/infrastruktureinrichtung/bedarfsmeldung_kita_schule_flaeche")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(this.objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isForbidden())
            .andExpect(result ->
                Assertions.assertTrue(
                    result.getResolvedException() instanceof InvalidTypeException,
                    () -> "Expected InvalidTypeException but was: " + result.getResolvedException()
                )
            );
    }

    @Test
    void createInfrastruktureinrichtungBedarfsmeldungKitaSchuleFlaeche_HausfuerKinder_shouldReturnCreated() throws Exception {
        final HausFuerKinderDto request = new HausFuerKinderDto();
        request.setInfrastruktureinrichtungTyp(InfrastruktureinrichtungTyp.HAUS_FUER_KINDER);
        request.setNameEinrichtung("Maikäfer");
        request.setStatus(StatusInfrastruktureinrichtung.GESICHERTE_PLANUNG);
        request.setEinrichtungstraeger(Einrichtungstraeger.ELTERN_KIND_INITIATIVE);
        request.setSobonRelevant(UncertainBoolean.TRUE);
        request.setFertigstellungsjahr(2026);
        request.setAnlassPlanung(AnlassPlanung.ERWEITERUNG_BESTEHENDER_EINRICHTUNG);

        final InfrastruktureinrichtungModel model = mock(InfrastruktureinrichtungModel.class);
        final InfrastruktureinrichtungDto savedDto = new HausFuerKinderDto();
        savedDto.setId(UUID.randomUUID());
        savedDto.setNameEinrichtung("Maikäfer");

        when(this.infrastruktureinrichtungApiMapper.dto2Model(any(InfrastruktureinrichtungDto.class))).thenReturn(
            model
        );
        when(this.infrastruktureinrichtungService.saveInfrastruktureinrichtung(eq(model))).thenReturn(model);
        when(this.infrastruktureinrichtungApiMapper.model2Dto(eq(model))).thenReturn(savedDto);

        this.mockMvc
            .perform(
                post("/infrastruktureinrichtung/bedarfsmeldung_kita_schule_flaeche")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(this.objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(savedDto.getId().toString()))
            .andExpect(jsonPath("$.nameEinrichtung").value("Maikäfer"));
    }

    @Test
    void createInfrastruktureinrichtungBedarfsmeldungSozialplanung_HausfuerKinder_shouldReturnForbidden() throws Exception {
        final HausFuerKinderDto request = new HausFuerKinderDto();
        request.setInfrastruktureinrichtungTyp(InfrastruktureinrichtungTyp.HAUS_FUER_KINDER);
        request.setNameEinrichtung("Maikäfer");
        request.setStatus(StatusInfrastruktureinrichtung.GESICHERTE_PLANUNG);
        request.setEinrichtungstraeger(Einrichtungstraeger.ELTERN_KIND_INITIATIVE);
        request.setSobonRelevant(UncertainBoolean.TRUE);
        request.setFertigstellungsjahr(2026);
        request.setAnlassPlanung(AnlassPlanung.ERWEITERUNG_BESTEHENDER_EINRICHTUNG);

        this.mockMvc
            .perform(
                post("/infrastruktureinrichtung/bedarfsmeldung_sozialplanung")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(this.objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isForbidden())
            .andExpect(result ->
                Assertions.assertTrue(
                    result.getResolvedException() instanceof InvalidTypeException,
                    () -> "Expected InvalidTypeException but was: " + result.getResolvedException()
                )
            );
    }

    @Test
    void createInfrastruktureinrichtungBedarfsmeldungKitaSchuleFlaeche_Grundschule_shouldReturnForbidden() throws Exception {
        final GrundschuleDto request = new GrundschuleDto();
        request.setSchule(new SchuleDto());
        request.setInfrastruktureinrichtungTyp(InfrastruktureinrichtungTyp.GRUNDSCHULE);
        request.setNameEinrichtung("Grundschule");
        request.setStatus(StatusInfrastruktureinrichtung.GESICHERTE_PLANUNG);
        request.setAnlassPlanung(AnlassPlanung.SCHLIESSUNG);
        request.getSchule().setAnzahlKlassen(3);
        request.getSchule().setAnzahlPlaetze(15);
        request.setFertigstellungsjahr(2025);

        this.mockMvc
            .perform(
                post("/infrastruktureinrichtung/bedarfsmeldung_kita_schule_flaeche")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(this.objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isForbidden())
            .andExpect(result ->
                Assertions.assertTrue(
                    result.getResolvedException() instanceof InvalidTypeException,
                    () -> "Expected InvalidTypeException but was: " + result.getResolvedException()
                )
            );
    }

    @Test
    void createInfrastruktureinrichtung_whenPlatzverteilungUngueltig_shouldReturnBadRequest() throws Exception {
        final var request = new KinderkrippeDto();
        request.setSobonRelevant(UncertainBoolean.FALSE);
        request.setInfrastruktureinrichtungTyp(InfrastruktureinrichtungTyp.KINDERKRIPPE);
        request.setNameEinrichtung("Kinderkrippe");
        request.setStatus(StatusInfrastruktureinrichtung.BESTAND);
        request.setAnlassPlanung(AnlassPlanung.UNSPECIFIED);
        request.setEinrichtungstraeger(Einrichtungstraeger.UNSPECIFIED);
        final var eintrag1 = new PlatzverteilungEintragDto();
        eintrag1.setPlanungsbereich("21_45");
        eintrag1.setAnteil(60);
        final var eintrag2 = new PlatzverteilungEintragDto();
        eintrag2.setPlanungsbereich("22_15");
        eintrag2.setAnteil(30);
        request.setVerteilungKitaplanungsbereiche(List.of(eintrag1, eintrag2));

        this.mockMvc
            .perform(
                post("/infrastruktureinrichtung")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(this.objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isBadRequest());

        verifyNoInteractions(this.infrastruktureinrichtungService);
    }

    @Test
    void createInfrastruktureinrichtung_whenOptimisticLocking_shouldReturnPreconditionFailed() throws Exception {
        final NachbarschaftstreffDto request = new NachbarschaftstreffDto();
        request.setSobonRelevant(UncertainBoolean.FALSE);
        request.setInfrastruktureinrichtungTyp(
            de.muenchen.isi.infrastructure.entity.enums.lookup.InfrastruktureinrichtungTyp.NACHBARSCHAFTSTREFF
        );
        request.setNameEinrichtung("Neu");
        request.setStatus(StatusInfrastruktureinrichtung.GESICHERTE_PLANUNG);
        request.setAnlassPlanung(AnlassPlanung.NEUBAU_BEBAUUNGSPLAN);

        final InfrastruktureinrichtungModel model = mock(InfrastruktureinrichtungModel.class);
        when(this.infrastruktureinrichtungApiMapper.dto2Model(any(InfrastruktureinrichtungDto.class))).thenReturn(
            model
        );
        when(this.infrastruktureinrichtungService.saveInfrastruktureinrichtung(eq(model))).thenThrow(
            new OptimisticLockingException("optimistic")
        );

        this.mockMvc
            .perform(
                post("/infrastruktureinrichtung")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(this.objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isPreconditionFailed());
    }

    @Test
    void updateInfrastruktureinrichtung_shouldReturnOk() throws Exception {
        final NachbarschaftstreffDto request = new NachbarschaftstreffDto();
        request.setSobonRelevant(UncertainBoolean.FALSE);
        request.setInfrastruktureinrichtungTyp(
            de.muenchen.isi.infrastructure.entity.enums.lookup.InfrastruktureinrichtungTyp.NACHBARSCHAFTSTREFF
        );
        request.setNameEinrichtung("Update");
        request.setStatus(StatusInfrastruktureinrichtung.PLANUNG_ZURUECKGEZOGEN);
        request.setAnlassPlanung(AnlassPlanung.SCHLIESSUNG);

        final InfrastruktureinrichtungModel model = mock(InfrastruktureinrichtungModel.class);
        final InfrastruktureinrichtungDto savedDto = new NachbarschaftstreffDto();
        savedDto.setId(UUID.randomUUID());
        savedDto.setNameEinrichtung("Update");

        when(this.infrastruktureinrichtungApiMapper.dto2Model(any(InfrastruktureinrichtungDto.class))).thenReturn(
            model
        );
        when(this.infrastruktureinrichtungService.updateInfrastruktureinrichtung(eq(model))).thenReturn(model);
        when(this.infrastruktureinrichtungApiMapper.model2Dto(eq(model))).thenReturn(savedDto);

        this.mockMvc
            .perform(
                put("/infrastruktureinrichtung")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(this.objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(savedDto.getId().toString()))
            .andExpect(jsonPath("$.nameEinrichtung").value("Update"));
    }

    @Test
    void updateInfrastruktureinrichtung_whenNotFound_shouldReturn404() throws Exception {
        final NachbarschaftstreffDto request = new NachbarschaftstreffDto();
        request.setSobonRelevant(UncertainBoolean.FALSE);
        request.setInfrastruktureinrichtungTyp(
            de.muenchen.isi.infrastructure.entity.enums.lookup.InfrastruktureinrichtungTyp.NACHBARSCHAFTSTREFF
        );
        request.setNameEinrichtung("Update");
        request.setStatus(StatusInfrastruktureinrichtung.GESICHERTE_PLANUNG);
        request.setAnlassPlanung(AnlassPlanung.NEUE_EINRICHTUNG_PRIVATER_TRAEGER);

        final InfrastruktureinrichtungModel model = mock(InfrastruktureinrichtungModel.class);
        when(this.infrastruktureinrichtungApiMapper.dto2Model(any(InfrastruktureinrichtungDto.class))).thenReturn(
            model
        );
        when(this.infrastruktureinrichtungService.updateInfrastruktureinrichtung(eq(model))).thenThrow(
            new EntityNotFoundException("not found")
        );

        this.mockMvc
            .perform(
                put("/infrastruktureinrichtung")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(this.objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isNotFound());
    }

    @Test
    void deleteInfrastruktureinrichtungById_shouldReturnNoContent() throws Exception {
        final var id = UUID.randomUUID();
        doNothing().when(this.infrastruktureinrichtungService).deleteInfrastruktureinrichtungById(eq(id));

        this.mockMvc.perform(delete("/infrastruktureinrichtung/" + id)).andExpect(status().isNoContent());
    }

    @Test
    void deleteInfrastruktureinrichtungById_whenReferenced_shouldReturnConflict() throws Exception {
        final var id = UUID.randomUUID();
        doThrow(new EntityIsReferencedException("referenced"))
            .when(this.infrastruktureinrichtungService)
            .deleteInfrastruktureinrichtungById(eq(id));

        this.mockMvc.perform(delete("/infrastruktureinrichtung/" + id)).andExpect(status().isConflict());
    }

    // ----- Role specific endpoints tests -----

    @Test
    void createInfrastruktureinrichtungBedarfsmeldungKitaSchuleFlaeche_shouldReturnCreated() throws Exception {
        final KinderkrippeDto request = new KinderkrippeDto();
        request.setSobonRelevant(UncertainBoolean.FALSE);
        request.setInfrastruktureinrichtungTyp(InfrastruktureinrichtungTyp.KINDERKRIPPE);
        request.setNameEinrichtung("Kinderkrippe-neu");
        request.setStatus(StatusInfrastruktureinrichtung.BESTAND);
        request.setAnlassPlanung(AnlassPlanung.UNSPECIFIED);
        request.setEinrichtungstraeger(Einrichtungstraeger.UNSPECIFIED);

        final InfrastruktureinrichtungModel model = mock(InfrastruktureinrichtungModel.class);
        final InfrastruktureinrichtungDto savedDto = new KinderkrippeDto();
        savedDto.setId(UUID.randomUUID());
        savedDto.setNameEinrichtung("Kinderkrippe-neu");

        when(this.infrastruktureinrichtungApiMapper.dto2Model(any(InfrastruktureinrichtungDto.class))).thenReturn(
            model
        );
        when(this.infrastruktureinrichtungService.saveInfrastruktureinrichtung(eq(model))).thenReturn(model);
        when(this.infrastruktureinrichtungApiMapper.model2Dto(eq(model))).thenReturn(savedDto);

        this.mockMvc
            .perform(
                post("/infrastruktureinrichtung/bedarfsmeldung_kita_schule_flaeche")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(this.objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(savedDto.getId().toString()))
            .andExpect(jsonPath("$.nameEinrichtung").value("Kinderkrippe-neu"));
    }

    @Test
    void createInfrastruktureinrichtungBedarfsmeldungKitaSchuleFlaeche_Nachbarschaftstreff_throwsForbidden() throws Exception {
        final NachbarschaftstreffDto request = new NachbarschaftstreffDto();
        request.setSobonRelevant(UncertainBoolean.FALSE);
        request.setInfrastruktureinrichtungTyp(InfrastruktureinrichtungTyp.NACHBARSCHAFTSTREFF);
        request.setNameEinrichtung("Nachbarschaftstreff not allowed");
        request.setStatus(StatusInfrastruktureinrichtung.BESTAND);
        request.setFertigstellungsjahr(2027);
        request.setAnlassPlanung(AnlassPlanung.UNSPECIFIED);

        this.mockMvc
            .perform(
                post("/infrastruktureinrichtung/bedarfsmeldung_kita_schule_flaeche")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(this.objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isForbidden())
            .andExpect(result ->
                Assertions.assertTrue(
                    result.getResolvedException() instanceof InvalidTypeException,
                    () -> "Expected InvalidTypeException but was: " + result.getResolvedException()
                )
            );
    }

    @Test
    void createInfrastruktureinrichtungBedarfsmeldungKitaSchuleFlaeche_whenReportingException_shouldReturnBadRequest() throws Exception {
        final KinderkrippeDto request = new KinderkrippeDto();
        request.setSobonRelevant(UncertainBoolean.FALSE);
        request.setEinrichtungstraeger(Einrichtungstraeger.ELTERN_KIND_INITIATIVE);
        request.setInfrastruktureinrichtungTyp(InfrastruktureinrichtungTyp.KINDERKRIPPE);
        request.setNameEinrichtung("KitaNeu");
        request.setStatus(StatusInfrastruktureinrichtung.GESICHERTE_PLANUNG);
        request.setAnlassPlanung(AnlassPlanung.BAUPROGRAMM);
        request.setFertigstellungsjahr(2026);

        final InfrastruktureinrichtungModel model = mock(InfrastruktureinrichtungModel.class);
        when(this.infrastruktureinrichtungApiMapper.dto2Model(any(InfrastruktureinrichtungDto.class))).thenReturn(
            model
        );
        when(this.infrastruktureinrichtungService.saveInfrastruktureinrichtung(eq(model))).thenThrow(
            new ReportingException("reporting failed")
        );

        this.mockMvc
            .perform(
                post("/infrastruktureinrichtung/bedarfsmeldung_kita_schule_flaeche")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(this.objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isBadRequest());
    }

    @Test
    void createInfrastruktureinrichtungBedarfsmeldungSozialplanung_shouldReturnCreated() throws Exception {
        final NachbarschaftstreffDto request = new NachbarschaftstreffDto();
        request.setSobonRelevant(UncertainBoolean.FALSE);
        request.setInfrastruktureinrichtungTyp(
            de.muenchen.isi.infrastructure.entity.enums.lookup.InfrastruktureinrichtungTyp.NACHBARSCHAFTSTREFF
        );
        request.setNameEinrichtung("SozNeu");
        request.setStatus(StatusInfrastruktureinrichtung.BESTAND);
        request.setAnlassPlanung(AnlassPlanung.ERWEITERUNG_BESTEHENDER_EINRICHTUNG);

        final InfrastruktureinrichtungModel model = mock(InfrastruktureinrichtungModel.class);
        final InfrastruktureinrichtungDto savedDto = new NachbarschaftstreffDto();
        savedDto.setId(UUID.randomUUID());
        savedDto.setNameEinrichtung("SozNeu");

        when(this.infrastruktureinrichtungApiMapper.dto2Model(any(InfrastruktureinrichtungDto.class))).thenReturn(
            model
        );
        when(this.infrastruktureinrichtungService.saveInfrastruktureinrichtung(eq(model))).thenReturn(model);
        when(this.infrastruktureinrichtungApiMapper.model2Dto(eq(model))).thenReturn(savedDto);

        this.mockMvc
            .perform(
                post("/infrastruktureinrichtung/bedarfsmeldung_sozialplanung")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(this.objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(savedDto.getId().toString()))
            .andExpect(jsonPath("$.nameEinrichtung").value("SozNeu"));
    }

    @Test
    void createInfrastruktureinrichtungBedarfsmeldungSozialplanung_whenOptimisticLocking_shouldReturnPreconditionFailed() throws Exception {
        final NachbarschaftstreffDto request = new NachbarschaftstreffDto();
        request.setSobonRelevant(UncertainBoolean.FALSE);
        request.setInfrastruktureinrichtungTyp(
            de.muenchen.isi.infrastructure.entity.enums.lookup.InfrastruktureinrichtungTyp.NACHBARSCHAFTSTREFF
        );
        request.setNameEinrichtung("SozNeu");
        request.setStatus(StatusInfrastruktureinrichtung.GESICHERTE_PLANUNG);
        request.setAnlassPlanung(AnlassPlanung.BAUPROGRAMM);

        final InfrastruktureinrichtungModel model = mock(InfrastruktureinrichtungModel.class);
        when(this.infrastruktureinrichtungApiMapper.dto2Model(any(InfrastruktureinrichtungDto.class))).thenReturn(
            model
        );
        when(this.infrastruktureinrichtungService.saveInfrastruktureinrichtung(eq(model))).thenThrow(
            new OptimisticLockingException("optimistic")
        );

        this.mockMvc
            .perform(
                post("/infrastruktureinrichtung/bedarfsmeldung_sozialplanung")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(this.objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isPreconditionFailed());
    }

    @Test
    void createInfrastruktureinrichtungBedarfsmeldungKitaSchuleFlaeche_Hort_shouldReturnCreated() throws Exception {
        final HortDto request = new HortDto();
        request.setSobonRelevant(UncertainBoolean.TRUE);
        request.setInfrastruktureinrichtungTyp(InfrastruktureinrichtungTyp.HORT);
        request.setNameEinrichtung("Bienenheim");
        request.setStatus(StatusInfrastruktureinrichtung.UNGESICHERTE_PLANUNG);
        request.setFertigstellungsjahr(2030);
        request.setAnlassPlanung(AnlassPlanung.NEUBAU_BEBAUUNGSPLAN);
        request.setEinrichtungstraeger(Einrichtungstraeger.ELTERN_KIND_INITIATIVE);

        final InfrastruktureinrichtungModel model = mock(InfrastruktureinrichtungModel.class);
        final InfrastruktureinrichtungDto savedDto = new HortDto();
        savedDto.setId(UUID.randomUUID());
        savedDto.setNameEinrichtung("Bienenheim");

        when(this.infrastruktureinrichtungApiMapper.dto2Model(any(InfrastruktureinrichtungDto.class))).thenReturn(
            model
        );
        when(this.infrastruktureinrichtungService.saveInfrastruktureinrichtung(eq(model))).thenReturn(model);
        when(this.infrastruktureinrichtungApiMapper.model2Dto(eq(model))).thenReturn(savedDto);

        this.mockMvc
            .perform(
                post("/infrastruktureinrichtung/bedarfsmeldung_kita_schule_flaeche")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(this.objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(savedDto.getId().toString()))
            .andExpect(jsonPath("$.nameEinrichtung").value("Bienenheim"));
    }

    @Test
    void createInfrastruktureinrichtungBedarfsmeldungKitaSchuleFlaeche_Tagesheim_shouldReturnCreated() throws Exception {
        final TagesheimDto request = new TagesheimDto();
        request.setInfrastruktureinrichtungTyp(InfrastruktureinrichtungTyp.TAGESHEIM);
        request.setNameEinrichtung("Tagesheim");
        request.setStatus(StatusInfrastruktureinrichtung.BESTAND);
        request.setFertigstellungsjahr(2030);
        request.setFertigstellungsmonat(12);
        request.setAnlassPlanung(AnlassPlanung.BAUPROGRAMM);
        request.setEinrichtungstraeger(Einrichtungstraeger.STAEDTISCHE_EINRICHTUNG);

        final InfrastruktureinrichtungModel model = mock(InfrastruktureinrichtungModel.class);
        final InfrastruktureinrichtungDto savedDto = new TagesheimDto();
        savedDto.setId(UUID.randomUUID());
        savedDto.setNameEinrichtung("Tagesheim");

        when(this.infrastruktureinrichtungApiMapper.dto2Model(any(InfrastruktureinrichtungDto.class))).thenReturn(
            model
        );
        when(this.infrastruktureinrichtungService.saveInfrastruktureinrichtung(eq(model))).thenReturn(model);
        when(this.infrastruktureinrichtungApiMapper.model2Dto(eq(model))).thenReturn(savedDto);

        this.mockMvc
            .perform(
                post("/infrastruktureinrichtung/bedarfsmeldung_kita_schule_flaeche")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(this.objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(savedDto.getId().toString()))
            .andExpect(jsonPath("$.nameEinrichtung").value("Tagesheim"));
    }

    @Test
    void createInfrastruktureinrichtungBedarfsmeldungKitaSchuleFlaeche_Hort_shouldReturnForbidden() throws Exception {
        final HortDto request = new HortDto();
        request.setSobonRelevant(UncertainBoolean.TRUE);
        request.setInfrastruktureinrichtungTyp(InfrastruktureinrichtungTyp.HORT);
        request.setNameEinrichtung("Bienenheim");
        request.setStatus(StatusInfrastruktureinrichtung.UNGESICHERTE_PLANUNG);
        request.setFertigstellungsjahr(2030);
        request.setAnlassPlanung(AnlassPlanung.NEUBAU_BEBAUUNGSPLAN);
        request.setEinrichtungstraeger(Einrichtungstraeger.ELTERN_KIND_INITIATIVE);

        this.mockMvc
            .perform(
                post("/infrastruktureinrichtung/bedarfsmeldung_sozialplanung")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(this.objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isForbidden())
            .andExpect(result ->
                Assertions.assertTrue(
                    result.getResolvedException() instanceof InvalidTypeException,
                    () -> "Expected InvalidTypeException but was: " + result.getResolvedException()
                )
            );
    }

    @Test
    void createInfrastruktureinrichtungBedarfsmeldungKitaSchuleFlaeche_Tagesheim_shouldReturnForbidden() throws Exception {
        final TagesheimDto request = new TagesheimDto();
        request.setInfrastruktureinrichtungTyp(InfrastruktureinrichtungTyp.TAGESHEIM);
        request.setNameEinrichtung("Tagesheim");
        request.setStatus(StatusInfrastruktureinrichtung.BESTAND);
        request.setFertigstellungsjahr(2030);
        request.setFertigstellungsmonat(12);
        request.setAnlassPlanung(AnlassPlanung.ERWEITERUNG_BESTEHENDER_EINRICHTUNG);
        request.setEinrichtungstraeger(Einrichtungstraeger.STAEDTISCHE_EINRICHTUNG);

        this.mockMvc
            .perform(
                post("/infrastruktureinrichtung/bedarfsmeldung_sozialplanung")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(this.objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isForbidden())
            .andExpect(result ->
                Assertions.assertTrue(
                    result.getResolvedException() instanceof InvalidTypeException,
                    () -> "Expected InvalidTypeException but was: " + result.getResolvedException()
                )
            );
    }

    @Test
    void updateInfrastruktureinrichtungBedarfsmeldungKitaSchuleFlaeche_shouldReturnOk() throws Exception {
        final KindergartenDto request = new KindergartenDto();
        request.setSobonRelevant(UncertainBoolean.FALSE);
        request.setInfrastruktureinrichtungTyp(InfrastruktureinrichtungTyp.KINDERGARTEN);
        request.setEinrichtungstraeger(Einrichtungstraeger.UNSPECIFIED);
        request.setNameEinrichtung("KindergartenUpdate");
        request.setStatus(StatusInfrastruktureinrichtung.BESTAND);
        request.setAnlassPlanung(AnlassPlanung.REDUZIERUNG_PLAETZE_BEI_BESTANDSEINRICHTUNG);

        final InfrastruktureinrichtungModel model = mock(InfrastruktureinrichtungModel.class);
        final InfrastruktureinrichtungDto savedDto = new NachbarschaftstreffDto();
        savedDto.setId(UUID.randomUUID());
        savedDto.setNameEinrichtung("KindergartenUpdate");

        when(this.infrastruktureinrichtungApiMapper.dto2Model(any(InfrastruktureinrichtungDto.class))).thenReturn(
            model
        );
        when(this.infrastruktureinrichtungService.updateInfrastruktureinrichtung(eq(model))).thenReturn(model);
        when(this.infrastruktureinrichtungApiMapper.model2Dto(eq(model))).thenReturn(savedDto);

        this.mockMvc
            .perform(
                put("/infrastruktureinrichtung/bedarfsmeldung_kita_schule_flaeche")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(this.objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(savedDto.getId().toString()))
            .andExpect(jsonPath("$.nameEinrichtung").value("KindergartenUpdate"));
    }

    @Test
    void updateInfrastruktureinrichtungBedarfsmeldungKitaSchuleFlaeche_HausFuerKinder_shouldReturnOk() throws Exception {
        final HausFuerKinderDto request = new HausFuerKinderDto();
        request.setSobonRelevant(UncertainBoolean.FALSE);
        request.setInfrastruktureinrichtungTyp(InfrastruktureinrichtungTyp.HAUS_FUER_KINDER);
        request.setEinrichtungstraeger(Einrichtungstraeger.UNSPECIFIED);
        request.setNameEinrichtung("Maikäfer");
        request.setStatus(StatusInfrastruktureinrichtung.BESTAND);
        request.setAnlassPlanung(AnlassPlanung.REDUZIERUNG_PLAETZE_BEI_BESTANDSEINRICHTUNG);

        final InfrastruktureinrichtungModel model = mock(InfrastruktureinrichtungModel.class);
        final InfrastruktureinrichtungDto savedDto = new HausFuerKinderDto();
        savedDto.setId(UUID.randomUUID());
        savedDto.setNameEinrichtung("Maikäfer");

        when(this.infrastruktureinrichtungApiMapper.dto2Model(any(InfrastruktureinrichtungDto.class))).thenReturn(
            model
        );
        when(this.infrastruktureinrichtungService.updateInfrastruktureinrichtung(eq(model))).thenReturn(model);
        when(this.infrastruktureinrichtungApiMapper.model2Dto(eq(model))).thenReturn(savedDto);

        this.mockMvc
            .perform(
                put("/infrastruktureinrichtung/bedarfsmeldung_kita_schule_flaeche")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(this.objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(savedDto.getId().toString()))
            .andExpect(jsonPath("$.nameEinrichtung").value("Maikäfer"));
    }

    @Test
    void updateInfrastruktureinrichtungBedarfsmeldungSozialplanung_whenNotFound_shouldReturn404() throws Exception {
        final NachbarschaftstreffDto request = new NachbarschaftstreffDto();
        request.setSobonRelevant(UncertainBoolean.FALSE);
        request.setInfrastruktureinrichtungTyp(
            de.muenchen.isi.infrastructure.entity.enums.lookup.InfrastruktureinrichtungTyp.NACHBARSCHAFTSTREFF
        );
        request.setNameEinrichtung("SozUpdate");
        request.setStatus(StatusInfrastruktureinrichtung.UNGESICHERTE_PLANUNG);
        request.setAnlassPlanung(AnlassPlanung.NEUBAU_BAU_GB);

        final InfrastruktureinrichtungModel model = mock(InfrastruktureinrichtungModel.class);
        when(this.infrastruktureinrichtungApiMapper.dto2Model(any(InfrastruktureinrichtungDto.class))).thenReturn(
            model
        );
        when(this.infrastruktureinrichtungService.updateInfrastruktureinrichtung(eq(model))).thenThrow(
            new EntityNotFoundException("not found")
        );

        this.mockMvc
            .perform(
                put("/infrastruktureinrichtung/bedarfsmeldung_sozialplanung")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(this.objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isNotFound());
    }

    @Test
    void updateInfrastruktureinrichtungBedarfsmeldungKitaSchuleFlaeche_Hort_shouldReturnOk() throws Exception {
        final HortDto request = new HortDto();
        request.setSobonRelevant(UncertainBoolean.TRUE);
        request.setInfrastruktureinrichtungTyp(InfrastruktureinrichtungTyp.HORT);
        request.setNameEinrichtung("Bienenheim");
        request.setStatus(StatusInfrastruktureinrichtung.UNGESICHERTE_PLANUNG);
        request.setFertigstellungsjahr(2030);
        request.setAnlassPlanung(AnlassPlanung.NEUBAU_BEBAUUNGSPLAN);
        request.setEinrichtungstraeger(Einrichtungstraeger.ELTERN_KIND_INITIATIVE);

        final InfrastruktureinrichtungModel model = mock(InfrastruktureinrichtungModel.class);
        final InfrastruktureinrichtungDto savedDto = new HortDto();
        savedDto.setId(UUID.randomUUID());
        savedDto.setNameEinrichtung("Bienenheim");

        when(this.infrastruktureinrichtungApiMapper.dto2Model(any(InfrastruktureinrichtungDto.class))).thenReturn(
            model
        );
        when(this.infrastruktureinrichtungService.updateInfrastruktureinrichtung(eq(model))).thenReturn(model);
        when(this.infrastruktureinrichtungApiMapper.model2Dto(eq(model))).thenReturn(savedDto);

        this.mockMvc
            .perform(
                put("/infrastruktureinrichtung/bedarfsmeldung_kita_schule_flaeche")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(this.objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(savedDto.getId().toString()))
            .andExpect(jsonPath("$.nameEinrichtung").value("Bienenheim"));
    }

    @Test
    void updateInfrastruktureinrichtungBedarfsmeldungKitaSchuleFlaeche_Tagesheim_shouldReturnOk() throws Exception {
        final TagesheimDto request = new TagesheimDto();
        request.setInfrastruktureinrichtungTyp(InfrastruktureinrichtungTyp.TAGESHEIM);
        request.setNameEinrichtung("Tagesheim");
        request.setStatus(StatusInfrastruktureinrichtung.UNGESICHERTE_PLANUNG);
        request.setFertigstellungsjahr(2030);
        request.setAnlassPlanung(AnlassPlanung.ERWEITERUNG_BESTEHENDER_EINRICHTUNG);
        request.setEinrichtungstraeger(Einrichtungstraeger.STAEDTISCHE_EINRICHTUNG);

        final InfrastruktureinrichtungModel model = mock(InfrastruktureinrichtungModel.class);
        final InfrastruktureinrichtungDto savedDto = new TagesheimDto();
        savedDto.setId(UUID.randomUUID());
        savedDto.setNameEinrichtung("Tagesheim");

        when(this.infrastruktureinrichtungApiMapper.dto2Model(any(InfrastruktureinrichtungDto.class))).thenReturn(
            model
        );
        when(this.infrastruktureinrichtungService.updateInfrastruktureinrichtung(eq(model))).thenReturn(model);
        when(this.infrastruktureinrichtungApiMapper.model2Dto(eq(model))).thenReturn(savedDto);

        this.mockMvc
            .perform(
                put("/infrastruktureinrichtung/bedarfsmeldung_kita_schule_flaeche")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(this.objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(savedDto.getId().toString()))
            .andExpect(jsonPath("$.nameEinrichtung").value("Tagesheim"));
    }

    @Test
    void updateInfrastruktureinrichtungBedarfsmeldungKitaSchuleFlaeche_Hort_shouldReturnForbidden() throws Exception {
        final HortDto request = new HortDto();
        request.setSobonRelevant(UncertainBoolean.TRUE);
        request.setInfrastruktureinrichtungTyp(InfrastruktureinrichtungTyp.HORT);
        request.setNameEinrichtung("Bienenheim");
        request.setStatus(StatusInfrastruktureinrichtung.UNGESICHERTE_PLANUNG);
        request.setFertigstellungsjahr(2030);
        request.setAnlassPlanung(AnlassPlanung.NEUBAU_BEBAUUNGSPLAN);
        request.setEinrichtungstraeger(Einrichtungstraeger.ELTERN_KIND_INITIATIVE);

        this.mockMvc
            .perform(
                put("/infrastruktureinrichtung/bedarfsmeldung_sozialplanung")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(this.objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isForbidden())
            .andExpect(result ->
                Assertions.assertTrue(
                    result.getResolvedException() instanceof InvalidTypeException,
                    () -> "Expected InvalidTypeException but was: " + result.getResolvedException()
                )
            );
    }

    @Test
    void updateInfrastruktureinrichtungBedarfsmeldungKitaSchuleFlaeche_Tagesheim_shouldReturnForbidden() throws Exception {
        final TagesheimDto request = new TagesheimDto();
        request.setInfrastruktureinrichtungTyp(InfrastruktureinrichtungTyp.TAGESHEIM);
        request.setNameEinrichtung("Tagesheim");
        request.setStatus(StatusInfrastruktureinrichtung.UNGESICHERTE_PLANUNG);
        request.setFertigstellungsjahr(2030);
        request.setAnlassPlanung(AnlassPlanung.SCHLIESSUNG);
        request.setEinrichtungstraeger(Einrichtungstraeger.STAEDTISCHE_EINRICHTUNG);

        this.mockMvc
            .perform(
                put("/infrastruktureinrichtung/bedarfsmeldung_sozialplanung")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(this.objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isForbidden())
            .andExpect(result ->
                Assertions.assertTrue(
                    result.getResolvedException() instanceof InvalidTypeException,
                    () -> "Expected InvalidTypeException but was: " + result.getResolvedException()
                )
            );
    }

    @Test
    void deleteInfrastruktureinrichtungBedarfsmeldungKitaSchuleFlaecheById_shouldReturnNoContent() throws Exception {
        final var id = UUID.randomUUID();

        doNothing().when(this.infrastruktureinrichtungService).deleteInfrastruktureinrichtungById(eq(id));
        when(this.infrastruktureinrichtungRepository.findInfrastruktureinrichtungTypById(id)).thenReturn(
            Optional.of(InfrastruktureinrichtungTyp.KINDERKRIPPE)
        );

        this.mockMvc
            .perform(delete("/infrastruktureinrichtung/bedarfsmeldung_kita_schule_flaeche/" + id))
            .andExpect(status().isNoContent());
    }

    @Test
    void deleteInfrastruktureinrichtungBedarfsmeldungKitaSchuleFlaecheById_throwsForbidden() throws Exception {
        final var id = UUID.randomUUID();

        doNothing().when(this.infrastruktureinrichtungService).deleteInfrastruktureinrichtungById(eq(id));
        when(this.infrastruktureinrichtungRepository.findInfrastruktureinrichtungTypById(id)).thenReturn(
            Optional.of(InfrastruktureinrichtungTyp.NACHBARSCHAFTSTREFF)
        );

        this.mockMvc
            .perform(delete("/infrastruktureinrichtung/bedarfsmeldung_kita_schule_flaeche/" + id))
            .andExpect(status().isForbidden())
            .andExpect(result ->
                Assertions.assertTrue(
                    result.getResolvedException() instanceof InvalidTypeException,
                    () -> "Expected InvalidTypeException but was: " + result.getResolvedException()
                )
            );
    }

    @Test
    void deleteInfrastruktureinrichtungBedarfsmeldungSozialplanungById_whenReferenced_shouldReturnConflict() throws Exception {
        final var id = UUID.randomUUID();

        when(this.infrastruktureinrichtungRepository.findInfrastruktureinrichtungTypById(id)).thenReturn(
            Optional.of(InfrastruktureinrichtungTyp.NACHBARSCHAFTSTREFF)
        );
        doThrow(new EntityIsReferencedException("referenced"))
            .when(this.infrastruktureinrichtungService)
            .deleteInfrastruktureinrichtungById(eq(id));

        this.mockMvc
            .perform(delete("/infrastruktureinrichtung/bedarfsmeldung_sozialplanung/" + id))
            .andExpect(status().isConflict());
    }

    @Test
    void deleteInfrastruktureinrichtungBedarfsmeldungKitaSchuleFlaecheById_Hort_shouldReturnNoContent() throws Exception {
        final var id = UUID.randomUUID();

        doNothing().when(this.infrastruktureinrichtungService).deleteInfrastruktureinrichtungById(eq(id));
        when(this.infrastruktureinrichtungRepository.findInfrastruktureinrichtungTypById(id)).thenReturn(
            Optional.of(InfrastruktureinrichtungTyp.HORT)
        );

        this.mockMvc
            .perform(delete("/infrastruktureinrichtung/bedarfsmeldung_kita_schule_flaeche/" + id))
            .andExpect(status().isNoContent());
    }

    @Test
    void deleteInfrastruktureinrichtungBedarfsmeldungKitaSchuleFlaecheById_Tagesheim_shouldReturnNoContent() throws Exception {
        final var id = UUID.randomUUID();

        doNothing().when(this.infrastruktureinrichtungService).deleteInfrastruktureinrichtungById(eq(id));
        when(this.infrastruktureinrichtungRepository.findInfrastruktureinrichtungTypById(id)).thenReturn(
            Optional.of(InfrastruktureinrichtungTyp.TAGESHEIM)
        );

        this.mockMvc
            .perform(delete("/infrastruktureinrichtung/bedarfsmeldung_kita_schule_flaeche/" + id))
            .andExpect(status().isNoContent());
    }

    @Test
    void deleteInfrastruktureinrichtungBedarfsmeldungKitaSchuleFlaecheById_Hort_throwsForbidden() throws Exception {
        final var id = UUID.randomUUID();

        doNothing().when(this.infrastruktureinrichtungService).deleteInfrastruktureinrichtungById(eq(id));
        when(this.infrastruktureinrichtungRepository.findInfrastruktureinrichtungTypById(id)).thenReturn(
            Optional.of(InfrastruktureinrichtungTyp.HORT)
        );

        this.mockMvc
            .perform(delete("/infrastruktureinrichtung/bedarfsmeldung_sozialplanung/" + id))
            .andExpect(status().isForbidden())
            .andExpect(result ->
                Assertions.assertTrue(
                    result.getResolvedException() instanceof InvalidTypeException,
                    () -> "Expected InvalidTypeException but was: " + result.getResolvedException()
                )
            );
    }

    @Test
    void deleteInfrastruktureinrichtungBedarfsmeldungKitaSchuleFlaecheById_Tagesheim_throwsForbidden() throws Exception {
        final var id = UUID.randomUUID();

        doNothing().when(this.infrastruktureinrichtungService).deleteInfrastruktureinrichtungById(eq(id));
        when(this.infrastruktureinrichtungRepository.findInfrastruktureinrichtungTypById(id)).thenReturn(
            Optional.of(InfrastruktureinrichtungTyp.TAGESHEIM)
        );

        this.mockMvc
            .perform(delete("/infrastruktureinrichtung/bedarfsmeldung_sozialplanung/" + id))
            .andExpect(status().isForbidden())
            .andExpect(result ->
                Assertions.assertTrue(
                    result.getResolvedException() instanceof InvalidTypeException,
                    () -> "Expected InvalidTypeException but was: " + result.getResolvedException()
                )
            );
    }
}
