package com.moedtfs.backend.service;

import com.moedtfs.backend.dto.CreateUserDto;
import com.moedtfs.backend.entity.Role;
import com.moedtfs.backend.entity.User;
import com.moedtfs.backend.repository.RoleRepository;
import com.moedtfs.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService implements UserDetailsService {
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = getUserByEmail(username);
        if (user == null) throw new UsernameNotFoundException("User not found");
        
        List<org.springframework.security.core.GrantedAuthority> authorities = new ArrayList<>();
        if (user.getRoles() != null) {
            user.getRoles().forEach(role -> {
                authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_" + role.getId()));
                if (role.getPermissions() != null) {
                    role.getPermissions().forEach(permission -> {
                        authorities.add(new org.springframework.security.core.authority.SimpleGrantedAuthority(permission.getPermission()));
                    });
                }
            });
        }
        
        return new com.moedtfs.backend.security.SecurityUser(user.getEmail(), user.getPassword(), authorities, user.getId(), user.getOfficeId());
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public User getUserById(String id) {
        return userRepository.findById(id).orElse(null);
    }

    public User getUserByEmail(String email) {
        return userRepository.findByEmail(email).orElse(null);
    }

    public User createUser(CreateUserDto dto) {
        User user = new User();
        user.setName(dto.getName());
        user.setEmail(dto.getEmail());
        user.setOfficeId(dto.getOfficeId());
        user.setAvatarUrl(dto.getAvatarUrl());

        if (dto.getPassword() != null) {
            user.setPassword(passwordEncoder.encode(dto.getPassword()));
        }

        if (dto.getRoleIds() != null && !dto.getRoleIds().isEmpty()) {
            user.setRoles(new java.util.HashSet<>(roleRepository.findAllById(dto.getRoleIds())));
        }

        User saved = userRepository.save(user);

        org.springframework.security.core.Authentication auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (auth != null) {
            auditLogService.log("USER_CREATED", auth, "User: " + user.getName() + " (" + user.getEmail() + ")");
        }

        return saved;
    }

    public User updateUser(String id, CreateUserDto dto) {
        User user = getUserById(id);
        if (user == null) return null;

        user.setName(dto.getName());
        user.setEmail(dto.getEmail());
        user.setOfficeId(dto.getOfficeId());
        if (dto.getAvatarUrl() != null) {
            user.setAvatarUrl(dto.getAvatarUrl());
        }

        if (dto.getPassword() != null && !dto.getPassword().isEmpty()) {
            user.setPassword(passwordEncoder.encode(dto.getPassword()));
        }

        if (dto.getRoleIds() != null) {
            user.setRoles(new java.util.HashSet<>(roleRepository.findAllById(dto.getRoleIds())));
        }
        
        User saved = userRepository.save(user);
        
        org.springframework.security.core.Authentication auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (auth != null) {
            auditLogService.log("USER_UPDATED", auth, "User: " + user.getName() + " (" + user.getEmail() + ")");
        }
        
        return saved;
    }

    public void deleteUser(String id) {
        User user = getUserById(id);
        if (user != null) {
            userRepository.deleteById(id);
            org.springframework.security.core.Authentication auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
            if (auth != null) {
                auditLogService.log("USER_DELETED", auth, "User: " + user.getName() + " (" + user.getEmail() + ")");
            }
        }
    }
}
