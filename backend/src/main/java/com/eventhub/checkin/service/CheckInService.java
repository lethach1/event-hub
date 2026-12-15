package com.eventhub.checkin.service;

import com.eventhub.checkin.dto.ScanRequestDTO;
import com.eventhub.checkin.vo.CheckInEventVO;
import com.eventhub.checkin.vo.CheckInStatsVO;
import com.eventhub.checkin.vo.ScanResultVO;

import java.util.List;

public interface CheckInService {

    List<CheckInEventVO> listCheckInEvents();

    ScanResultVO scan(Long eventId, ScanRequestDTO dto);

    CheckInStatsVO stats(Long eventId);
}
