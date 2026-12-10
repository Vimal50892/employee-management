package com.vvdn.ems.config;

import com.vvdn.ems.model.AppUser;
import com.vvdn.ems.repository.AppUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
@Profile("dev")
@RequiredArgsConstructor
public class DevDataInitializer {
    private final AppUserRepository repository;
    private final PasswordEncoder encoder;

    @Bean
    CommandLineRunner createAdmin(){
        return args -> {
            if(repository.findByUsername("admin").isEmpty()){
                AppUser admin=new AppUser();
                admin.setUsername("admin");
                admin.setPassword(encoder.encode("admin123"));
                admin.setRole("ADMIN");
                repository.save(admin);
                System.out.println("Development admin created");
            }
        };
    }
}