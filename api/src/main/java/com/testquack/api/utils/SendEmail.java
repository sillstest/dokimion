package com.testquack.api.utils;

import java.util.Properties;

import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

public class SendEmail {

    public static void send(String emailTo, String passwordCode) {

        // Recipient's email ID needs to be mentioned.
        String username = "dokimionapplication@gmail.com";
        String password = "lloufleltofimtby";

        // Assuming you are sending email from through gmails smtp

        // Get system properties
        Properties properties = new Properties();

	// Setup mail server
        properties.put("mail.smtp.host", "smtp.gmail.com");
        properties.put("mail.smtp.starttls.enable", "true");
        properties.put("mail.smtp.port", "587"); 
	properties.put("mail.smtp.auth", "true");
	properties.put("mail.smtp.socketFactory.port", "true");
        properties.put("mail.smtp.socketFactory.class", "javax.net.ssl.SSLSocketFactory");

        Session session = Session.getInstance(properties,
                        new jakarta.mail.Authenticator() {
                           protected PasswordAuthentication getPasswordAuthentication() {
                              return new PasswordAuthentication(username, password);
                           }
                        });

	System.out.println("After session instantiation"); 

        // Used to debug SMTP issues
        //session.setDebug(true);

	System.out.println("After session setDebug");

        try {
            // Create a default MimeMessage object.
            MimeMessage message = new MimeMessage(session);

	    System.out.println("After MimeMessage constructor");

            // Set From: header field of the header.
            message.setFrom(new InternetAddress(username));

            // Set To: header field of the header.
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(emailTo));

            // Set Subject: header field
            message.setSubject("Dokimion temporary password");

            // Now set the actual message
            message.setText("Someone asked for a temporary Dokimion password for your account.\n\n"
                    + "Temporary password: " + passwordCode + "\n\n"
                    + "It works once, within the next hour. After signing in with it you will be asked "
                    + "to choose a new password.\n\n"
                    + "Your current password still works. If you did not ask for this, ignore this email.");

            System.out.println("sending...");

            // Send message
            Transport.send(message);
            System.out.println("after Transport send");

        } catch (MessagingException mex) {
            mex.printStackTrace();
        } catch (Exception ex) {
            ex.printStackTrace();
	}

    }

}
