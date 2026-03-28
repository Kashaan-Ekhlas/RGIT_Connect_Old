package com.rgitconnect.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final UserDetailsService userDetailsService;
    private final com.rgitconnect.user.UserRepository userRepository;

    public SecurityConfig(UserDetailsService userDetailsService, com.rgitconnect.user.UserRepository userRepository) {
        this.userDetailsService = userDetailsService;
        this.userRepository = userRepository;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.ignoringRequestMatchers("/api/**"))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                    "/", "/index.html", "/login.html", "/register.html", 
                    "/css/**", "/js/**", "/images/**", "/error",
                    "/api/auth/register", "/api/auth/confirm",
                    "/api/auth/password-reset/request",
                    "/api/auth/password-reset/verify",
                    "/api/auth/password-reset/complete").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/announcements").hasRole("ADMIN")
                .requestMatchers("/api/admin/**", "/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .loginPage("/login.html").permitAll()
                .loginProcessingUrl("/api/auth/login")
                .successHandler(authenticationSuccessHandler())
                .failureHandler((request, response, exception) -> {
                    String message = "Unable to log in. Please try again.";
                    if (exception instanceof DisabledException) {
                        message = "Your account is not confirmed yet. Please verify your email before logging in.";
                    } else if (exception instanceof BadCredentialsException) {
                        String email = request.getParameter("username");
                        String password = request.getParameter("password");
                        com.rgitconnect.user.User user = userRepository.findByEmail(email).orElse(null);
                        if (user == null) {
                            message = "No account was found for that email address.";
                        } else if (password != null && !passwordEncoder().matches(password, user.getPassword())) {
                            message = "The password you entered is incorrect.";
                        } else {
                            message = "Invalid email or password.";
                        }
                    }
                    response.sendRedirect("/login.html?error=" + URLEncoder.encode(message, StandardCharsets.UTF_8));
                })
            )
            .logout(logout -> logout
                .logoutUrl("/api/auth/logout")
                .logoutSuccessUrl("/login.html?logout=true")
                .deleteCookies("JSESSIONID")
                .invalidateHttpSession(true)
            )
            .rememberMe(remember -> remember
                .rememberMeParameter("remember-me")
                .tokenValiditySeconds(1209600) // 14 days
            );

        return http.build();
    }

    @Bean
    public org.springframework.security.web.authentication.AuthenticationSuccessHandler authenticationSuccessHandler() {
        return (request, response, authentication) -> {
            // Update last login timestamp for the authenticated user
            String email = authentication.getName();
            try {
                // Lazily get UserRepository without circular dep: via WebApplicationContext
                org.springframework.web.context.WebApplicationContext ctx =
                        org.springframework.web.context.support.WebApplicationContextUtils
                                .getRequiredWebApplicationContext(request.getServletContext());
                com.rgitconnect.user.UserRepository userRepository = ctx.getBean(com.rgitconnect.user.UserRepository.class);
                java.util.Optional<com.rgitconnect.user.User> userOpt = userRepository.findByEmail(email);
                userOpt.ifPresent(u -> {
                    u.setLastLogin(java.time.Instant.now());
                    userRepository.save(u);
                });
            } catch (Exception ignored) {
                // Do not block login on audit failure
            }
            response.sendRedirect("/home.html");
        };
    }
}
