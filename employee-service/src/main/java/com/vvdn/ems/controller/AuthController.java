package com.vvdn.ems.controller;


import com.vvdn.ems.dto.AuthResponse;
import com.vvdn.ems.dto.LoginRequest;
import com.vvdn.ems.exception.DuplicateResourceException;
import com.vvdn.ems.model.AppUser;
import com.vvdn.ems.repository.AppUserRepository;
import com.vvdn.ems.security.JwtService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthenticationManager authManager;
    private final AppUserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwtService;

    @PostMapping("/register")
    public ResponseEntity<Void> register(@Valid @RequestBody LoginRequest req){
        if(users.findByUsername(req.username()).isPresent()){
            throw new DuplicateResourceException("Username already taken");
        }
        AppUser u=new AppUser();
        u.setUsername(req.username());
        u.setPassword(encoder.encode(req.password()));
        u.setRole("USER");
        users.save(u);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest req){
        authManager.authenticate(new UsernamePasswordAuthenticationToken(req.username(),req.password()));
        AppUser u=users.findByUsername(req.username()).orElseThrow();
        return new AuthResponse(jwtService.generate(u.getUsername(),u.getRole()),u.getUsername(),u.getRole());
    }
}