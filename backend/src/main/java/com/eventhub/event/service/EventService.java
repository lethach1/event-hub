package com.eventhub.event.service;

import com.eventhub.common.api.PageResponse;
import com.eventhub.event.dto.EventCancelDTO;
import com.eventhub.event.dto.EventCreateDTO;
import com.eventhub.event.dto.EventQueryDTO;
import com.eventhub.event.dto.EventUpdateDTO;
import com.eventhub.event.vo.EventCancelSummaryVO;
import com.eventhub.event.vo.EventDetailVO;
import com.eventhub.feedback.vo.ReviewVO;
import com.eventhub.event.vo.EventListVO;
import com.eventhub.event.vo.HomeVO;
import org.springframework.web.multipart.MultipartFile;

public interface EventService {

    HomeVO home();

    PageResponse<EventListVO> listPublic(EventQueryDTO query);

    EventDetailVO getPublicDetail(Long id);

    PageResponse<EventListVO> listAdmin(EventQueryDTO query);

    EventDetailVO getAdminDetail(Long id);

    EventDetailVO create(EventCreateDTO dto);

    EventDetailVO update(Long id, EventUpdateDTO dto);

    EventDetailVO publish(Long id);

    EventDetailVO hide(Long id);

    EventCancelSummaryVO cancelSummary(Long id);

    EventCancelResult cancel(Long id, EventCancelDTO dto);

    PageResponse<ReviewVO> reviews(Long id, int page, int size);

    EventDetailVO cloneEvent(Long id);

    void delete(Long id);

    EventDetailVO uploadCover(Long id, MultipartFile file);
}
