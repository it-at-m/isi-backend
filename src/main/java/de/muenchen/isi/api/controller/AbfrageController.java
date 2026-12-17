/*
 * Copyright (c): it@M - Dienstleister für Informations- und Telekommunikationstechnik
 * der Landeshauptstadt München, 2022
 */
package de.muenchen.isi.api.controller;

import de.muenchen.isi.api.dto.AbfrageDto;
import de.muenchen.isi.api.dto.abfrageAngelegt.AbfrageAngelegtDto;
import de.muenchen.isi.api.dto.abfrageEinpflegenBedarfsmeldung.AbfrageEinpflegenBedarfsmeldungDto;
import de.muenchen.isi.api.dto.abfrageEinplanungBedarfe.AbfrageEinplanungBedarfeDto;
import de.muenchen.isi.api.dto.abfrageStartBearbeitung.AbfrageStartBearbeitungDto;
import de.muenchen.isi.api.dto.error.InformationResponseDto;
import de.muenchen.isi.api.mapper.AbfrageApiMapper;
import de.muenchen.isi.domain.exception.AbfrageStatusNotAllowedException;
import de.muenchen.isi.domain.exception.CalculationException;
import de.muenchen.isi.domain.exception.EntityIsReferencedException;
import de.muenchen.isi.domain.exception.EntityNotFoundException;
import de.muenchen.isi.domain.exception.FileHandlingFailedException;
import de.muenchen.isi.domain.exception.OptimisticLockingException;
import de.muenchen.isi.domain.exception.ReportingException;
import de.muenchen.isi.domain.exception.UserRoleNotAllowedException;
import de.muenchen.isi.domain.mapper.AbfrageDomainMapper;
import de.muenchen.isi.domain.service.AbfrageService;
import de.muenchen.isi.domain.service.VerortungGeometrieService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/abfrage")
@Tag(name = "Abfragen", description = "API zum interagieren mit Abfragen")
@Validated
public class AbfrageController {

    private final AbfrageService abfrageService;

    private final AbfrageApiMapper abfrageApiMapper;

    private final AbfrageDomainMapper abfrageDomainMapper;

    private final VerortungGeometrieService verortungGeometrieService;

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    @Operation(summary = "Lesen einer Abfrage.")
    @ApiResponses(
        value = {
            @ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(
                responseCode = "403",
                description = "FORBIDDEN -> Keine Berechtigung um die Abfrage zu öffnen.",
                content = @Content(schema = @Schema(implementation = InformationResponseDto.class))
            ),
            @ApiResponse(
                responseCode = "404",
                description = "NOT FOUND -> Abfrage mit dieser ID nicht vorhanden.",
                content = @Content(schema = @Schema(implementation = InformationResponseDto.class))
            ),
        }
    )
    @PreAuthorize("hasAuthority(T(de.muenchen.isi.security.AuthoritiesEnum).ISI_BACKEND_READ_ABFRAGE.name())")
    public ResponseEntity<AbfrageDto> getById(@PathVariable @NotNull final UUID id)
        throws EntityNotFoundException, UserRoleNotAllowedException
    {
        final var model = abfrageService.getById(id);
        verortungGeometrieService.fillGeometrie(id, model);
        final var dto = abfrageApiMapper.model2Dto(model);
        return ResponseEntity.ok(dto);
    }

    @PostMapping
    @Transactional(
        rollbackFor = { OptimisticLockingException.class, CalculationException.class, ReportingException.class }
    )
    @Operation(summary = "Anlegen einer neuen Abfrage")
    @ApiResponses(
        value = {
            @ApiResponse(responseCode = "201", description = "CREATED -> Abfrage wurde erfolgreich erstellt."),
            @ApiResponse(
                responseCode = "400",
                description = "BAD_REQUEST -> Abfrage konnte nicht erstellt werden, überprüfen sie die Eingabe.",
                content = @Content(schema = @Schema(implementation = InformationResponseDto.class))
            ),
            @ApiResponse(
                responseCode = "404",
                description = "NOT_FOUND -> Das referenzierte Bauvorhaben existiert nicht.",
                content = @Content(schema = @Schema(implementation = InformationResponseDto.class))
            ),
            @ApiResponse(
                responseCode = "412",
                description = "PRECONDITION_FAILED -> In der Anwendung ist bereits eine neuere Version der Entität gespeichert.",
                content = @Content(schema = @Schema(implementation = InformationResponseDto.class))
            ),
        }
    )
    @PreAuthorize("hasAuthority(T(de.muenchen.isi.security.AuthoritiesEnum).ISI_BACKEND_POST_ABFRAGE.name())")
    public ResponseEntity<AbfrageDto> save(@RequestBody @Valid @NotNull AbfrageAngelegtDto abfrage)
        throws EntityNotFoundException, OptimisticLockingException, CalculationException, ReportingException
    {
        final var requestModel = abfrageApiMapper.dto2Model(abfrage);
        var model = abfrageDomainMapper.request2NewModel(requestModel);
        model = abfrageService.save(model);
        verortungGeometrieService.fillGeometrie(model.getId(), model);
        final var dto = abfrageApiMapper.model2Dto(model);
        return ResponseEntity.status(HttpStatus.CREATED).body(dto);
    }

