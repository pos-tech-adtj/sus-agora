package br.gov.sus.agora.unidades.application;

import br.gov.sus.agora.commons.erro.ConflitoException;
import br.gov.sus.agora.commons.erro.RecursoNaoEncontradoException;
import br.gov.sus.agora.commons.erro.RegraNegocioException;
import br.gov.sus.agora.unidades.api.dto.UnidadeRequest;
import br.gov.sus.agora.unidades.api.dto.UnidadeResponse;
import br.gov.sus.agora.unidades.domain.Especialidade;
import br.gov.sus.agora.unidades.domain.TipoUnidade;
import br.gov.sus.agora.unidades.domain.Unidade;
import br.gov.sus.agora.unidades.infra.EspecialidadeRepository;
import br.gov.sus.agora.unidades.infra.UnidadeRepository;
import br.gov.sus.agora.unidades.mensageria.UnidadeAlteradaEvent;
import br.gov.sus.agora.unidades.mensageria.UnidadeEventoMapper;
import jakarta.validation.Validator;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class UnidadeService {
    private final UnidadeRepository unidades;
    private final EspecialidadeRepository especialidades;
    private final UnidadeMapper mapper;
    private final Validator validator;
    private final UnidadeEventoMapper eventoMapper;
    private final ApplicationEventPublisher eventos;

    public UnidadeService(UnidadeRepository unidades, EspecialidadeRepository especialidades,
                          UnidadeMapper mapper, Validator validator, UnidadeEventoMapper eventoMapper,
                          ApplicationEventPublisher eventos) {
        this.unidades = unidades;
        this.especialidades = especialidades;
        this.mapper = mapper;
        this.validator = validator;
        this.eventoMapper = eventoMapper;
        this.eventos = eventos;
    }

    @Transactional(readOnly = true)
    public Page<UnidadeResponse> listar(TipoUnidade tipo, String uf, String codigoIbge,
                                        String especialidade, Pageable pageable) {
        return unidades.buscar(tipo, uf, codigoIbge, especialidade, pageable).map(mapper::paraResponse);
    }

    @Transactional(readOnly = true)
    public UnidadeResponse consultar(UUID id) {
        return mapper.paraResponse(buscar(id));
    }

    @Transactional
    public UnidadeResponse criar(UnidadeRequest request) {
        validar(request);
        if (unidades.existsByCodigoCnes(request.codigoCnes())) {
            throw new ConflitoException("CNES já cadastrado.");
        }
        List<Especialidade> selecionadas = buscarEspecialidades(request.especialidades());
        Unidade unidade = new Unidade(request.codigoCnes(), request.nome(), request.tipo(), request.porte());
        preencher(unidade, request, selecionadas);
        try {
            Unidade salva = unidades.saveAndFlush(unidade);
            eventos.publishEvent(new UnidadeAlteradaEvent("unidade.criada", eventoMapper.paraEvento(salva)));
            return mapper.paraResponse(salva);
        } catch (DataIntegrityViolationException ex) {
            if (conflitoCnes(ex)) {
                throw new ConflitoException("CNES já cadastrado.");
            }
            throw ex;
        }
    }

    @Transactional
    public UnidadeResponse atualizar(UUID id, UnidadeRequest request) {
        Unidade unidade = buscar(id);
        if (!unidade.getCodigoCnes().equals(request.codigoCnes())) {
            throw new RegraNegocioException("O CNES da unidade não pode ser alterado.");
        }
        validar(request);
        List<Especialidade> selecionadas = buscarEspecialidades(request.especialidades());
        unidade.limparHorarios();
        unidades.flush();
        preencher(unidade, request, selecionadas);
        Unidade salva = unidades.saveAndFlush(unidade);
        eventos.publishEvent(new UnidadeAlteradaEvent("unidade.atualizada", eventoMapper.paraEvento(salva)));
        return mapper.paraResponse(salva);
    }

    private Unidade buscar(UUID id) {
        return unidades.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Unidade não encontrada."));
    }

    private List<Especialidade> buscarEspecialidades(List<String> codigos) {
        Set<String> unicos = new HashSet<>(codigos);
        if (unicos.size() != codigos.size()) {
            throw new RegraNegocioException("Especialidades duplicadas.");
        }
        List<Especialidade> encontradas = especialidades.findByCodigoIn(unicos);
        if (encontradas.size() != unicos.size() || encontradas.stream().anyMatch(e -> !e.isAtiva())) {
            throw new RegraNegocioException("Especialidade inexistente ou inativa.");
        }
        return encontradas;
    }

    private void validar(UnidadeRequest request) {
        if (!validator.validate(request, UnidadeRequest.CoordenadasValidas.class).isEmpty()
            || request.latitude().stripTrailingZeros().scale() > 6
            || request.longitude().stripTrailingZeros().scale() > 6) {
            throw new RegraNegocioException("Coordenadas fora dos limites permitidos.");
        }
        if (!request.tipo().aceitaPorte(request.porte())) {
            throw new RegraNegocioException("Porte incompatível com o tipo da unidade.");
        }
        Set<String> turnos = new HashSet<>();
        for (var horario : request.horarios()) {
            if (!horario.fecha().isAfter(horario.abre())
                || !turnos.add(horario.diaSemana() + ":" + horario.abre())) {
                throw new RegraNegocioException("Horário inválido ou duplicado.");
            }
        }
    }

    private void preencher(Unidade unidade, UnidadeRequest request, List<Especialidade> selecionadas) {
        var endereco = request.endereco();
        unidade.setNome(request.nome());
        unidade.classificar(request.tipo(), request.porte());
        unidade.definirEndereco(endereco.logradouro(), endereco.numero(), endereco.bairro(), endereco.municipio(),
            endereco.codigoIbge(), endereco.uf(), endereco.cep());
        unidade.definirLocalizacao(request.latitude(), request.longitude());
        unidade.setTelefone(request.telefone());
        unidade.setStatusOperacao(request.statusOperacao());
        unidade.setFunciona24h(request.funciona24h());
        unidade.setOrigemDado(request.origemDado());
        request.horarios().forEach(h -> unidade.adicionarHorario(h.diaSemana(), h.abre(), h.fecha()));
        unidade.substituirEspecialidades(selecionadas);
    }

    private boolean conflitoCnes(Throwable ex) {
        for (Throwable causa = ex; causa != null; causa = causa.getCause()) {
            if (causa instanceof ConstraintViolationException violacao
                && "uk_unidade_codigo_cnes".equalsIgnoreCase(violacao.getConstraintName())) {
                return true;
            }
        }
        return false;
    }
}
