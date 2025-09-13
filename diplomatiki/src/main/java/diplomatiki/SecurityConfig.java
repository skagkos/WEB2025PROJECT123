package diplomatiki;

import diplomatiki.service.UserDetailsServiceImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    private final UserDetailsServiceImpl userDetailsService;

    public SecurityConfig(UserDetailsServiceImpl userDetailsService) {
        this.userDetailsService = userDetailsService;
    }

    // BCrypt (ταιριάζει με το seeding και το migration των passwords)
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // Χρησιμοποιούμε ρητά DaoAuthenticationProvider με το δικό μας UserDetailsService
    @Bean
    public DaoAuthenticationProvider authenticationProvider(PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return provider;
    }

    // Αν το χρειάζεσαι για manual authentication (π.χ. σε services)
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, DaoAuthenticationProvider authProvider)
            throws Exception {

        http.authenticationProvider(authProvider);

        http.authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/login",
                        "/resources/**", "/static/**", "/css/**", "/js/**", "/images/**", "/webjars/**")
                .permitAll()
                .requestMatchers("/foithths/**").hasRole("STUDENT")
                .requestMatchers("/didaskon/**").hasRole("PROFESSOR")
                .requestMatchers("/gramateia/**").hasRole("SECRETARY")
                .anyRequest().authenticated()
        );

        http.formLogin(form -> form
                .loginPage("/login")
                .defaultSuccessUrl("/redirect", true)
                .permitAll()
        );

        http.logout(logout -> logout
                .logoutSuccessUrl("/login?logout")
                .permitAll()
        );

        // Αν δεν έχεις endpoints που απαιτούν CSRF (μόνο τυπικές φόρμες login), μπορεις να το κρατήσεις απενεργοποιημένο
        http.csrf(csrf -> csrf.disable());

        return http.build();
    }
}