    @PatchMapping("/angelegt/{id}")
    @Transactional(
        rollbackFor = { OptimisticLockingException.class, CalculationException.class, ReportingException.class }
    )
    @Operation(summary = "Aktualisierung einer Abfrage im Status ANGELEGT.")
    @ApiResponses(
        value = {
            @ApiResponse(responseCode = "200", description = "OK -> Abfrage wurde erfolgreich aktualisiert."),
            @ApiResponse(
                responseCode = "400",
                description = "BAD_REQUEST -> Abfrage konnte nicht aktualisiert werden, überprüfen sie die Eingabe oder die Abfrage befindet sich in einem unzulässigen Status",
                content = @Content(schema = @Schema(implementation = InformationResponseDto.class))
            ),
            @ApiResponse(
                responseCode = "403",
                description = "FORBIDDEN -> Keine Berechtigung um die Abfrage zu bearbeiten.",
                content = @Content(schema = @Schema(implementation = InformationResponseDto.class))
            ),
            @ApiResponse(
                responseCode = "404",
                description = "NOT_FOUND -> Es gibt keine Abfrage mit der ID oder das referenzierte Bauvorhaben existiert nicht.",
                content = @Content(schema = @Schema(implementation = InformationResponseDto.class))
            ),
            @ApiResponse(
                responseCode = "409",
                description = "CONFLICT -> Abfrage konnte nicht aktualisiert werden, da die Abfrage nicht im korrekten Status ist.",
                content = @Content(schema = @Schema(implementation = InformationResponseDto.class))
            ),
            @ApiResponse(
                responseCode = "412",
                description = "PRECONDITION_FAILED -> In der Anwendung ist bereits eine neuere Version der Entität gespeichert.",
                content = @Content(schema = @Schema(implementation = InformationResponseDto.class))
            ),
            @ApiResponse(
                responseCode = "555",
                description = "CUSTOM INTERNAL SERVER ERROR -> Die Dateien konnten nicht gelöscht werden.",
                content = @Content(schema = @Schema(implementation = InformationResponseDto.class))
            ),
        }
    )
    @PreAuthorize("hasAuthority(T(de.muenchen.isi.security.AuthoritiesEnum).ISI_BACKEND_PATCH_ABFRAGE_ANGELEGT.name())")
    public ResponseEntity<AbfrageDto> patchAngelegt(
        @RequestBody @Valid @NotNull final AbfrageAngelegtDto abfrage,
        @PathVariable @NotNull final UUID id
    )
        throws
            FileHandlingFailedException,
            OptimisticLockingException,
            EntityNotFoundException,
            AbfrageStatusNotAllowedException,
            UserRoleNotAllowedException,
            CalculationException,
            ReportingException
    {
        final var requestModel = abfrageApiMapper.dto2Model(abfrage);
        final var responseModel = abfrageService.patchAngelegt(requestModel, id);
        verortungGeometrieService.fillGeometrie(id, responseModel);
        final var dto = abfrageApiMapper.model2Dto(responseModel);
        return ResponseEntity.ok(dto);
    }

