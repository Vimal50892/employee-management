package com.vvdn.ems.security;

import com.vvdn.ems.model.AppUser;
import com.vvdn.ems.repository.AppUserRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class AppUserDetailsService implements UserDetailsService {
    private final AppUserRepository repository;

    public AppUserDetailsService(AppUserRepository repository){
        this.repository=repository;
    }

    @Override
    public UserDetails loadUserByUsername(String username){
        AppUser u=repository.findByUsername(username).orElseThrow(
                () -> new UsernameNotFoundException(username)
        );
        return User.withUsername(u.getUsername())
                .password(u.getPassword())
                .roles(u.getRole())
                .build();
    }
}
