package com.coursework.lms.core.email

import org.springframework.beans.factory.annotation.Value
import org.springframework.mail.javamail.JavaMailSender
import org.springframework.mail.javamail.MimeMessageHelper
import org.springframework.stereotype.Component

/** An [EmailSender] that hands messages to the SMTP server configured under `spring.mail.*`. */
@Component
class SmtpEmailSender(
    private val mailSender: JavaMailSender,
    @Value("\${lms.mail.from}") private val from: String,
) : EmailSender {

    override fun send(
        to: String,
        subject: String,
        body: String,
        html: String?,
    ) {
        val message = mailSender.createMimeMessage()
        // With an HTML version the email is multipart/alternative: mail apps show the HTML, and the text is the fallback.
        MimeMessageHelper(message, html != null, Charsets.UTF_8.name()).apply {
            setFrom(from)
            setTo(to)
            setSubject(subject)
            if (html == null) setText(body) else setText(body, html)
        }
        mailSender.send(message)
    }
}
