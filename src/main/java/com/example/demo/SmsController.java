package com.example.demo;

import org.springframework.web.bind.annotation.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

@RestController
@RequestMapping("/api/sms")
@CrossOrigin(origins = "*")
public class SmsController {

    private final Queue<Map<String, String>> messageQueue = new ConcurrentLinkedQueue<>();
    private final Map<String, String> otpStore = new ConcurrentHashMap<>();

    // 1. Android ऐप इस API को कॉल करके OTP भेजेगा
    @PostMapping("/send-otp")
    public Map<String, String> sendOtp(@RequestBody Map<String, String> payload) {
        String phone = payload.getOrDefault("phone", "").trim();
        String otp = String.valueOf(new Random().nextInt(9000) + 1000); // 4-digit OTP

        otpStore.put(phone, otp);
        messageQueue.add(Map.of("phone", phone, "message", "Your OTP is: " + otp));

        System.out.println("Generated OTP for [" + phone + "] is: [" + otp + "]");
        return Map.of("status", "QUEUED", "message", "OTP sent successfully");
    }

    // 2. OTP वेरिफाई करने के लिए API
    @PostMapping("/verify-otp")
    public Map<String, Object> verifyOtp(@RequestBody Map<String, String> payload) {
        String phone = payload.getOrDefault("phone", "").trim();
        String userOtp = payload.getOrDefault("otp", "").trim();
        String savedOtp = otpStore.get(phone);

        System.out.println("Verify check -> Phone: [" + phone + "], Saved: [" + savedOtp + "], Received: [" + userOtp + "]");

        boolean isValid = userOtp.equals(savedOtp);
        if (isValid) {
            otpStore.remove(phone);
        }
        return Map.of("verified", isValid);
    }

    // 3. SIM Gateway ऐप के लिए पेंडिंग SMS चेक करने का API
    @GetMapping("/pending")
    public Map<String, String> getPendingSms() {
        Map<String, String> nextSms = messageQueue.poll();
        return nextSms != null ? nextSms : Map.of();
    }
}
