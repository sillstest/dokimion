package com.testquack.api.utils;

import java.util.Properties;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

/**
 * Sends the forgot-password email through Gmail SMTP (STARTTLS on 587).
 *
 * The account and its app password come from the environment, never from the code:
 *   SMTP_USERNAME  the sending Gmail address
 *   SMTP_PASSWORD  its Google app password
 * In the cluster both come from the workload's Secrets Manager secret. If either is
 * missing the email is not sent and an error is logged; nothing else changes.
 */
public class SendEmail {

    private static final Logger logger = LoggerFactory.getLogger(SendEmail.class);

    private static final String SMTP_HOST = "smtp.gmail.com";
    private static final String SMTP_PORT = "587";

    public static void send(String emailTo, String passwordCode) {
        String username = System.getenv("SMTP_USERNAME");
        String password = System.getenv("SMTP_PASSWORD");
        if (isBlank(username) || isBlank(password)) {
            logger.error("Forgot-password email not sent: SMTP_USERNAME or SMTP_PASSWORD is not set");
            return;
        }

        Properties properties = new Properties();
        properties.put("mail.smtp.host", SMTP_HOST);
        properties.put("mail.smtp.port", SMTP_PORT);
        properties.put("mail.smtp.auth", "true");
        properties.put("mail.smtp.starttls.enable", "true");
        properties.put("mail.smtp.starttls.required", "true");
        properties.put("mail.smtp.ssl.checkserveridentity", "true");
        properties.put("mail.smtp.connectiontimeout", "10000");
        properties.put("mail.smtp.timeout", "10000");
        properties.put("mail.smtp.writetimeout", "10000");

        Session session = Session.getInstance(properties, new jakarta.mail.Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(username, password);
            }
        });

        try {
            MimeMessage message = new MimeMessage(session);
            message.setFrom(new InternetAddress(username));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(emailTo));
            message.setSubject("Dokimion temporary password");
            message.setText("Someone asked for a temporary Dokimion password for your account.\n\n"
                    + "Temporary password: " + passwordCode + "\n\n"
                    + "It works once, within the next hour. After signing in with it you will be asked "
                    + "to choose a new password.\n\n"
                    + "Your current password still works. If you did not ask for this, ignore this email.");
            Transport.send(message);
            logger.info("Forgot-password email sent");
        } catch (MessagingException e) {
            // The message only, not the stack: it can carry the SMTP server's reply but never the password.
            logger.error("Forgot-password email failed: {}", e.getMessage());
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