    @PatchMapping("/in-bearbeitung-sachbearbeitung/{id}")
    @Transactional(
        rollbackFor = { OptimisticLockingException.class, CalculationException.class, ReportingException.class }
    )
    @Operation(summary = "Aktualisierung einer Abfrage im Status START_BEARBEITUNG.")
    @ApiResponses(
        value = {
            @ApiResponse(responseCode = "200", description = "OK -> Abfrage wurde erfolgreich aktualisiert."),
            @ApiResponse(
                responseCode = "400",
                description = "BAD_REQUEST -> Abfrage konnte nicht aktualisiert werden, überprüfen sie die Eingabe oder die Abfrage befindet sich in einem unzulässigen Status",
                content = @Content(schema = @Schema(implementation = InformationResponseDto.class))
            ),
            @ApiResponse(
                responseCode = "403",
                description = "FORBIDDEN -> Keine Berechtigung um die Abfrage zu bearbeiten.",
                content = @Content(schema = @Schema(implementation = InformationResponseDto.class))
            ),
            @ApiResponse(
                responseCode = "404",
                description = "NOT_FOUND -> Es gibt keine Abfrage mit der ID.",
                content = @Content(schema = @Schema(implementation = InformationResponseDto.class))
            ),
            @ApiResponse(
                responseCode = "409",
                description = "CONFLICT -> Abfrage konnte nicht aktualisiert werden, da die Abfrage nicht im korrekten Status ist.",
                content = @Content(schema = @Schema(implementation = InformationResponseDto.class))
            ),
            @ApiResponse(
                responseCode = "412",
                description = "PRECONDITION_FAILED -> In der Anwendung ist bereits eine neuere Version der Entität gespeichert.",
                content = @Content(schema = @Schema(implementation = InformationResponseDto.class))
            ),
        }
    )
    @PreAuthorize(
        "hasAuthority(T(de.muenchen.isi.security.AuthoritiesEnum).ISI_BACKEND_PATCH_ABFRAGE_START_BEARBEITUNG.name())"
    )
    public ResponseEntity<AbfrageDto> patchStartBearbeitung(
        @RequestBody @Valid @NotNull final AbfrageStartBearbeitungDto abfrage,
        @PathVariable @NotNull final UUID id
    )
        throws
            OptimisticLockingException,
            EntityNotFoundException,
            AbfrageStatusNotAllowedException,
            CalculationException,
            UserRoleNotAllowedException,
            ReportingException
    {
        final var requestModel = abfrageApiMapper.dto2Model(abfrage);
        final var responseModel = abfrageService.patchStartBearbeitung(requestModel, id);
        verortungGeometrieService.fillGeometrie(id, responseModel);
        final var dto = abfrageApiMapper.model2Dto(responseModel);
        return ResponseEntity.ok(dto);
    }

    @PatchMapping("/in-bearbeitung-fachreferate/{id}")
    @Transactional(
        rollbackFor = { OptimisticLockingException.class, CalculationException.class, ReportingException.class }
    )
    @Operation(summary = "Aktualisierung einer Abfrage im Status EINPFLEGEN_BEDARFSMELDUNG.")
    @ApiResponses(
        value = {
            @ApiResponse(responseCode = "200", description = "OK -> Abfrage wurde erfolgreich aktualisiert."),
            @ApiResponse(
                responseCode = "400",
                description = "BAD_REQUEST -> Abfrage konnte nicht aktualisiert werden, überprüfen sie die Eingabe oder die Abfrage befindet sich in einem unzulässigen Status",
                content = @Content(schema = @Schema(implementation = InformationResponseDto.class))
            ),
            @ApiResponse(
                responseCode = "403",
                description = "FORBIDDEN -> Keine Berechtigung um die Abfrage zu bearbeiten.",
                content = @Content(schema = @Schema(implementation = InformationResponseDto.class))
            ),
            @ApiResponse(
                responseCode = "404",
                description = "NOT_FOUND -> Es gibt keine Abfrage mit der ID.",
                content = @Content(schema = @Schema(implementation = InformationResponseDto.class))
            ),
            @ApiResponse(
                responseCode = "409",
                description = "CONFLICT -> Abfrage konnte nicht aktualisiert werden, da die Abfrage nicht im korrekten Status ist.",
                content = @Content(schema = @Schema(implementation = InformationResponseDto.class))
            ),
            @ApiResponse(
                responseCode = "412",
                description = "PRECONDITION_FAILED -> In der Anwendung ist bereits eine neuere Version der Entität gespeichert.",
                content = @Content(schema = @Schema(implementation = InformationResponseDto.class))
            ),
        }
    )
    @PreAuthorize(
        "hasAuthority(T(de.muenchen.isi.security.AuthoritiesEnum).ISI_BACKEND_PATCH_ABFRAGE_EINPFLEGEN_BEDARFSMELDUNG.name())"
    )
    public ResponseEntity<AbfrageDto> patchEinpflegenBedarfsmeldung(
        @RequestBody @Valid @NotNull final AbfrageEinpflegenBedarfsmeldungDto abfrage,
        @PathVariable @NotNull final UUID id
    )
        throws
            OptimisticLockingException,
            EntityNotFoundException,
            AbfrageStatusNotAllowedException,
            CalculationException,
            UserRoleNotAllowedException,
            ReportingException
    {
        final var requestModel = abfrageApiMapper.dto2Model(abfrage);
        final var responseModel = abfrageService.patchEinpflegenBedarfsmeldung(requestModel, id);
        verortungGeometrieService.fillGeometrie(id, responseModel);
        final var dto = abfrageApiMapper.model2Dto(responseModel);
        return ResponseEntity.ok(dto);
    }

