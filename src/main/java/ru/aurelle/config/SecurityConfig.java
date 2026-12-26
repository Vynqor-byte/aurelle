package ru.aurelle.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.web.filter.OncePerRequestFilter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import ru.aurelle.account.AccountService;
import ru.aurelle.account.CustomerRepository;
import ru.aurelle.checkout.Bag;

import java.io.IOException;
import java.util.Locale;

@Configuration
public class SecurityConfig {
    @Bean
    PasswordEncoder passwords() { return new BCryptPasswordEncoder(); }

    @Bean
    UserDetailsService users(CustomerRepository customers) {
        return email -> {
            var customer = customers.findByEmail(email.strip().toLowerCase(Locale.ROOT))
                    .orElseThrow(() -> new UsernameNotFoundException("Пользователь не найден"));
            return User.withUsername(customer.getEmail()).password(customer.getPasswordHash())
                    .roles(customer.isAdmin() ? "ADMIN" : "USER")
                    .disabled(!customer.isEnabled()).build();
        };
    }

    @Bean
    SecurityFilterChain web(HttpSecurity http, CustomerRepository customers, AccountService accounts, Bag bag)
            throws Exception {
        var success = new SavedRequestAwareAuthenticationSuccessHandler();
        success.setDefaultTargetUrl("/account");

        http.authorizeHttpRequests(auth -> auth
                        .requestMatchers("/admin", "/admin/**").hasRole("ADMIN")
                        .requestMatchers("/account", "/account/**", "/checkout", "/reviews/**").authenticated()
                        .anyRequest().permitAll())
                .formLogin(login -> login.loginPage("/login").successHandler((req, res, authentication) -> {
                    if (!bag.favorites().isEmpty()) {
                        accounts.mergeFavorites(authentication.getName(), bag.favorites());
                        bag.clearFavorites();
                    }
                    success.onAuthenticationSuccess(req, res, authentication);
                }).permitAll())
                .logout(logout -> logout.logoutSuccessUrl("/"))
                .addFilterBefore(new OncePerRequestFilter() {
                    // Блокировка действует также для уже открытого личного кабинета.
                    @Override
                    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                                    FilterChain chain) throws ServletException, IOException {
                        var user = request.getUserPrincipal();
                        if (user != null && !request.getRequestURI().startsWith("/images/")) {
                            var current = customers.findByEmail(user.getName()).orElse(null);
                            if (current == null || !current.isEnabled()) {
                                new SecurityContextLogoutHandler().logout(request, response, null);
                                response.sendRedirect("/login?blocked");
                                return;
                            }
                            request.setAttribute("viewer", current);
                        }
                        chain.doFilter(request, response);
                    }
                }, AuthorizationFilter.class);
        return http.build();
    }
}
