package com.eventhub.event.vo;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class HomeVO {

    private List<EventListVO> upcoming;
    /** Còn ít chỗ nhất. */
    private List<EventListVO> fewSeats;
}