    @PatchMapping("/bedarfsmeldung-erfolgt/{id}")
    @Transactional(
        rollbackFor = { OptimisticLockingException.class, CalculationException.class, ReportingException.class }
    )
    @Operation(summary = "Aktualisierung einer Abfrage im Status EINPLANUNG_BEDARFE.")
    @ApiResponses(
        value = {
            @ApiResponse(responseCode = "200", description = "OK -> Abfrage wurde erfolgreich aktualisiert."),
            @ApiResponse(
                responseCode = "400",
                description = "BAD_REQUEST -> Abfrage konnte nicht aktualisiert werden, überprüfen sie die Eingabe oder die Abfrage befindet sich in einem unzulässigen Status",
                content = @Content(schema = @Schema(implementation = InformationResponseDto.class))
            ),
            @ApiResponse(
                responseCode = "404",
                description = "NOT_FOUND -> Es gibt keine Abfrage mit der ID.",
                content = @Content(schema = @Schema(implementation = InformationResponseDto.class))
            ),
            @ApiResponse(
                responseCode = "409",
                description = "CONFLICT -> Abfrage konnte nicht aktualisiert werden, da die Abfrage nicht im korrekten Status ist.",
                content = @Content(schema = @Schema(implementation = InformationResponseDto.class))
            ),
            @ApiResponse(
                responseCode = "412",
                description = "PRECONDITION_FAILED -> In der Anwendung ist bereits eine neuere Version der Entität gespeichert.",
                content = @Content(schema = @Schema(implementation = InformationResponseDto.class))
            ),
        }
    )
    @PreAuthorize(
        "hasAuthority(T(de.muenchen.isi.security.AuthoritiesEnum).ISI_BACKEND_PATCH_ABFRAGE_EINPLANUNG_BEDARFE.name())"
    )
    public ResponseEntity<AbfrageDto> patchEinplanungBedarfe(
        @RequestBody @Valid @NotNull final AbfrageEinplanungBedarfeDto abfrage,
        @PathVariable @NotNull final UUID id
    )
        throws
            OptimisticLockingException,
            EntityNotFoundException,
            AbfrageStatusNotAllowedException,
            UserRoleNotAllowedException,
            CalculationException,
            ReportingException
    {
        final var requestModel = abfrageApiMapper.dto2Model(abfrage);
        final var responseModel = abfrageService.patchEinplanungBedarfe(requestModel, id);
        verortungGeometrieService.fillGeometrie(id, responseModel);
        final var dto = abfrageApiMapper.model2Dto(responseModel);
        return ResponseEntity.ok(dto);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Löschen einer Abfrage")
    @ApiResponses(
        value = {
            @ApiResponse(responseCode = "204", description = "NO CONTENT"),
            @ApiResponse(
                responseCode = "404",
                description = "NOT FOUND -> Abfrage mit dieser ID nicht vorhanden.",
                content = @Content(schema = @Schema(implementation = InformationResponseDto.class))
            ),
            @ApiResponse(
                responseCode = "409",
                description = "CONFLICT -> Die Abfrage referenziert ein Bauvorhaben oder die Abfrage nicht im korrekten Status ist.",
                content = @Content(schema = @Schema(implementation = InformationResponseDto.class))
            ),
            @ApiResponse(
                responseCode = "403",
                description = "CONFLICT -> Der Nutzer besitzt nicht die Berechtigung zum Löschen der Abfrage.",
                content = @Content(schema = @Schema(implementation = InformationResponseDto.class))
            ),
        }
    )
    @Transactional(rollbackFor = { ReportingException.class })
    @PreAuthorize("hasAuthority(T(de.muenchen.isi.security.AuthoritiesEnum).ISI_BACKEND_DELETE_ABFRAGE.name())")
    public ResponseEntity<Void> deleteById(@PathVariable @NotNull final UUID id)
        throws
            UserRoleNotAllowedException,
            EntityIsReferencedException,
            EntityNotFoundException,
            AbfrageStatusNotAllowedException,
            ReportingException
    {
        this.abfrageService.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/wv-in-blv-uebernehmen/{id}")
    @Transactional(readOnly = true)
    @Operation(summary = "Datenübernahme von Weiteres Verfahren (WV) in Bauleitplanverfahren (BLV).")
    @ApiResponses(
        value = {
            @ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(
                responseCode = "403",
                description = "FORBIDDEN -> Keine Berechtigung um die Abfrage zu öffnen.",
                content = @Content(schema = @Schema(implementation = InformationResponseDto.class))
            ),
            @ApiResponse(
                responseCode = "404",
                description = "NOT FOUND -> Abfrage mit dieser ID nicht vorhanden.",
                content = @Content(schema = @Schema(implementation = InformationResponseDto.class))
            ),
        }
    )
    @PreAuthorize("hasAuthority(T(de.muenchen.isi.security.AuthoritiesEnum).ISI_BACKEND_READ_ABFRAGE.name())")
    public ResponseEntity<AbfrageDto> wvInBlvUebernehmenById(@PathVariable @NotNull final UUID id)
        throws EntityNotFoundException, UserRoleNotAllowedException
    {
        final var model = abfrageService.wvInBlvUebernehmen(id);
        verortungGeometrieService.fillGeometrie(id, model);
        final var dto = abfrageApiMapper.model2Dto(model);
        return ResponseEntity.ok(dto);
    }

    @GetMapping("/wv-in-bgv-uebernehmen/{id}")
    @Transactional(readOnly = true)
    @Operation(summary = "Datenübernahme von Weiteres Verfahren (WV) in Baugenehmigungsverfahren (BGV).")
    @ApiResponses(
        value = {
            @ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(
                responseCode = "403",
                description = "FORBIDDEN -> Keine Berechtigung um die Abfrage zu öffnen.",
                content = @Content(schema = @Schema(implementation = InformationResponseDto.class))
            ),
            @ApiResponse(
                responseCode = "404",
                description = "NOT FOUND -> Abfrage mit dieser ID nicht vorhanden.",
                content = @Content(schema = @Schema(implementation = InformationResponseDto.class))
            ),
        }
    )
    @PreAuthorize("hasAuthority(T(de.muenchen.isi.security.AuthoritiesEnum).ISI_BACKEND_READ_ABFRAGE.name())")
    public ResponseEntity<AbfrageDto> wvInBgvUebernehmenById(@PathVariable @NotNull final UUID id)
        throws EntityNotFoundException, UserRoleNotAllowedException
    {
        final var model = abfrageService.wvInBgvUebernehmen(id);
        verortungGeometrieService.fillGeometrie(id, model);
        final var dto = abfrageApiMapper.model2Dto(model);
        return ResponseEntity.ok(dto);
    }

    @GetMapping("/blv-in-bgv-uebernehmen/{id}")
    @Transactional(readOnly = true)
    @Operation(summary = "Datenübernahme von Bauleileitplanverfahren (BLV) in Baugenehmigungsverfahren (BGV).")
    @ApiResponses(
        value = {
            @ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(
                responseCode = "403",
                description = "FORBIDDEN -> Keine Berechtigung um die Abfrage zu öffnen.",
                content = @Content(schema = @Schema(implementation = InformationResponseDto.class))
            ),
            @ApiResponse(
                responseCode = "404",
                description = "NOT FOUND -> Abfrage mit dieser ID nicht vorhanden.",
                content = @Content(schema = @Schema(implementation = InformationResponseDto.class))
            ),
        }
    )
    @PreAuthorize("hasAuthority(T(de.muenchen.isi.security.AuthoritiesEnum).ISI_BACKEND_READ_ABFRAGE.name())")
    public ResponseEntity<AbfrageDto> blvInBgvUebernehmenById(@PathVariable @NotNull final UUID id)
        throws EntityNotFoundException, UserRoleNotAllowedException
    {
        final var model = abfrageService.blvInBgvUebernehmen(id);
        verortungGeometrieService.fillGeometrie(id, model);
        final var dto = abfrageApiMapper.model2Dto(model);
        return ResponseEntity.ok(dto);
    }
}
