package com.eventhub.feedback.service;

import com.eventhub.feedback.dto.FeedbackCreateDTO;
import com.eventhub.feedback.vo.FeedbackVO;

public interface FeedbackService {

    FeedbackVO submit(String registrationCode, FeedbackCreateDTO dto);
}
