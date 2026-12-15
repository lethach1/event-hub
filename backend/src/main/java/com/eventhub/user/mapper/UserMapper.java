package com.eventhub.user.mapper;

import com.eventhub.user.entity.User;
import com.eventhub.user.vo.UserProfileVO;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface UserMapper {

    UserProfileVO toProfileVO(User user);
}
