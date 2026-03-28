package com.rgitconnect.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${app.mail.from}")
    private String fromEmail;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendConfirmationEmail(String to, String username, String token) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromEmail);
        message.setTo(to);
        message.setSubject("Confirm your RGIT Connect account");
        
        String confirmationUrl = "http://localhost:8080/api/auth/confirm?token=" + token;
        
        message.setText(
            "Hello " + username + ",\n\n" +
            "Thank you for registering with RGIT Connect!\n\n" +
            "Please click the link below to confirm your account:\n" +
            confirmationUrl + "\n\n" +
            "This link will expire in 24 hours.\n\n" +
            "If you didn't create this account, please ignore this email.\n\n" +
            "Best regards,\n" +
            "RGIT Connect Team"
        );
        
        try {
            mailSender.send(message);
            System.out.println("Email sent successfully to: " + to);
        } catch (Exception e) {
            // Log error but don't fail registration
            System.err.println("Failed to send email to " + to + ": " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void sendPasswordResetCode(String to, String username, String code) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromEmail);
        message.setTo(to);
        message.setSubject("Your RGIT Connect password reset code");
        message.setText(
            "Hello " + username + ",\n\n" +
            "Use the 8-digit code below to reset your RGIT Connect password:\n\n" +
            code + "\n\n" +
            "This code will expire in 15 minutes.\n\n" +
            "If you did not request a password reset, you can ignore this email.\n\n" +
            "Best regards,\n" +
            "RGIT Connect Team"
        );

        try {
            mailSender.send(message);
            System.out.println("Password reset email sent successfully to: " + to);
        } catch (Exception e) {
            System.err.println("Failed to send password reset email to " + to + ": " + e.getMessage());
            e.printStackTrace();
        }
    }
}

