package com.intern.memo.security;

import lombok.Getter;
import org.springframework.security.core.userdetails.UserDetails;
import java.util.Collection;
import org.springframework.security.core.GrantedAuthority;

public class SecurityUser implements UserDetails {
    @Getter
    private final Long userNo;
    @Getter
    private final Long officeNo;
    private final String username;

    public SecurityUser(Long userNo, Long officeNo, String username) {
        this.userNo = userNo;
        this.officeNo = officeNo;
        this.username = username;
    }

    @Override public Collection<? extends GrantedAuthority> getAuthorities() { return java.util.List.of(); }
    @Override public String getPassword() { return ""; }
    @Override public String getUsername() { return username; }
    @Override public boolean isAccountNonExpired() { return true; }
    @Override public boolean isAccountNonLocked() { return true; }
    @Override public boolean isCredentialsNonExpired() { return true; }
    @Override public boolean isEnabled() { return true; }
}