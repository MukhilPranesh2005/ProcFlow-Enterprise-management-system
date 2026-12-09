package com.enterprise.procurement.auth;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AccountRegistrationService {

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;

    public AccountRegistrationService(AppUserRepository appUserRepository, PasswordEncoder passwordEncoder) {
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void register(RegistrationForm form) {
        String email = form.getEmail().trim().toLowerCase(Locale.ROOT);
        String username = form.getUsername().trim();

        if (appUserRepository.existsByEmailIgnoreCase(email) || appUserRepository.existsByUsernameIgnoreCase(email)) {
            throw new AccountAlreadyExistsException("email", "An account with this email already exists.");
        }
        if (appUserRepository.existsByUsernameIgnoreCase(username) || appUserRepository.existsByEmailIgnoreCase(username)) {
            throw new AccountAlreadyExistsException("username", "This username is already in use.");
        }

        appUserRepository.save(new AppUser(email, username, passwordEncoder.encode(form.getPassword())));
    }
}
