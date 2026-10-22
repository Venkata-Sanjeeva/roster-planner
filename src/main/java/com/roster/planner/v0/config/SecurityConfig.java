package com.roster.planner.v0.config;

import com.roster.planner.v0.security.JwtAuthFilter;
import com.roster.planner.v0.service.CustomUserDetailsService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;

@Configuration
@EnableMethodSecurity
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

	
    private final CustomUserDetailsService customUserDetailsService;
    private final JwtAuthFilter jwtAuthFilter;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity httpSecurity) throws Exception {
        return httpSecurity
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // 1. Public Endpoints
                		.requestMatchers(
                			    "/api/auth/**",
                			    "/api/public/**",
                			    "/v3/api-docs/**",     // OpenAPI JSON/YAML docs
                			    "/v3/api-docs.yaml",   // Sometimes needed specifically
                			    "/swagger-ui/**",      // Swagger UI HTML and static assets
                			    "/swagger-ui.html"    // Legacy redirect path
                			).permitAll()
                                .requestMatchers("/api/team/lead/**").hasAuthority("TEAM_LEAD")
                                .requestMatchers("/api/team/any/**").hasAnyAuthority("EMPLOYEE", "TEAM_LEAD", "SHIFT_MANAGER", "MANAGER")
                                .requestMatchers("/api/joinRequest/employee/**").hasAnyAuthority("EMPLOYEE", "TEAM_LEAD", "SHIFT_LEAD", "MANAGER")
                                .requestMatchers("/api/joinRequest/teamLead/**").hasAuthority("TEAM_LEAD")
                                .requestMatchers("/api/joinRequest/any/**").hasAnyAuthority("EMPLOYEE", "TEAM_LEAD", "SHIFT_MANAGER", "MANAGER")
                                .requestMatchers("/api/leaves/lead/**").hasAuthority("TEAM_LEAD")
                                .requestMatchers("/api/leaves/emp/**").hasAnyAuthority("EMPLOYEE", "TEAM_LEAD", "SHIFT_MANAGER", "MANAGER")
                                .requestMatchers("/api/shift/lead/**").hasAuthority("TEAM_LEAD")
                                .requestMatchers("/api/roster/lead/**").hasAuthority("TEAM_LEAD")
                        // 2. Secured Endpoints (Fixed Syntax)
//                         .requestMatchers("/api/trip/**", "/api/expenses/**").hasAuthority("USER")
                        
                        // 3. Final Catch-all
                        .anyRequest().authenticated()
                )
                .authenticationProvider(authenticationProvider()) 
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }
    
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
    	CorsConfiguration configuration = new CorsConfiguration();
        // Use allowedOriginPatterns instead of allowedOrigins("*") if you ever use credentials
        configuration.setAllowedOrigins(Arrays.asList("*")); 
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(Arrays.asList("Authorization", "Content-Type", "Accept"));
        configuration.setAllowCredentials(false); // Set to true if needed, but origins cannot be "*"

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
    
    @Bean
    public AuthenticationProvider authenticationProvider() {
        // Pass the service directly into the constructor as the error requires
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider(customUserDetailsService);
        
        // Set the password encoder separately
        authProvider.setPasswordEncoder(passwordEncoder());
        
        return authProvider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
