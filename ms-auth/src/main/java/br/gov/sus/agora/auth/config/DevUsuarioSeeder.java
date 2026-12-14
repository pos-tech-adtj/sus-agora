package br.gov.sus.agora.auth.config;

import br.gov.sus.agora.auth.domain.Perfil;
import br.gov.sus.agora.auth.domain.Usuario;
import br.gov.sus.agora.auth.infra.UsuarioRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.UUID;

/** Usuários exclusivamente demonstrativos. Esta configuração só existe no profile dev. */
@Configuration
@Profile("dev")
public class DevUsuarioSeeder {

    public static final UUID UNIDADE_DEMO_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final String SENHA_DEMO = "Senha@123";

    @Bean
    CommandLineRunner criarUsuariosDemonstracao(
            UsuarioRepository repository,
            PasswordEncoder passwordEncoder
    ) {
        return args -> {
            if (!repository.existsByUsername("operador.demo")) {
                repository.save(new Usuario(
                        "operador.demo",
                        passwordEncoder.encode(SENHA_DEMO),
                        Perfil.OPERADOR,
                        UNIDADE_DEMO_ID,
                        true
                ));
            }

            if (!repository.existsByUsername("gestor.demo")) {
                repository.save(new Usuario(
                        "gestor.demo",
                        passwordEncoder.encode(SENHA_DEMO),
                        Perfil.GESTOR,
                        null,
                        true
                ));
            }
        };
    }
}
