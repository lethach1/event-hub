package com.eventhub.event.mapper;

import com.eventhub.event.dto.EventCreateDTO;
import com.eventhub.event.dto.EventUpdateDTO;
import com.eventhub.event.entity.Event;
import com.eventhub.event.vo.EventDetailVO;
import com.eventhub.event.vo.EventListVO;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = "spring")
public interface EventMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "category", ignore = true)
    @Mapping(target = "coverImage", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "unlisted", ignore = true)
    @Mapping(target = "cancelReason", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    Event toEntity(EventCreateDTO dto);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "category", ignore = true)
    @Mapping(target = "coverImage", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "unlisted", ignore = true)
    @Mapping(target = "cancelReason", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    void updateEntity(EventUpdateDTO dto, @MappingTarget Event entity);

    @Mapping(target = "categoryId", source = "event.category.id")
    @Mapping(target = "categoryName", source = "event.category.name")
    @Mapping(target = "seatsUsed", source = "seatsUsed")
    @Mapping(target = "seatsLeft", expression = "java(Math.max(0, event.getCapacity() - seatsUsed))")
    EventListVO toListVO(Event event, long seatsUsed);

    @Mapping(target = "categoryId", source = "event.category.id")
    @Mapping(target = "categoryName", source = "event.category.name")
    @Mapping(target = "seatsUsed", source = "seatsUsed")
    @Mapping(target = "seatsLeft", expression = "java(Math.max(0, event.getCapacity() - seatsUsed))")
    @Mapping(target = "hasRegistrations", ignore = true)
    @Mapping(target = "registrationOpen", ignore = true)
    @Mapping(target = "myRegistrationCode", ignore = true)
    @Mapping(target = "myRegistrationStatus", ignore = true)
    @Mapping(target = "averageRating", ignore = true)
    @Mapping(target = "reviewCount", ignore = true)
    EventDetailVO toDetailVO(Event event, long seatsUsed);

    /** UC-18: sao chép thông tin và thiết lập, để trống toàn bộ thời gian. */
    @Mapping(target = "startAt", ignore = true)
    @Mapping(target = "endAt", ignore = true)
    @Mapping(target = "registerOpenAt", ignore = true)
    @Mapping(target = "registerCloseAt", ignore = true)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "unlisted", ignore = true)
    @Mapping(target = "cancelReason", ignore = true)
    @Mapping(target = "coverImage", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    Event cloneEntity(Event source);
}
