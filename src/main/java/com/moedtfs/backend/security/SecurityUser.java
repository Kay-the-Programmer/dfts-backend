package com.moedtfs.backend.security;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.User;

import java.util.Collection;

public class SecurityUser extends User {
    private final String id;
    private final String officeId;

    public SecurityUser(String username, String password, Collection<? extends GrantedAuthority> authorities, String id, String officeId) {
        super(username, password, authorities);
        this.id = id;
        this.officeId = officeId;
    }

    public String getId() {
        return id;
    }

    public String getOfficeId() {
        return officeId;
    }
}
