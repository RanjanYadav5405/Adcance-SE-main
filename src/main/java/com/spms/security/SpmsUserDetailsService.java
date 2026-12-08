package com.spms.security;

import com.spms.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Loads users for Spring Security's authentication provider. */
@Service
public class SpmsUserDetailsService implements UserDetailsService {

    private final UserRepository users;

    public SpmsUserDetailsService(UserRepository users) {
        this.users = users;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) {
        return users.findByEmail(email == null ? "" : email.trim().toLowerCase())
                .map(SpmsUserDetails::new)
                // Generic message: the response must not reveal whether the e-mail is registered.
                .orElseThrow(() -> new UsernameNotFoundException("Bad credentials"));
    }
}
