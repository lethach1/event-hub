package com.eventhub.common.code;

import com.eventhub.registration.repo.RegistrationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Clock;

@Component
@RequiredArgsConstructor
public class RegistrationCodeGenerator {

    private final Clock appClock;
    private final RegistrationRepository registrationRepository;

    /**
     * Format: EH + yyMMdd + 6 hex (vd EH251215A1B2C3)
     */
    public String nextCode() {
        var gen = new Inner(appClock);
        String code;
        int attempts = 0;
        do {
            code = gen.newCode();
            attempts++;
            if (attempts > 20) {
                throw new IllegalStateException("Unable to generate unique registration code");
            }
        } while (registrationRepository.existsByCode(code));
        return code;
    }

    public String nextQrToken() {
        var gen = new Inner(appClock);
        String token;
        int attempts = 0;
        do {
            token = gen.newQrToken();
            attempts++;
            if (attempts > 20) {
                throw new IllegalStateException("Unable to generate unique qr token");
            }
        } while (registrationRepository.existsByQrToken(token));
        return token;
    }

    private static final class Inner extends AbstractCodeGenerator {
        private Inner(Clock clock) {
            super(clock);
        }

        private String newCode() {
            return "EH" + today().format(YYMMDD) + randomHex(3);
        }

        private String newQrToken() {
            return randomHex(32).toLowerCase();
        }
    }
}
