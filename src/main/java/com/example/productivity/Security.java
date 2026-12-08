package com.example.productivity;
import com.example.productivity.Entities.AppUser;
import com.example.productivity.repository.Users;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.security.authentication.*;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.*;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.stereotype.*;
import org.springframework.web.filter.OncePerRequestFilter;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.io.IOException;

@Service @RequiredArgsConstructor class UserDetailsServiceImpl implements UserDetailsService {
 private final Users users;
 public UserDetails loadUserByUsername(String email){return users.findByEmail(email).orElseThrow(()->new UsernameNotFoundException("User not found"));}
}
@Service class JwtService {
 @Value("${app.jwt.secret}") String secret; @Value("${app.jwt.expiration-ms}") long expiry;
 SecretKey key(){return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));}
 String create(AppUser u){Date now=new Date();return Jwts.builder().subject(u.getEmail()).claim("role",u.getRole().name()).issuedAt(now).expiration(new Date(now.getTime()+expiry)).signWith(key()).compact();}
 String username(String token){return Jwts.parser().verifyWith(key()).build().parseSignedClaims(token).getPayload().getSubject();}
}
@Component @RequiredArgsConstructor class JwtFilter extends OncePerRequestFilter {
 private final JwtService jwt; private final UserDetailsServiceImpl uds;
 protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain)throws ServletException,IOException{
  String h=req.getHeader("Authorization");
  if(h!=null&&h.startsWith("Bearer ")&&SecurityContextHolder.getContext().getAuthentication()==null){
   try{String name=jwt.username(h.substring(7));UserDetails u=uds.loadUserByUsername(name);
    var auth=new UsernamePasswordAuthenticationToken(u,null,u.getAuthorities());SecurityContextHolder.getContext().setAuthentication(auth);
   }catch(Exception ignored){}
  } chain.doFilter(req,res);
 }
}
@Configuration @EnableMethodSecurity @RequiredArgsConstructor
class SecurityConfig {
 private final JwtFilter filter; private final UserDetailsServiceImpl uds;

 @Bean
 SecurityFilterChain chain(HttpSecurity http) throws Exception {
  return http
          .csrf(c -> c.disable())
          .cors(c -> {})
          .sessionManagement(s ->
                  s.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
          )
          .authorizeHttpRequests(a -> a
                  .requestMatchers(
                          "/api/auth/register",
                          "/api/auth/login"
                  ).permitAll()
                  .requestMatchers("/error").permitAll()
                  .anyRequest().authenticated()
          )
          .authenticationProvider(provider())
          .addFilterBefore(filter, UsernamePasswordAuthenticationFilter.class)
          .build();
 }

 @Bean DaoAuthenticationProvider provider(){var p=new DaoAuthenticationProvider();p.setUserDetailsService(uds);p.setPasswordEncoder(encoder());return p;}
 @Bean PasswordEncoder encoder(){return new BCryptPasswordEncoder();}
 @Bean AuthenticationManager authManager(AuthenticationConfiguration c)throws Exception{return c.getAuthenticationManager();}
 @Bean org.springframework.web.cors.CorsConfigurationSource corsConfigurationSource(){
  var c=new org.springframework.web.cors.CorsConfiguration();c.setAllowedOrigins(List.of("http://localhost:5173","http://localhost:3000"));
  c.setAllowedMethods(List.of("GET","POST","PUT","PATCH","DELETE","OPTIONS"));c.setAllowedHeaders(List.of("Authorization","Content-Type"));
  var s=new org.springframework.web.cors.UrlBasedCorsConfigurationSource();s.registerCorsConfiguration("/**",c);return s;
 }
}