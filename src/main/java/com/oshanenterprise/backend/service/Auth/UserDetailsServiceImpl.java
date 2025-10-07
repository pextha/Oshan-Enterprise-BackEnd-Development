package com.oshanenterprise.backend.service.Auth;

import com.oshanenterprise.backend.entity.Auth.User;
import com.oshanenterprise.backend.repository.Auth.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserDetailsServiceImpl implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        log.debug("Loading user details for username: {}", username);
        User user = userRepository.findByEmail(username)
                .orElseThrow(() -> {
                    log.error("User not found with email: {}", username);
                    return new UsernameNotFoundException("User not found with email: " + username);
                });

        List<SimpleGrantedAuthority> authorities = new ArrayList<>();
        user.getUserRoles().forEach(userRole ->
                authorities.add(new SimpleGrantedAuthority("ROLE_" + userRole.getRole().getName()))
        );

        log.info("User found: {} with {} authorities", user.getEmail(), authorities.size());
        return new org.springframework.security.core.userdetails.User(
                user.getEmail(),
                user.getPassword(),
                user.isEnabled(),
                true,
                true,
                !user.getStatus().equals("BLOCK"),
                authorities
        );
    }
}