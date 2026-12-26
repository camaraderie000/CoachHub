package com.coachhub.user.mail;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Profile;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@Profile("local")
@RequestMapping("/dev/mailbox")
public class DevMailboxController {

    private final MockEmailSender mockEmailSender;

    public DevMailboxController(MockEmailSender mockEmailSender) {
        this.mockEmailSender = mockEmailSender;
    }

    @GetMapping
    public ResponseEntity<Map<String, String>> getMessage(
            @RequestParam String email,
            HttpServletRequest request
    ) {
        String address = request.getRemoteAddr();

        if (!"127.0.0.1".equals(address)
                && !"0:0:0:0:0:0:0:1".equals(address)
                && !"::1".equals(address)) {
            return ResponseEntity.notFound().build();
        }

        return mockEmailSender.getVerificationCode(email)
                .map(code -> ResponseEntity.ok()
                        .cacheControl(CacheControl.noStore())
                        .body(Map.of(
                                "email", email,
                                "code", code
                        )))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}