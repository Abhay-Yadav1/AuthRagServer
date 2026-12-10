package com.example.ragauthserver.service;



import com.example.ragauthserver.mapper.UserMapper;
import com.example.ragauthserver.model.AuthUserPrincipal;
import com.example.ragauthserver.model.UserAccount;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserMapper userMapper;

    public CustomUserDetailsService(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        UserAccount user = userMapper.findByEmail(email.trim().toLowerCase());
        if (user == null) {
            throw new UsernameNotFoundException("No user found for email: " + email);
        }

        List<SimpleGrantedAuthority> authorities = userMapper.findRolesByUserId(user.getId())
                .stream()
                .map(SimpleGrantedAuthority::new)
                .toList();

        return new AuthUserPrincipal(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getPasswordHash(),
                user.isEnabled(),
                authorities
        );
    }
}
