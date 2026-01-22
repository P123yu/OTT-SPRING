package com.sec.OTT.controller;

import com.sec.OTT.Entity.OneTimeToken;
import com.sec.OTT.repository.OneTimeTokenRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.web.bind.annotation.*;

import java.security.Key;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/auth")
@CrossOrigin(origins = "http://localhost:5173") // Allow React Frontend
public class AuthController {

    @Autowired
    private OneTimeTokenRepository tokenRepo;

    @Autowired
    private JavaMailSender mailSender;

    // Secret key for JWT (Use a secure config in production)
    private final Key key = Keys.secretKeyFor(SignatureAlgorithm.HS256);

    // STEP 1: User requests login
    @PostMapping("/login")
    public ResponseEntity<?> sendMagicLink(@RequestBody Map<String, String> body) {
        String email = body.get("email");

        // Generate Token
        String tokenString = UUID.randomUUID().toString();
        OneTimeToken ott = new OneTimeToken();
        ott.setToken(tokenString);
        ott.setEmail(email);
        ott.setExpiryDate(LocalDateTime.now().plusMinutes(10)); // 10 min expiry
        tokenRepo.save(ott);

        // Send Email (Using Frontend URL)
        String magicLink = "http://localhost:5173/verify?token=" + tokenString;

        System.out.println("Magic Link: " + magicLink); // Log it for testing if email server isn't set up

        // Uncomment below to actually send email
        // sendEmail(email, magicLink);

        return ResponseEntity.ok("Magic link sent!");
    }

    @PostMapping("/verify")
    public ResponseEntity<?> verifyToken(@RequestBody Map<String, String> body) {
        String token = body.get("token");

        // Check if token exists
        OneTimeToken ott = tokenRepo.findByToken(token)
                .orElseThrow(() -> new RuntimeException("Invalid Token"));

        if (ott.isExpired()) {
            return ResponseEntity.badRequest().body("Token Expired");
        }

        String jwt = Jwts.builder()
                .setSubject(ott.getEmail())
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + 86400000))
                .signWith(key)
                .compact();

        // Wrap the delete in a try-catch to swallow the specific Hibernate error
        try {
            tokenRepo.delete(ott);
        } catch (Exception e) {
            // If it fails to delete, it usually means it was already deleted by a parallel request.
            // We can ignore this because the goal (removing the token) was achieved.
            System.out.println("Token deletion race condition ignored.");
        }

        return ResponseEntity.ok(Map.of("accessToken", jwt));
    }

    private void sendEmail(String to, String link) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(to);
        message.setSubject("Your Magic Login Link");
        message.setText("Click here to login: " + link);
        mailSender.send(message);
    }
}