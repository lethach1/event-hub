package com.eventhub.registration.mapper;

import com.eventhub.registration.entity.Registration;
import com.eventhub.registration.entity.RegistrationStatus;
import com.eventhub.registration.vo.RegistrationDetailVO;
import com.eventhub.registration.vo.RegistrationListVO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface RegistrationMapper {

    @Mapping(target = "eventId", source = "event.id")
    @Mapping(target = "eventTitle", source = "event.title")
    @Mapping(target = "eventStartAt", source = "event.startAt")
    RegistrationListVO toListVO(Registration registration);

    @Mapping(target = "eventId", source = "event.id")
    @Mapping(target = "eventTitle", source = "event.title")
    @Mapping(target = "eventStartAt", source = "event.startAt")
    @Mapping(target = "eventEndAt", source = "event.endAt")
    @Mapping(target = "eventLocation", source = "event.location")
    @Mapping(target = "ticketPrice", source = "event.ticketPrice")
    @Mapping(target = "qrToken", expression = "java(exposeQr(registration) ? registration.getQrToken() : null)")
    RegistrationDetailVO toDetailVO(Registration registration);

    default boolean exposeQr(Registration registration) {
        return registration.getStatus() == RegistrationStatus.CONFIRMED
                || registration.getStatus() == RegistrationStatus.CHECKED_IN;
    }
}
