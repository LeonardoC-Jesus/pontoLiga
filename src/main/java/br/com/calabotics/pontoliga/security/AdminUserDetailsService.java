package br.com.calabotics.pontoliga.security;

import br.com.calabotics.pontoliga.entity.Admin;
import br.com.calabotics.pontoliga.repository.AdminRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * Ensina o Spring Security a buscar o administrador no banco.
 * Ensina o Spring Security a buscar e identificar os usuários do sistema.
 */
@Service
public class AdminUserDetailsService implements UserDetailsService {

    private final AdminRepository adminRepository;
    private final PasswordEncoder passwordEncoder;
    private final String memberUsername;
    private final String memberPassword;

    public AdminUserDetailsService(AdminRepository adminRepository,
                                   PasswordEncoder passwordEncoder,
                                   @Value("${app.member.username:}") String memberUsername,
                                   @Value("${app.member.password:}") String memberPassword) {

        this.adminRepository = adminRepository;
        this.passwordEncoder = passwordEncoder;
        this.memberUsername = memberUsername;
        this.memberPassword = memberPassword;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {

        Admin admin = adminRepository
                .findByUsernameIgnoreCase(username.trim())
                .orElse(null);

        if (admin != null) {
            return User
                    .withUsername(admin.getUsername())
                    .password(admin.getSenhaHash())
                    .roles("ADMIN")
                    .build();
        }

        if (memberUsername != null
                && !memberUsername.isBlank()
                && memberPassword != null
                && !memberPassword.isBlank()
                && memberUsername.trim().equalsIgnoreCase(username.trim())) {

            return User.withUsername(memberUsername.trim())
                    .password(passwordEncoder.encode(memberPassword))
                    .roles("MEMBER")
                    .build();
        }

        throw new UsernameNotFoundException("Usuário não encontrado.");
    }
}
