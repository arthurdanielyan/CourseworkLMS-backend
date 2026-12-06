package com.coursework.lms

import com.coursework.lms.core.email.SmtpEmailSender
import jakarta.mail.internet.MimeMessage
import jakarta.mail.internet.MimeMultipart
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.mail.javamail.JavaMailSenderImpl

class SmtpEmailSenderTest {

    private val mailServer = CapturingMailSender()
    private val sender = SmtpEmailSender(
        mailSender = mailServer,
        from = "no-reply@lms.local",
    )

    @Test
    fun `an email without HTML is plain text`() {
        sender.send(
            to = "student@polytechnic.am",
            subject = "Your LMS verification code",
            body = "Your code is 123456.",
        )

        val email = mailServer.sent.single()
        assertThat(email.contentType).startsWith("text/plain")
        assertThat(email.content).isEqualTo("Your code is 123456.")
        assertThat(email.subject).isEqualTo("Your LMS verification code")
    }

    @Test
    fun `an email with HTML carries both versions`() {
        sender.send(
            to = "student@polytechnic.am",
            subject = "Return “Կարմիր գիրք” tomorrow",
            body = "Please return it. Open the LMS app: https://example.org/open/",
            html = "<p>Please return it.</p><p>Open the <a href=\"https://example.org/open/\">LMS app</a>.</p>",
        )

        val email = mailServer.sent.single()
        assertThat(email.subject).isEqualTo("Return “Կարմիր գիրք” tomorrow")
        val alternatives = alternativesOf(email)
        assertThat(alternatives.map { it.first }).containsExactly("text/plain", "text/html")
        assertThat(alternatives[0].second).isEqualTo("Please return it. Open the LMS app: https://example.org/open/")
        assertThat(alternatives[1].second).contains("<a href=\"https://example.org/open/\">LMS app</a>")
    }

    // MimeMessageHelper nests the alternatives inside mixed and related parts, kept for attachments and inline images.
    private fun alternativesOf(email: MimeMessage): List<Pair<String, String>> {
        val alternative = checkNotNull(findAlternative(email.content as MimeMultipart)) { "no multipart/alternative part" }
        return (0 until alternative.count).map { index ->
            val part = alternative.getBodyPart(index)
            part.contentType.substringBefore(';') to part.content as String
        }
    }

    private fun findAlternative(multipart: MimeMultipart): MimeMultipart? {
        if (multipart.contentType.startsWith("multipart/alternative")) return multipart
        return (0 until multipart.count)
            .map { multipart.getBodyPart(it).content }
            .filterIsInstance<MimeMultipart>()
            .firstNotNullOfOrNull(::findAlternative)
    }

    private class CapturingMailSender : JavaMailSenderImpl() {

        val sent = mutableListOf<MimeMessage>()

        override fun send(mimeMessage: MimeMessage) {
            mimeMessage.saveChanges()
            sent += mimeMessage
        }
    }
}
