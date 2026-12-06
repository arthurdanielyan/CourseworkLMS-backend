package com.coursework.lms.core.email

/** Delivers emails to users: plain text, optionally with an HTML version that mail apps show instead. */
interface EmailSender {

    /** Sends [body], and [html] when given, to [to] under [subject]; throws when the mail server does not accept it. */
    fun send(
        to: String,
        subject: String,
        body: String,
        html: String? = null,
    )
}
