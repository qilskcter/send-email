package com.example.sendemail.util;

import java.util.Properties;
import jakarta.mail.*;
import jakarta.mail.internet.*;

public class MailUtilGmail {

    public static void sendMail(String to, String from,
                                String subject, String body, boolean bodyIsHTML)
            throws MessagingException {

        // 1 - get a mail session
        Properties props = new Properties();
        props.setProperty("mail.transport.protocol", "smtps");
        props.setProperty("mail.smtps.host", "smtp.gmail.com");
        props.setProperty("mail.smtps.port", "465");
        props.setProperty("mail.smtps.auth", "true");
        props.setProperty("mail.smtps.quitwait", "false");
        props.setProperty("mail.smtps.connectiontimeout", "10000");
        props.setProperty("mail.smtps.timeout", "10000");
        Session session = Session.getInstance(props);
        session.setDebug(true);

        // 2 - create a message
        MimeMessage message = new MimeMessage(session);
        message.setSubject(subject, "UTF-8");
        if (bodyIsHTML) {
            message.setContent(body, "text/html; charset=UTF-8");
        } else {
            message.setText(body, "UTF-8");
        }

        // 3 - address the message
        Address fromAddress = new InternetAddress(from);
        Address toAddress = new InternetAddress(to);
        message.setFrom(fromAddress);
        message.setRecipient(Message.RecipientType.TO, toAddress);

        // 4 - send the message
        String username = System.getenv("MAIL_USERNAME");
        String password = System.getenv("MAIL_PASSWORD");
        if (username == null || username.isBlank()) {
            username = "johnsmith@gmail.com";
        }
        if (password == null || password.isBlank()) {
            password = "sesame";
        }

        try (Transport transport = session.getTransport()) {
            transport.connect(username, password);
            transport.sendMessage(message, message.getAllRecipients());
        }
    }
}
