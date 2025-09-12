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

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider(PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, DaoAuthenticationProvider authProvider)
            throws Exception {

        http
                .authenticationProvider(authProvider)
                .authorizeHttpRequests(auth -> auth
                        // Public resources
                        .requestMatchers(
                                "/", "/login", "/error",
                                "/resources/**", "/static/**",
                                "/css/**", "/js/**", "/images/**",
                                "/webjars/**", "/favicon.ico",
                                "/pdfs/**"                  // serve PDFs χωρίς auth
                        ).permitAll()

                        // Areas by role (LOWERCASE because your authorities are ROLE_professor etc.)
                        .requestMatchers("/foithths/**").hasRole("student")
                        .requestMatchers("/didaskon/**").hasRole("professor")
                        .requestMatchers("/gramateia/**").hasRole("secretary")

                        // Anything else needs auth
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .defaultSuccessUrl("/redirect", true)   // πάντα μετά το login στο redirect controller
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .permitAll()
                )
                // Αν δεν έχεις ανάγκη CSRF για APIs ή για απλά demo, αφήνουμε off.
                // Αν θέλεις on, βγάλ' το disable και φρόντισε για CSRF token στα forms.
                .csrf(csrf -> csrf.disable());

        return http.build();
    }
}
