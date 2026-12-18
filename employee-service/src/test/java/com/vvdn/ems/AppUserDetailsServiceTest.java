package com.vvdn.ems;

import com.vvdn.ems.model.AppUser;
import com.vvdn.ems.repository.AppUserRepository;
import com.vvdn.ems.security.AppUserDetailsService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppUserDetailsServiceTest {
    @Mock AppUserRepository users;
    @InjectMocks AppUserDetailsService service;

    @Test void loadUserByUsername_returnsUserAndRole() {
        when(users.findByUsername("asha")).thenReturn(Optional.of(new AppUser(1L, "asha", "encoded", "ADMIN")));
        var details = service.loadUserByUsername("asha");
        assertThat(details.getUsername()).isEqualTo("asha");
        assertThat(details.getPassword()).isEqualTo("encoded");
        assertThat(details.getAuthorities()).extracting("authority").containsExactly("ROLE_ADMIN");
    }

    @Test void loadUserByUsername_throwsWhenMissing() {
        when(users.findByUsername("missing")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.loadUserByUsername("missing")).isInstanceOf(UsernameNotFoundException.class);
    }
}
