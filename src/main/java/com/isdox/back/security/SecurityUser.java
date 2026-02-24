package com.isdox.back.security;

import com.isdox.back.domain.User;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;

import java.util.Collection;

@Getter
public class SecurityUser extends org.springframework.security.core.userdetails.User {

    private final User user;

    public SecurityUser(User user, Collection<? extends GrantedAuthority> authorities) {
        super(user.getEmail(), user.getPasswordHash(), authorities);
        this.user = user;
    }
}
