package br.gov.sus.agora.unidades.mensageria;

import br.gov.sus.agora.unidades.infra.UnidadeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PublicarUnidadesExistentesService {
    private final UnidadeRepository unidades;
    private final UnidadeEventoMapper mapper;
    private final UnidadeCriadaPublisher publisher;

    public PublicarUnidadesExistentesService(UnidadeRepository unidades,
                                             UnidadeEventoMapper mapper,
                                             UnidadeCriadaPublisher publisher) {
        this.unidades = unidades;
        this.mapper = mapper;
        this.publisher = publisher;
    }

    /** A transação mantém horários e especialidades lazy disponíveis durante a montagem do evento. */
    @Transactional(readOnly = true)
    public int publicarTodas() {
        var existentes = unidades.findAll();
        existentes.forEach(unidade -> publisher.publicar(mapper.paraEvento(unidade)));
        return existentes.size();
    }
}
