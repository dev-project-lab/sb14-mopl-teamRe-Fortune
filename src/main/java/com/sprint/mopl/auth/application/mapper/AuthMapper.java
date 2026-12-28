package com.sprint.mopl.auth.application.mapper;

import org.mapstruct.Mapper;

import com.sprint.mopl.auth.application.dto.JwtDto;
import com.sprint.mopl.common.config.GlobalMapperConfig;
import com.sprint.mopl.user.application.dto.UserDto;

@Mapper(config = GlobalMapperConfig.class)
public interface AuthMapper {
    JwtDto toDto(UserDto userDto, String accessToken);
}
