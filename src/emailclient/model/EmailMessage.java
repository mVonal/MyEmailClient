package emailclient.model;

import javax.mail.Message;
import javax.mail.internet.InternetAddress;
import java.io.Serializable;
import java.text.SimpleDateFormat;
import java.util.Date;

public class EmailMessage implements Serializable {
    private static final long serialVersionUID = 1L;
    private final String sender;
    private final String subject;
    private final String date;
    private final boolean hasAttachment;
    private final String content;

    public EmailMessage(Message message, boolean hasAttachment, String content) throws Exception {
        String extractedSender = "(Unknown Sender)";
        if (message.getFrom() != null && message.getFrom().length > 0) {
            InternetAddress senderAddress = (InternetAddress) message.getFrom()[0];
            extractedSender = senderAddress.getPersonal() != null ? senderAddress.getPersonal() : senderAddress.getAddress();
        }
        this.sender = extractedSender;
        
        this.subject = message.getSubject() != null ? message.getSubject() : "(No Subject)";
        
        Date sentDate = message.getSentDate();
        this.date = sentDate != null ? new SimpleDateFormat("MMM dd").format(sentDate) : "N/A";
        
        this.hasAttachment = hasAttachment;
        this.content = content;
    }

    public EmailMessage(String sender, String subject, String date, boolean hasAttachment, String content) {
        this.sender = sender;
        this.subject = subject;
        this.date = date;
        this.hasAttachment = hasAttachment;
        this.content = content;
    }

    public String getSender() { return sender; }
    public String getSubject() { return subject; }
    public String getDate() { return date; }
    public boolean hasAttachment() { return hasAttachment; }
    public String getContent() { return content; }

    public String getAttachmentIndicator() {
        return hasAttachment ? "☑" : "";
    }
}