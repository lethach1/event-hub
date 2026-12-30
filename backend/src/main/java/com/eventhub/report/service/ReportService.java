package com.eventhub.report.service;

import com.eventhub.registration.entity.RegistrationStatus;
import com.eventhub.report.vo.DashboardVO;
import com.eventhub.report.vo.EventReportVO;

import java.time.Instant;

public interface ReportService {

    DashboardVO dashboard(Instant from, Instant to);

    EventReportVO eventReport(Long eventId);

    byte[] exportEventRegistrationsXlsx(Long eventId, RegistrationStatus status, String q);

    byte[] exportEventReportXlsx(Long eventId);
}
