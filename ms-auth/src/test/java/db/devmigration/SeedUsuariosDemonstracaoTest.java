package db.devmigration;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.sql.DriverManager;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
class SeedUsuariosDemonstracaoTest {
    private static final String SENHA_GESTOR = "SenhaGestor@2026Forte";
    private static final String SENHA_OPERADOR = "SenhaOperador@2026Forte";

    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16");

    @Test
    void criaUsuariosComBcryptUnidadeCorretaERespeitaIdempotencia() throws Exception {
        try (var connection = DriverManager.getConnection(
                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())) {
            try (var statement = connection.createStatement()) {
                statement.execute("""
                        CREATE TABLE usuario (
                            id uuid PRIMARY KEY,
                            username varchar(100) NOT NULL UNIQUE,
                            senha_hash varchar(100) NOT NULL,
                            perfil varchar(20) NOT NULL,
                            unidade_id uuid,
                            ativo boolean NOT NULL DEFAULT true,
                            created_at timestamptz NOT NULL DEFAULT current_timestamp,
                            CONSTRAINT ck_usuario_perfil CHECK (perfil IN ('OPERADOR', 'GESTOR')),
                            CONSTRAINT ck_usuario_unidade CHECK (
                                (perfil = 'OPERADOR' AND unidade_id IS NOT NULL)
                                OR (perfil = 'GESTOR' AND unidade_id IS NULL)
                            )
                        )
                        """);
                statement.execute("""
                        INSERT INTO usuario (id, username, senha_hash, perfil, unidade_id)
                        VALUES ('30000000-0000-0000-0000-000000000099', 'operador.demo', 'legado-operador',
                                'OPERADOR', '10000000-0000-0000-0000-000000000099'),
                               ('30000000-0000-0000-0000-000000000098', 'gestor.demo', 'legado-gestor',
                                'GESTOR', NULL)
                        """);
            }

            V2__SeedUsuariosDemonstracao.inserirUsuarios(connection, SENHA_GESTOR, SENHA_OPERADOR);
            String hashGestorInicial = buscarTodos(connection).get("gestor.demo").senhaHash();
            String hashOperadorInicial = buscarTodos(connection).get("operador.upa-21-junho").senhaHash();
            V2__SeedUsuariosDemonstracao.inserirUsuarios(connection, SENHA_GESTOR, SENHA_OPERADOR);

            assertThat(contar(connection)).isEqualTo(5);
            assertThat(buscarTodos(connection).get("gestor.demo").senhaHash()).isEqualTo(hashGestorInicial);
            assertThat(buscarTodos(connection).get("operador.upa-21-junho").senhaHash()).isEqualTo(hashOperadorInicial);
            assertThat(contarUsername(connection, "operador.demo")).isZero();

            Map<String, UsuarioPersistido> usuarios = buscarTodos(connection);
            BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
            assertThat(encoder.matches(SENHA_GESTOR, usuarios.get("gestor.demo").senhaHash())).isTrue();
            assertThat(usuarios.get("gestor.demo").perfil()).isEqualTo("GESTOR");
            assertThat(usuarios.get("gestor.demo").unidadeId()).isNull();

            assertOperador(usuarios, encoder, "operador.upa-21-junho",
                    "10000000-0000-0000-0000-000000000001");
            assertOperador(usuarios, encoder, "operador.upa-jardim-peri",
                    "10000000-0000-0000-0000-000000000002");
            assertOperador(usuarios, encoder, "operador.ubs-vila-santana",
                    "10000000-0000-0000-0000-000000000003");
            assertOperador(usuarios, encoder, "operador.ubs-vila-pirituba",
                    "10000000-0000-0000-0000-000000000004");
        }
    }

    private static void assertOperador(Map<String, UsuarioPersistido> usuarios,
                                       BCryptPasswordEncoder encoder,
                                       String username,
                                       String unidadeId) {
        UsuarioPersistido usuario = usuarios.get(username);
        assertThat(usuario).isNotNull();
        assertThat(usuario.perfil()).isEqualTo("OPERADOR");
        assertThat(usuario.unidadeId()).isEqualTo(UUID.fromString(unidadeId));
        assertThat(encoder.matches(SENHA_OPERADOR, usuario.senhaHash())).isTrue();
    }

    private static int contar(java.sql.Connection connection) throws Exception {
        try (var statement = connection.createStatement(); var result = statement.executeQuery("SELECT count(*) FROM usuario")) {
            result.next();
            return result.getInt(1);
        }
    }

    private static int contarUsername(java.sql.Connection connection, String username) throws Exception {
        try (var statement = connection.prepareStatement("SELECT count(*) FROM usuario WHERE username = ?")) {
            statement.setString(1, username);
            try (var result = statement.executeQuery()) {
                result.next();
                return result.getInt(1);
            }
        }
    }

    private static Map<String, UsuarioPersistido> buscarTodos(java.sql.Connection connection) throws Exception {
        var usuarios = new java.util.HashMap<String, UsuarioPersistido>();
        try (var statement = connection.createStatement();
             var result = statement.executeQuery("SELECT username, senha_hash, perfil, unidade_id FROM usuario")) {
            while (result.next()) {
                Object unidade = result.getObject("unidade_id");
                usuarios.put(result.getString("username"), new UsuarioPersistido(
                        result.getString("senha_hash"), result.getString("perfil"),
                        unidade == null ? null : UUID.fromString(unidade.toString())));
            }
        }
        return usuarios;
    }

    private record UsuarioPersistido(String senhaHash, String perfil, UUID unidadeId) {
    }
}
