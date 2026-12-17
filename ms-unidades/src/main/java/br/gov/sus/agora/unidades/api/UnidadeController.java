package br.gov.sus.agora.unidades.api;

import br.gov.sus.agora.unidades.api.dto.UnidadeRequest;
import br.gov.sus.agora.unidades.api.dto.UnidadeResponse;
import br.gov.sus.agora.unidades.application.UnidadeService;
import br.gov.sus.agora.unidades.domain.TipoUnidade;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/unidades")
public class UnidadeController {
    private static final Set<String> ORDENACOES = Set.of("id", "nome", "codigoCnes", "tipo", "uf",
        "codigoIbge", "statusOperacao", "createdAt", "updatedAt");
    private final UnidadeService service;

    public UnidadeController(UnidadeService service) {
        this.service = service;
    }

    @Operation(summary = "Listar unidades", description = "Consulta pública paginada; tamanho padrão 20 e máximo 100.")
    @GetMapping
    public PagedModel<UnidadeResponse> listar(
        @RequestParam(name = "tipo", required = false) TipoUnidade tipo,
        @RequestParam(name = "uf", required = false) String uf,
        @RequestParam(name = "codigoIbge", required = false) String codigoIbge,
        @RequestParam(name = "especialidade", required = false) String especialidade,
        @RequestParam(name = "page", defaultValue = "0") int page,
        @RequestParam(name = "size", defaultValue = "20") int size,
        @RequestParam(name = "sort", defaultValue = "nome,asc") String sort) {
        String[] partes = sort.split(",", -1);
        if (page < 0 || size < 1 || size > 100 || partes.length > 2 || !ORDENACOES.contains(partes[0])
            || (partes.length == 2 && !partes[1].equalsIgnoreCase("asc") && !partes[1].equalsIgnoreCase("desc"))) {
            throw new ParametrosInvalidosException("Paginação ou ordenação inválida.");
        }
        Sort.Direction direcao = partes.length == 2 ? Sort.Direction.fromString(partes[1]) : Sort.Direction.ASC;
        Sort ordenacao = Sort.by(direcao, partes[0]);
        if (!partes[0].equals("id")) {
            ordenacao = ordenacao.and(Sort.by("id"));
        }
        return new PagedModel<>(service.listar(tipo, uf, codigoIbge, especialidade, PageRequest.of(page, size, ordenacao)));
    }

    @Operation(summary = "Consultar unidade", responses = {
        @ApiResponse(responseCode = "200", description = "Unidade encontrada"),
        @ApiResponse(responseCode = "404", description = "Unidade inexistente")})
    @GetMapping("/{id}")
    public UnidadeResponse consultar(@PathVariable("id") UUID id) {
        return service.consultar(id);
    }

    @Operation(summary = "Cadastrar unidade", description = "Requer perfil GESTOR.", responses = {
        @ApiResponse(responseCode = "201", description = "Unidade criada"),
        @ApiResponse(responseCode = "400", description = "Dados malformados"),
        @ApiResponse(responseCode = "401", description = "Token ausente ou inválido"),
        @ApiResponse(responseCode = "403", description = "Perfil sem permissão"),
        @ApiResponse(responseCode = "409", description = "CNES já cadastrado"),
        @ApiResponse(responseCode = "422", description = "Regra de negócio violada")})
    @PostMapping
    @PreAuthorize("hasRole('GESTOR')")
    public ResponseEntity<UnidadeResponse> criar(@Valid @RequestBody UnidadeRequest request) {
        UnidadeResponse criada = service.criar(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")
            .buildAndExpand(criada.id()).toUri();
        return ResponseEntity.created(location).body(criada);
    }

    @Operation(summary = "Atualizar unidade", description = "Substitui os dados editáveis; CNES é imutável. Requer GESTOR.",
        responses = {@ApiResponse(responseCode = "200", description = "Unidade atualizada"),
            @ApiResponse(responseCode = "400", description = "Dados malformados"),
            @ApiResponse(responseCode = "401", description = "Token ausente ou inválido"),
            @ApiResponse(responseCode = "403", description = "Perfil sem permissão"),
            @ApiResponse(responseCode = "404", description = "Unidade inexistente"),
            @ApiResponse(responseCode = "422", description = "Regra de negócio violada")})
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('GESTOR')")
    public UnidadeResponse atualizar(@PathVariable("id") UUID id, @Valid @RequestBody UnidadeRequest request) {
        return service.atualizar(id, request);
    }
}
