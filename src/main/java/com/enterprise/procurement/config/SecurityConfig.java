package com.enterprise.procurement.config;

import com.enterprise.procurement.auth.ProcflowUserDetailsService;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationProvider procflowAuthenticationProvider(
            ProcflowUserDetailsService userDetailsService,
            PasswordEncoder passwordEncoder
    ) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return provider;
    }

    @Bean
    public UserDetailsService userDetailsService(PasswordEncoder encoder) {
        InMemoryUserDetailsManager manager = new InMemoryUserDetailsManager();
        manager.createUser(User.withUsername("requester@example.com")
                .password(encoder.encode("password"))
                .roles("REQUESTER")
                .build());
        manager.createUser(User.withUsername("manager@example.com")
                .password(encoder.encode("password"))
                .roles("MANAGER")
                .build());
        manager.createUser(User.withUsername("supplier@example.com")
                .password(encoder.encode("password"))
                .roles("SUPPLIER")
                .build());
        manager.createUser(User.withUsername("compliance@example.com")
                .password(encoder.encode("password"))
                .roles("COMPLIANCE")
                .build());
        manager.createUser(User.withUsername("admin@example.com")
                .password(encoder.encode("password"))
                .roles("ADMIN")
                .build());
        return manager;
    }

    @Bean
    @Order(1)
    public SecurityFilterChain requesterChain(HttpSecurity http) throws Exception {
        http.securityMatcher("/requester/**", "/login/requester", "/login/requester/process")
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/login/requester", "/login/requester/process").permitAll()
                .anyRequest().hasRole("REQUESTER"))
            .formLogin(form -> form
                .loginPage("/login/requester")
                .loginProcessingUrl("/login/requester/process")
                .usernameParameter("email")
                .passwordParameter("password")
                .defaultSuccessUrl("/requester/home", true)
                .permitAll())
            .logout(logout -> logout.logoutUrl("/logout").logoutSuccessUrl("/login/requester"))
            .csrf(csrf -> csrf.disable());
        return http.build();
    }

    @Bean
    @Order(2)
    public SecurityFilterChain managerChain(HttpSecurity http) throws Exception {
        http.securityMatcher("/manager/**", "/login/manager", "/login/manager/process")
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/login/manager", "/login/manager/process").permitAll()
                .anyRequest().hasRole("MANAGER"))
            .formLogin(form -> form
                .loginPage("/login/manager")
                .loginProcessingUrl("/login/manager/process")
                .usernameParameter("email")
                .passwordParameter("password")
                .defaultSuccessUrl("/manager/home", true)
                .permitAll())
            .logout(logout -> logout.logoutUrl("/logout").logoutSuccessUrl("/login/manager"))
            .csrf(csrf -> csrf.disable());
        return http.build();
    }

    @Bean
    @Order(3)
    public SecurityFilterChain supplierChain(HttpSecurity http) throws Exception {
        http.securityMatcher("/supplier/**", "/login/supplier", "/login/supplier/process")
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/login/supplier", "/login/supplier/process").permitAll()
                .anyRequest().hasRole("SUPPLIER"))
            .formLogin(form -> form
                .loginPage("/login/supplier")
                .loginProcessingUrl("/login/supplier/process")
                .usernameParameter("email")
                .passwordParameter("password")
                .defaultSuccessUrl("/supplier/home", true)
                .permitAll())
            .logout(logout -> logout.logoutUrl("/logout").logoutSuccessUrl("/login/supplier"))
            .csrf(csrf -> csrf.disable());
        return http.build();
    }

    @Bean
    @Order(4)
    public SecurityFilterChain complianceChain(HttpSecurity http) throws Exception {
        http.securityMatcher("/compliance/**", "/login/compliance", "/login/compliance/process")
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/login/compliance", "/login/compliance/process").permitAll()
                .anyRequest().hasRole("COMPLIANCE"))
            .formLogin(form -> form
                .loginPage("/login/compliance")
                .loginProcessingUrl("/login/compliance/process")
                .usernameParameter("email")
                .passwordParameter("password")
                .defaultSuccessUrl("/compliance/home", true)
                .permitAll())
            .logout(logout -> logout.logoutUrl("/logout").logoutSuccessUrl("/login/compliance"))
            .csrf(csrf -> csrf.disable());
        return http.build();
    }

    @Bean
    @Order(5)
    public SecurityFilterChain adminChain(HttpSecurity http) throws Exception {
        http.securityMatcher("/admin/**", "/login/admin", "/login/admin/process")
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/login/admin", "/login/admin/process").permitAll()
                .anyRequest().hasRole("ADMIN"))
            .formLogin(form -> form
                .loginPage("/login/admin")
                .loginProcessingUrl("/login/admin/process")
                .usernameParameter("email")
                .passwordParameter("password")
                .defaultSuccessUrl("/admin/home", true)
                .permitAll())
            .logout(logout -> logout.logoutUrl("/logout").logoutSuccessUrl("/login/admin"))
            .csrf(csrf -> csrf.disable());
        return http.build();
    }

    @Bean
    @Order(6)
    public SecurityFilterChain defaultChain(
            HttpSecurity http,
            AuthenticationProvider procflowAuthenticationProvider
    ) throws Exception {
        http
            .authenticationProvider(procflowAuthenticationProvider)
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                    "/",
                    "/login",
                    "/register",
                    "/auth/csrf",
                    "/swagger-ui.html",
                    "/swagger-ui/**",
                    "/v3/api-docs/**",
                    "/h2-console/**",
                    "/actuator/**",
                    "/css/**",
                    "/js/**",
                    "/images/**",
                    "/favicon.ico",
                    "/error"
                ).permitAll()
                .requestMatchers("/dashboard", "/index.html", "/api/**").authenticated()
                .anyRequest().permitAll()
            )
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .usernameParameter("identity")
                .passwordParameter("password")
                .defaultSuccessUrl("/dashboard", true)
                .failureUrl("/login?error")
                .permitAll())
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout")
                .permitAll())
            .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))
            .csrf(csrf -> csrf
                .csrfTokenRepository(new HttpSessionCsrfTokenRepository())
                .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()));
        return http.build();
    }
}
