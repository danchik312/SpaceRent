package com.example.demo;

import com.example.demo.service.StaffService;

import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {
    // A deleted manager must lose access even if their session is still open.
    private boolean canReview(Authentication user, StaffService staff) {
        for (GrantedAuthority role : user.getAuthorities()) {
            if ("ROLE_ADMIN".equals(role.getAuthority())) return true;
            if ("ROLE_MANAGER".equals(role.getAuthority())) return staff.enabled(user.getName());
        }
        return false;
    }

    @Bean
    SecurityFilterChain access(HttpSecurity http, StaffService staff) throws Exception {
        http.authorizeHttpRequests(
                rules -> {
                    // Public pages and the two customer forms
                    rules.requestMatchers(
                                    HttpMethod.GET,
                                    "/",
                                    "/apply",
                                    "/track",
                                    "/admin",
                                    "/admin/",
                                    "/error",
                                    "/style.css",
                                    "/site.js",
                                    "/*.jpg")
                            .permitAll();
                    rules.requestMatchers(HttpMethod.POST, "/apply", "/track").permitAll();

                    // Staff inbox and contract list
                    rules.requestMatchers(
                                    "/manager",
                                    "/manager/pending",
                                    "/list/requests",
                                    "/list/contracts",
                                    "/decision")
                            .access(
                                    (authentication, context) ->
                                            new AuthorizationDecision(
                                                    canReview(authentication.get(), staff)));


                    rules.anyRequest().hasRole("ADMIN");
                });
        http.formLogin(
                login -> {
                    login.loginPage("/login").permitAll();
                    login.successHandler(
                            (request, response, user) -> {
                                if ("admin".equals(user.getName())) response.sendRedirect("/admin");
                                else response.sendRedirect("/manager");
                            });
                });
        http.logout(logout -> logout.logoutSuccessUrl("/"));
        return http.build();
    }
}
