package com.fsd41.review.config;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fsd41.review.auth.*;
import com.fsd41.review.web.ApiResponse;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.session.NullAuthenticatedSessionStrategy;
import org.springframework.security.web.csrf.*;
@Configuration
public class SecurityConfig {
    @Bean PasswordEncoder passwordEncoder(){return new BCryptPasswordEncoder();}
    @Bean CookieCsrfTokenRepository csrfRepository(@Value("${app.cookie.secure}")boolean secure){
        CookieCsrfTokenRepository repo=CookieCsrfTokenRepository.withHttpOnlyFalse();
        repo.setCookiePath("/");repo.setCookieCustomizer(cookie->cookie.sameSite("Lax").secure(secure));return repo;
    }
    @Bean SecurityFilterChain security(HttpSecurity http,JwtService tokens,MongoTemplate mongo,ObjectMapper mapper,CookieCsrfTokenRepository csrfRepo)throws Exception{
        return http
            .csrf(csrf->csrf.csrfTokenRepository(csrfRepo).csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()).sessionAuthenticationStrategy(new NullAuthenticatedSessionStrategy()))
            .sessionManagement(sm->sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth->auth
                .requestMatchers("/api/health","/api/auth/csrf","/api/auth/login","/api/auth/register","/swagger-ui/**","/swagger-ui.html","/v3/api-docs/**","/error").permitAll()
                .anyRequest().authenticated())
            .exceptionHandling(e->e.authenticationEntryPoint((req,res,ex)->{
                res.setStatus(401);res.setContentType("application/json");mapper.writeValue(res.getOutputStream(),ApiResponse.error(401,"UNAUTHENTICATED","Sign in required",Map.of(),req.getRequestURI()));
            }).accessDeniedHandler((req,res,ex)->{
                res.setStatus(403);res.setContentType("application/json");mapper.writeValue(res.getOutputStream(),ApiResponse.error(403,"ACCESS_DENIED","Permission denied or invalid CSRF token",Map.of(),req.getRequestURI()));
            }))
            .addFilterBefore(new JwtFilter(tokens,mongo),UsernamePasswordAuthenticationFilter.class).build();
    }
}
