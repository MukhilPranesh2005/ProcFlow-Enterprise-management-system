package com.enterprise.procurement.auth;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class ProcflowUserDetailsService implements UserDetailsService {

    private final AppUserRepository appUserRepository;

    public ProcflowUserDetailsService(AppUserRepository appUserRepository) {
        this.appUserRepository = appUserRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String identity) throws UsernameNotFoundException {
        if (identity == null || identity.isBlank()) {
            throw new UsernameNotFoundException("No account found for the supplied identity.");
        }
        String normalizedIdentity = identity.trim().toLowerCase(Locale.ROOT);
        AppUser appUser = appUserRepository
                .findByEmailIgnoreCaseOrUsernameIgnoreCase(normalizedIdentity, normalizedIdentity)
                .orElseThrow(() -> new UsernameNotFoundException("No account found for the supplied identity."));

        return User.withUsername(appUser.getEmail())
                .password(appUser.getPasswordHash())
                .roles("USER")
                .build();
    }
}
