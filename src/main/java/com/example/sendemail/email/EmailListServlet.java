package com.example.sendemail.email;

import java.io.*;
import jakarta.mail.MessagingException;
import jakarta.servlet.*;
import jakarta.servlet.http.*;

import com.example.sendemail.business.User;
import com.example.sendemail.data.UserDB;
import com.example.sendemail.util.*;

public class EmailListServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request,
                          HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");

        // get current action
        String action = request.getParameter("action");
        if (action == null) {
            action = "join";  // default action
        }

        // perform action and set URL to appropriate page
        String url = "/index.jsp";
        if (action.equals("join")) {
            url = "/index.jsp";    // the "join" page
        } else if (action.equals("add")) {
            // get parameters from the request
            String firstName = request.getParameter("firstName");
            String lastName = request.getParameter("lastName");
            String email = request.getParameter("email");

            firstName = (firstName != null) ? firstName.trim() : "";
            lastName = (lastName != null) ? lastName.trim() : "";
            email = (email != null) ? email.trim() : "";

            // store data in User object
            User user = new User(email, firstName, lastName);
            request.setAttribute("user", user);

            String message;
            if (firstName.isEmpty() || lastName.isEmpty() || email.isEmpty()) {
                message = "Please fill out all three text boxes.";
                request.setAttribute("message", message);
                url = "/index.jsp";
            } else {
                try {
                    if (UserDB.emailExists(email)) {
                        message = "This email address already exists. Please enter another email address.";
                        request.setAttribute("message", message);
                        url = "/index.jsp";
                    } else {
                        UserDB.insert(user);

                        // send email to user
                        String to = email;
                        String googleScriptUrl = System.getenv("GOOGLE_SCRIPT_URL");
                        String resendApiKey = System.getenv("RESEND_API_KEY");
                        String resendSender = System.getenv("RESEND_SENDER_EMAIL");
                        String mailUser = System.getenv("MAIL_USERNAME");
                        String mailPassword = System.getenv("MAIL_PASSWORD");

                        boolean useGoogleScript = googleScriptUrl != null && !googleScriptUrl.isBlank();
                        boolean useResend = !useGoogleScript && resendApiKey != null && !resendApiKey.isBlank();
                        boolean useGmail = !useGoogleScript && !useResend
                                && mailUser != null && !mailUser.isBlank()
                                && mailPassword != null && !mailPassword.isBlank();

                        String from;
                        if (useGoogleScript) {
                            from = "email_list@murach.com";
                        } else if (useResend) {
                            from = (resendSender != null && !resendSender.isBlank())
                                    ? resendSender.trim()
                                    : "onboarding@resend.dev";
                        } else if (useGmail) {
                            from = mailUser.trim();
                        } else {
                            from = "email_list@murach.com";
                        }

                        String subject = "Welcome to our email list";
                        String body = "Dear " + firstName + ",\n\n"
                                + "Thanks for joining our email list. "
                                + "We'll make sure to send "
                                + "you announcements about new products "
                                + "and promotions.\n"
                                + "Have a great day and thanks again!\n\n"
                                + "Kelly Slivkoff\n"
                                + "Mike Murach & Associates";
                        boolean isBodyHTML = false;
                        try {
                            if (useGoogleScript) {
                                MailUtilGoogleScript.sendMail(to, from, subject, body, isBodyHTML);
                            } else if (useResend) {
                                MailUtilResend.sendMail(to, from, subject, body, isBodyHTML);
                            } else if (useGmail) {
                                MailUtilGmail.sendMail(to, from, subject, body, isBodyHTML);
                            } else {
                                MailUtilLocal.sendMail(to, from, subject, body, isBodyHTML);
                            }
                        } catch (MessagingException e) {
                            String errorMessage
                                    = "ERROR: Unable to send email. "
                                    + "Check Tomcat logs for details. "
                                    + "NOTE: You may need to configure your system "
                                    + "as described in chapter 14. "
                                    + "ERROR MESSAGE: " + e.getMessage();
                            request.setAttribute("errorMessage", errorMessage);
                            this.log(
                                    "Unable to send email. \n"
                                            + "Here is the email you tried to send: \n"
                                            + "=====================================\n"
                                            + "TO: " + email + "\n"
                                            + "FROM: " + from + "\n"
                                            + "SUBJECT: " + subject + "\n\n"
                                            + body + "\n\n", e);
                        }
                        url = "/thanks.jsp";
                    }
                } catch (RuntimeException e) {
                    this.log("Database error while processing user registration", e);
                    message = "Database error: Unable to save your information. Please try again later.";
                    request.setAttribute("message", message);
                    url = "/index.jsp";
                }
            }
        }
        getServletContext()
                .getRequestDispatcher(url)
                .forward(request, response);
    }

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response)
            throws ServletException, IOException {
        doPost(request, response);
    }
}
