package com.testquack.api.utils;

import java.util.Properties;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

/**
 * Sends the forgot-password email through Gmail SMTP (STARTTLS on 587). It is the only email
 * Dokimion sends.
 *
 * The account and its app password come from the environment, never from the code:
 *   SMTP_USERNAME  the sending Gmail address
 *   SMTP_PASSWORD  its Google app password
 * Both set: email is on. Neither set: email is off, which is the intended setup behind the ALB
 * sign-in (forgot-password is refused there anyway); callers check {@link #isEnabled()} and do
 * nothing. Only one set: also off, with a warning at startup, since that is a mistake.
 * The values are read once, at startup.
 */
@Component
public class SendEmail {

    private static final Logger logger = LoggerFactory.getLogger(SendEmail.class);

    static final String USERNAME_VAR = "SMTP_USERNAME";
    static final String PASSWORD_VAR = "SMTP_PASSWORD";

    private static final String SMTP_HOST = "smtp.gmail.com";
    private static final String SMTP_PORT = "587";

    private final String username;
    private final String password;

    public SendEmail() {
        this(System.getenv(USERNAME_VAR), System.getenv(PASSWORD_VAR));
    }

    SendEmail(String username, String password) {
        this.username = isBlank(username) ? null : username.trim();
        this.password = isBlank(password) ? null : password;
    }

    /** True only when both the account and its password are set. */
    public boolean isEnabled() {
        return username != null && password != null;
    }

    @PostConstruct
    void logStatus() {
        if (isEnabled()) {
            logger.info("Email is on: forgot-password emails are sent from {}", username);
        } else if (username == null && password == null) {
            logger.info("Email is off ({} and {} are not set): forgot-password is unavailable",
                    USERNAME_VAR, PASSWORD_VAR);
        } else {
            logger.warn("Email is off: {} is set but {} is not; set both to send forgot-password emails",
                    username != null ? USERNAME_VAR : PASSWORD_VAR,
                    username != null ? PASSWORD_VAR : USERNAME_VAR);
        }
    }

    /** Sends the temporary-password email. Does nothing when email is off; callers check first. */
    public void send(String emailTo, String passwordCode) {
        if (!isEnabled()) {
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

        String user = username;
        String pass = password;
        Session session = Session.getInstance(properties, new jakarta.mail.Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(user, pass);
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
