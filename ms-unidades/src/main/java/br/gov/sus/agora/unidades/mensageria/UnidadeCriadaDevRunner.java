package br.gov.sus.agora.unidades.mensageria;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("dev")
public class UnidadeCriadaDevRunner implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(UnidadeCriadaDevRunner.class);
    private final PublicarUnidadesExistentesService service;

    public UnidadeCriadaDevRunner(PublicarUnidadesExistentesService service) {
        this.service = service;
    }

    @Override
    public void run(String... args) {
        int quantidade = service.publicarTodas();
        log.info("Publicados {} eventos unidade.criada para sincronizar o seed com ms-lotacao.", quantidade);
    }
}
