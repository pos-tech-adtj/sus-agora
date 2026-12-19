package db.devmigration;

import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.util.List;
import java.util.UUID;

/** Seed de usuários somente para o profile dev. As senhas nunca ficam versionadas. */
public class V2__SeedUsuariosDemonstracao extends BaseJavaMigration {

    private static final String INSERT = """
            INSERT INTO usuario (id, username, senha_hash, perfil, unidade_id, ativo)
            VALUES (?, ?, ?, ?, ?, true)
            ON CONFLICT (username) DO NOTHING
            """;

    @Override
    public void migrate(Context context) throws Exception {
        inserirUsuarios(
                context.getConnection(),
                senhaObrigatoria("DEMO_GESTOR_PASSWORD"),
                senhaObrigatoria("DEMO_OPERADOR_PASSWORD"));
    }

    static void inserirUsuarios(Connection connection, String senhaGestor, String senhaOperador)
            throws SQLException {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(12);

        // Remove apenas as contas de demonstração legadas da TC-192, que usavam senha fixa e unidade fictícia.
        try (PreparedStatement removerLegados = connection.prepareStatement(
                """
                DELETE FROM usuario
                WHERE username = 'operador.demo'
                   OR (username = 'gestor.demo'
                       AND id <> '30000000-0000-0000-0000-000000000001'::uuid)
                """)) {
            removerLegados.executeUpdate();
        }

        List<UsuarioSeed> usuarios = List.of(
                new UsuarioSeed("30000000-0000-0000-0000-000000000001", "gestor.demo", "GESTOR", null, senhaGestor),
                new UsuarioSeed("30000000-0000-0000-0000-000000000002", "operador.upa-21-junho", "OPERADOR",
                        "10000000-0000-0000-0000-000000000001", senhaOperador),
                new UsuarioSeed("30000000-0000-0000-0000-000000000003", "operador.upa-jardim-peri", "OPERADOR",
                        "10000000-0000-0000-0000-000000000002", senhaOperador),
                new UsuarioSeed("30000000-0000-0000-0000-000000000004", "operador.ubs-vila-santana", "OPERADOR",
                        "10000000-0000-0000-0000-000000000003", senhaOperador),
                new UsuarioSeed("30000000-0000-0000-0000-000000000005", "operador.ubs-vila-pirituba", "OPERADOR",
                        "10000000-0000-0000-0000-000000000004", senhaOperador)
        );

        try (PreparedStatement statement = connection.prepareStatement(INSERT)) {
            for (UsuarioSeed usuario : usuarios) {
                statement.setObject(1, UUID.fromString(usuario.id()));
                statement.setString(2, usuario.username());
                statement.setString(3, encoder.encode(usuario.senha()));
                statement.setString(4, usuario.perfil());
                if (usuario.unidadeId() == null) {
                    statement.setNull(5, Types.OTHER);
                } else {
                    statement.setObject(5, UUID.fromString(usuario.unidadeId()));
                }
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    private static String senhaObrigatoria(String nome) {
        String valor = System.getenv(nome);
        if (valor == null || valor.isBlank() || valor.length() < 12) {
            throw new IllegalStateException(nome + " deve estar definida e conter pelo menos 12 caracteres.");
        }
        return valor;
    }

    private record UsuarioSeed(String id, String username, String perfil, String unidadeId, String senha) {
    }
}
