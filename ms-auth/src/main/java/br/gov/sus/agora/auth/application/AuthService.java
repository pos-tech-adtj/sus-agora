package br.gov.sus.agora.auth.application;

import br.gov.sus.agora.auth.api.dto.LoginResponse;
import br.gov.sus.agora.auth.domain.Usuario;
import br.gov.sus.agora.auth.infra.UsuarioRepository;
import br.gov.sus.agora.auth.infra.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService
    ) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(String username, String senha) {
        String usernameNormalizado = Usuario.normalizarUsername(username);
        Usuario usuario = usuarioRepository.findByUsername(usernameNormalizado)
                .orElseThrow(CredenciaisInvalidasException::new);

        // A mesma resposta é usada para senha incorreta e usuário inativo.
        if (!passwordEncoder.matches(senha, usuario.getSenhaHash()) || !usuario.isAtivo()) {
            throw new CredenciaisInvalidasException();
        }

        return new LoginResponse(
                jwtService.emitirToken(usuario),
                JwtService.EXPIRATION_SECONDS,
                usuario.getPerfil(),
                usuario.getUnidadeId()
        );
    }
}
