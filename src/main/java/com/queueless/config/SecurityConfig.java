
package com.queueless.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Value("${OWNER_USERNAME}")
    private String ownerUsername;

    @Value("${OWNER_PASSWORD}")
    private String ownerPassword;

    @Bean
    public UserDetailsService userDetailsService(
            PasswordEncoder passwordEncoder) {

        UserDetails owner = User.withUsername(ownerUsername)
                .password(passwordEncoder.encode(ownerPassword))
                .roles("OWNER")
                .build();

        return new InMemoryUserDetailsManager(owner);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http
            .csrf(csrf -> csrf
                .ignoringRequestMatchers(
                    "/api/customers/**",
                    "/api/queue/join",
                    "/api/notifications/**"
                )
            )
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers(
                    "/owner-login.html",
                    "/api/csrf",
                    "/error"
                ).permitAll()
                .requestMatchers(
                    "/owner-dashboard.html",
                    "/owner-queue.html",
                    "/api/owner/**",
                    "/api/queue/owner/**"
                ).hasRole("OWNER")
                .requestMatchers(
                    "/",
                    "/index.html",
                    "/customer-register.html",
                    "/customer-login.html",
                    "/customer-dashboard.html",
                    "/customer-notifications.html",
                    "/business-selection.html",
                    "/service-selection.html",
                    "/queue-ticket.html",
                    "/customer-queue-status.html",
                    "/ai-wait-prediction.html",
                    "/api/customers/**",
                    "/api/businesses/**",
                    "/api/services/**",
                    "/api/queue/join",
                    "/api/queue/customer/**",
                    "/api/notifications/**"
                ).permitAll()
                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .loginPage("/owner-login.html")
                .loginProcessingUrl("/login")
                .defaultSuccessUrl("/owner-dashboard.html", true)
                .failureUrl("/owner-login.html?error=true")
                .permitAll()
            )
            .logout(logout -> logout
                .logoutSuccessUrl("/")
            );

        return http.build();
    }
}
