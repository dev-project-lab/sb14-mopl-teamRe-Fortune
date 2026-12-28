package com.sprint.mopl.user.application.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.sprint.mopl.common.config.GlobalMapperConfig;
import com.sprint.mopl.common.dto.UserSummary;
import com.sprint.mopl.user.application.dto.UserDto;
import com.sprint.mopl.user.domain.User;

@Mapper(config = GlobalMapperConfig.class)
public interface UserMapper {

    @Mapping(source = "imageUrl", target = "profileImageUrl")
    UserDto toDto(User user, String imageUrl);

    @Mapping(source = "imageUrl", target = "profileImageUrl")
    @Mapping(source = "user.id", target = "userId")
    UserSummary toSummary(User user, String imageUrl);

}
