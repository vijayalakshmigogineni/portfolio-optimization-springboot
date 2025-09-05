package com.portfolio_optimizer_backend.portfolioOptimizer.controller;

import com.portfolio_optimizer_backend.portfolioOptimizer.dto.AuthResponse;
import com.portfolio_optimizer_backend.portfolioOptimizer.dto.LoginRequest;
import com.portfolio_optimizer_backend.portfolioOptimizer.dto.RegisterRequest;
import com.portfolio_optimizer_backend.portfolioOptimizer.entity.User;
import com.portfolio_optimizer_backend.portfolioOptimizer.repository.UserRepository;
import com.portfolio_optimizer_backend.portfolioOptimizer.security.JwtUtil;
import com.portfolio_optimizer_backend.portfolioOptimizer.service.OtpService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired private UserRepository userRepo;
    @Autowired private OtpService otpService;
    @Autowired private JwtUtil jwtUtil;
    @Autowired private PasswordEncoder encoder;

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody RegisterRequest req, BindingResult result) {
        if (result.hasErrors()) {
            return ResponseEntity.badRequest().body("Invalid input: " + result.getFieldError().getDefaultMessage());
        }
        if (userRepo.findByUsername(req.getUsername()).isPresent()) {
            return ResponseEntity.badRequest().body("Username already exists");
        }
        if (userRepo.findByEmail(req.getEmail()).isPresent()) {
            return ResponseEntity.badRequest().body("Email already registered");
        }

        String otp = otpService.generateOtp();

        User user = new User();
        user.setUsername(req.getUsername());
        user.setDob(req.getDob());
        user.setPhone(req.getPhone());
        user.setEmail(req.getEmail());
        user.setPassword(encoder.encode(req.getPassword()));
        user.setOtp(otp);
        user.setOtpGeneratedAt(LocalDateTime.now());
        user.setOtpExpired(false);
        user.setVerified(false);

        userRepo.save(user);
        System.out.println("Generated OTP: " + otp);

      otpService.sendOtpEmail(req.getEmail(), otp);

        return ResponseEntity.ok(Map.of(
                "message", "OTP generated",
                "email", req.getEmail()
        ));

    }

    @PostMapping("/verify")
    public ResponseEntity<?> verifyOtp(@RequestBody Map<String, String> payload) {
        String email = payload.get("email");
        String otp = payload.get("otp");

        Optional<User> userOpt = userRepo.findByEmail(email);
        if (userOpt.isPresent()) {
            User user = userOpt.get();

            if (user.isVerified()) {
                return ResponseEntity.badRequest().body("User already verified");
            }

            if (user.getOtpGeneratedAt().plusMinutes(5).isBefore(LocalDateTime.now())) {
                user.setOtpExpired(true);
                userRepo.save(user);
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("OTP expired. Please request a new one.");
            }

            if (user.getOtp().equalsIgnoreCase(otp)) {
                user.setVerified(true);
                user.setOtpExpired(false);
                userRepo.save(user);
                return ResponseEntity.ok("User verified");
            }
        }

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid OTP");
    }

    @PostMapping("/resend-otp")
    public ResponseEntity<?> resendOtp(@RequestBody Map<String, String> payload) {
        String email = payload.get("email");

        Optional<User> userOpt = userRepo.findByEmail(email);
        if (userOpt.isPresent()) {
            User user = userOpt.get();

            if (user.isVerified()) {
                return ResponseEntity.badRequest().body("User already verified");
            }

            String newOtp = otpService.generateOtp();
            user.setOtp(newOtp);
            user.setOtpGeneratedAt(LocalDateTime.now());
            user.setOtpExpired(false);
            userRepo.save(user);

            otpService.sendOtpEmail(email, newOtp);
            return ResponseEntity.ok("New OTP sent to email");
        }

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found");
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest req) {
        User user = userRepo.findByUsername(req.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (!encoder.matches(req.getPassword(), user.getPassword())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid password");
        }

        if (!user.isVerified()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("User not verified");
        }

        String token = jwtUtil.generateToken(user.getUsername());
        return ResponseEntity.ok(new AuthResponse(token));
    }
}
