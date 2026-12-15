package com.eventhub.report.service.impl;

import com.eventhub.cashier.repo.PayoutRepository;
import com.eventhub.cashier.repo.ReceiptRepository;
import com.eventhub.common.exception.NotFoundException;
import com.eventhub.common.msg.MsgCode;
import com.eventhub.event.entity.Event;
import com.eventhub.event.entity.EventStatus;
import com.eventhub.event.repo.EventRepository;
import com.eventhub.registration.entity.Registration;
import com.eventhub.registration.entity.RegistrationStatus;
import com.eventhub.registration.repo.RegistrationRepository;
import com.eventhub.report.service.ReportService;
import com.eventhub.report.vo.DashboardVO;
import com.eventhub.report.vo.EventReportVO;
import com.eventhub.user.repo.UserRepository;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportServiceImpl implements ReportService {

    private final UserRepository userRepository;
    private final EventRepository eventRepository;
    private final RegistrationRepository registrationRepository;
    private final ReceiptRepository receiptRepository;
    private final PayoutRepository payoutRepository;

    @Override
    public DashboardVO dashboard(Instant from, Instant to) {
        long receipts = receiptRepository.sumAmountBetween(from, to);
        long refunds = payoutRepository.sumRefundBetween(from, to);
        long penalties = payoutRepository.sumPenaltyBetween(from, to);
        long checkedInTotal = registrationRepository.countByStatus(RegistrationStatus.CHECKED_IN);
        long totalRegs = registrationRepository.count();
        long published = eventRepository.findByStatus(EventStatus.PUBLISHED).size()
                + eventRepository.findByStatus(EventStatus.ONGOING).size();

        return DashboardVO.builder()
                .activeUsers(userRepository.countByIsActiveTrue())
                .publishedEvents(published)
                .totalRegistrations(totalRegs)
                .checkedIn(checkedInTotal)
                .receiptTotal(receipts)
                .payoutRefundTotal(refunds)
                .penaltyTotal(penalties)
                .netRevenue(receipts - refunds)
                .build();
    }

    @Override
    public EventReportVO eventReport(Long eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new NotFoundException(MsgCode.MSG_07));
        long confirmed = registrationRepository.countByEventIdAndStatus(eventId, RegistrationStatus.CONFIRMED);
        long checkedIn = registrationRepository.countByEventIdAndStatus(eventId, RegistrationStatus.CHECKED_IN);
        long noShow = registrationRepository.countByEventIdAndStatus(eventId, RegistrationStatus.NO_SHOW);
        long cancelled = registrationRepository.countByEventIdAndStatus(eventId, RegistrationStatus.CANCELLED);
        long waitlisted = registrationRepository.countByEventIdAndStatus(eventId, RegistrationStatus.WAITLISTED);
        long seatsUsed = registrationRepository.countSeatsUsed(eventId);
        long completedPool = checkedIn + noShow;
        Double rate = completedPool == 0 ? null : (checkedIn * 1.0 / completedPool);
        long receiptTotal = receiptRepository.sumAmountByEventId(eventId);
        long refundTotal = payoutRepository.sumRefundByEventId(eventId);
        long penaltyTotal = payoutRepository.sumPenaltyByEventId(eventId);

        return EventReportVO.builder()
                .eventId(eventId)
                .title(event.getTitle())
                .capacity(event.getCapacity())
                .seatsUsed(seatsUsed)
                .confirmed(confirmed)
                .checkedIn(checkedIn)
                .noShow(noShow)
                .cancelled(cancelled)
                .waitlisted(waitlisted)
                .checkInRate(rate)
                .receiptTotal(receiptTotal)
                .refundTotal(refundTotal)
                .penaltyTotal(penaltyTotal)
                .netRevenue(receiptTotal - refundTotal)
                .build();
    }

    @Override
    public byte[] exportEventRegistrationsXlsx(Long eventId) {
        if (!eventRepository.existsById(eventId)) {
            throw new NotFoundException(MsgCode.MSG_07);
        }
        List<Registration> regs = registrationRepository.findByEventId(eventId, PageRequest.of(0, 10_000))
                .getContent();
        try (SXSSFWorkbook wb = new SXSSFWorkbook(100); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("registrations");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("code");
            header.createCell(1).setCellValue("status");
            header.createCell(2).setCellValue("fullName");
            header.createCell(3).setCellValue("email");
            header.createCell(4).setCellValue("phone");
            header.createCell(5).setCellValue("amountDue");
            header.createCell(6).setCellValue("registeredAt");
            int rowIdx = 1;
            for (Registration r : regs) {
                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(r.getCode());
                row.createCell(1).setCellValue(r.getStatus().name());
                row.createCell(2).setCellValue(r.getUser().getFullName());
                row.createCell(3).setCellValue(r.getUser().getEmail());
                row.createCell(4).setCellValue(r.getUser().getPhone());
                row.createCell(5).setCellValue(r.getAmountDue());
                row.createCell(6).setCellValue(r.getRegisteredAt() == null ? "" : r.getRegisteredAt().toString());
            }
            wb.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Export failed", e);
        }
    }

    @Override
    public byte[] exportEventReportXlsx(Long eventId) {
        EventReportVO report = eventReport(eventId);
        try (SXSSFWorkbook wb = new SXSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("report");
            String[][] rows = {
                    {"title", report.getTitle()},
                    {"capacity", String.valueOf(report.getCapacity())},
                    {"seatsUsed", String.valueOf(report.getSeatsUsed())},
                    {"confirmed", String.valueOf(report.getConfirmed())},
                    {"checkedIn", String.valueOf(report.getCheckedIn())},
                    {"noShow", String.valueOf(report.getNoShow())},
                    {"checkInRate", report.getCheckInRate() == null ? "" : String.valueOf(report.getCheckInRate())},
                    {"receiptTotal", String.valueOf(report.getReceiptTotal())},
                    {"refundTotal", String.valueOf(report.getRefundTotal())},
                    {"penaltyTotal", String.valueOf(report.getPenaltyTotal())},
                    {"netRevenue", String.valueOf(report.getNetRevenue())}
            };
            for (int i = 0; i < rows.length; i++) {
                Row row = sheet.createRow(i);
                row.createCell(0).setCellValue(rows[i][0]);
                row.createCell(1).setCellValue(rows[i][1]);
            }
            wb.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Export failed", e);
        }
    }
}
