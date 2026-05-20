package com.moedtfs.backend.controller;

import com.moedtfs.backend.dto.AuthResponse;
import com.moedtfs.backend.dto.LoginRequest;
import com.moedtfs.backend.dto.UserDto;
import com.moedtfs.backend.entity.User;
import com.moedtfs.backend.mapper.UserMapper;
import com.moedtfs.backend.service.JwtService;
import com.moedtfs.backend.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final UserService userService;
    private final JwtService jwtService;

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
            );
        } catch (BadCredentialsException | UsernameNotFoundException ex) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Invalid email or password."));
        } catch (AuthenticationException ex) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Authentication failed: " + ex.getMessage()));
        }

        final UserDetails userDetails = userService.loadUserByUsername(request.getEmail());
        final String jwt = jwtService.generateToken(userDetails);
        final User user = userService.getUserByEmail(request.getEmail());

        return ResponseEntity.ok(AuthResponse.builder()
                .token(jwt)
                .user(UserMapper.toDto(user))
                .build());
    }

    @GetMapping("/me")
    public ResponseEntity<UserDto> me(@RequestHeader("Authorization") String authHeader) {
        String token = authHeader.substring(7);
        String email = jwtService.extractUsername(token);
        return ResponseEntity.ok(UserMapper.toDto(userService.getUserByEmail(email)));
    }
}
