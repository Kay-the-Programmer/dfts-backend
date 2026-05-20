package com.moedtfs.backend.mapper;

import com.moedtfs.backend.dto.UserDto;
import com.moedtfs.backend.entity.Role;
import com.moedtfs.backend.entity.User;

import java.util.stream.Collectors;

public class UserMapper {

    public static UserDto toDto(User user) {
        if (user == null) {
            return null;
        }
        
        return UserDto.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .officeId(user.getOfficeId())
                .avatarUrl(user.getAvatarUrl())
                .roleIds(user.getRoles() != null 
                        ? user.getRoles().stream().map(Role::getId).collect(Collectors.toList()) 
                        : null)
                .build();
    }
}
