package br.gov.sus.agora.unidades.infra;

import br.gov.sus.agora.unidades.domain.Especialidade;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EspecialidadeRepository extends JpaRepository<Especialidade, UUID> {

    Optional<Especialidade> findByCodigo(String codigo);

    List<Especialidade> findByCodigoIn(Collection<String> codigos);
}
