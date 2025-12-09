package emailclient.service;

import emailclient.model.EmailAccount;
import emailclient.model.EmailMessage;
import emailclient.util.CustomAlert;
import javax.mail.*;
import javax.mail.internet.*;
import javax.activation.*;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

public class EmailService {

    private final EmailAccount account;
    private final CustomAlert alerter = new CustomAlert(); 

    public EmailService(EmailAccount account) {
        this.account = account;
    }

    
    public boolean verifyConnection() {
        Properties props = account.getProperties();
        Session session = Session.getInstance(props, account.getAuthenticator());
        Store store = null;
        try {
            store = session.getStore(account.getReceiveProtocol());
            store.connect(account.getReceiveHost(), account.getUsername(), account.getPassword());
            return true;
        } catch (Exception e) {
            System.err.println("Verification failed: " + e.getMessage());
            return false;
        } finally {
            try { if (store != null) store.close(); } catch (Exception e) {}
        }
    }

    
    public boolean sendEmail(String toRecipient, String subject, String body, File attachmentFile) {
        Properties props = account.getProperties();
        Session session = Session.getInstance(props, account.getAuthenticator());

        try {
            MimeMessage msg = new MimeMessage(session);
            msg.setFrom(new InternetAddress(account.getUsername()));
            msg.setRecipients(Message.RecipientType.TO, InternetAddress.parse(toRecipient));
            msg.setSubject(subject);
            
            if (attachmentFile != null && attachmentFile.exists()) {
                MimeMultipart multipart = new MimeMultipart();
                MimeBodyPart textPart = new MimeBodyPart();
                textPart.setText(body);
                multipart.addBodyPart(textPart);

                MimeBodyPart attachmentPart = new MimeBodyPart();
                DataSource source = new FileDataSource(attachmentFile);
                attachmentPart.setDataHandler(new DataHandler(source));
                attachmentPart.setFileName(attachmentFile.getName());
                multipart.addBodyPart(attachmentPart);

                msg.setContent(multipart);
            } else {
                msg.setText(body);
            }

            Transport.send(msg);
            alerter.showInfo("Success", "Email sent successfully!");
            return true;

        } catch (MessagingException e) {
            alerter.showError("Send Failed", "Error: " + e.getMessage());
            e.printStackTrace();
            return false;
        } catch (Exception e) {
            alerter.showError("Error", "Unexpected error: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    
    public List<EmailMessage> fetchEmails(String folderType) {
        Properties props = account.getProperties();
        Session session = Session.getInstance(props, account.getAuthenticator());
        
        Store store = null;
        Folder folder = null;
        List<EmailMessage> fetchedMessages = new ArrayList<>();

        try {
            store = session.getStore(account.getReceiveProtocol());
            store.connect(account.getReceiveHost(), account.getUsername(), account.getPassword());

            // SMART FOLDER DETECTION 
            if ("INBOX".equalsIgnoreCase(folderType)) {
                folder = store.getFolder("INBOX");
                if (!folder.exists()) folder = store.getFolder("Inbox");
            } else if ("SENT".equalsIgnoreCase(folderType)) {
                String[] guesses = {
                    "[Gmail]/Gönderilmiş Postalar",  
                    "[Gmail]/Sent Mail", 
                    "Sent", 
                    "Sent Items", 
                    "Sent Messages", 
                    "Giden Kutusu", 
                    "Gidenler", 
                    "[Gmail]/Sent Items"
                };

                for (String name : guesses) {
                    Folder f = store.getFolder(name);
                    if (f.exists()) {
                        folder = f;
                        System.out.println("Found Sent folder: " + name);
                        break;
                    }
                }
                
                if (folder == null) {
                    System.out.println("Trying smart search for Sent folder...");
                    Folder defaultFolder = store.getDefaultFolder();
                    Folder[] allFolders = defaultFolder.list("*"); // List all folders from server
                    for (Folder f : allFolders) {
                        String name = f.getFullName();
                        if ((name.toLowerCase().contains("sent") || 
                             name.toLowerCase().contains("gönder") || 
                             name.toLowerCase().contains("giden")) && 
                             !name.toLowerCase().contains("trash") && 
                             !name.toLowerCase().contains("draft")) {
                            folder = f;
                            System.out.println("Found Sent folder via search: " + name);
                            break;
                        }
                    }
                }
            } else {
                // If specific folder name was passed directly
                folder = store.getFolder(folderType);
            }

            if (folder == null || !folder.exists()) {
                throw new MessagingException("Could not find " + folderType + " folder automatically.");
            }
            
            folder.open(Folder.READ_ONLY);

            Message[] messages = folder.getMessages();
            int start = Math.max(0, messages.length - 20); // Limit to last 20 emails
            
            for (int i = messages.length - 1; i >= start; i--) {
                Message message = messages[i];
                boolean hasAttachment = false;
                String content = "(Content loading...)";
                
                try {
                    if (message.isMimeType("multipart/*")) {
                        Multipart mp = (Multipart) message.getContent();
                        StringBuilder text = new StringBuilder();
                        for (int j = 0; j < mp.getCount(); j++) {
                            BodyPart bp = mp.getBodyPart(j);
                            if (Part.ATTACHMENT.equalsIgnoreCase(bp.getDisposition()) || Part.INLINE.equalsIgnoreCase(bp.getDisposition())) {
                                hasAttachment = true;
                                text.append("[Attachment: ").append(bp.getFileName()).append("] ");
                            } else if (bp.isMimeType("text/plain")) {
                                text.append(bp.getContent().toString());
                            }
                        }
                        content = text.toString();
                    } else if (message.isMimeType("text/plain")) {
                        content = (String) message.getContent();
                    }
                } catch (Exception e) {
                    content = "Error reading content.";
                }
                
                fetchedMessages.add(new EmailMessage(message, hasAttachment, content));
            }
            return fetchedMessages;

        } catch (MessagingException e) {
            alerter.showError("Fetch Failed", "Could not connect to mailbox.\nDetails: " + e.getMessage());
            e.printStackTrace();
        } catch (Exception e) {
            alerter.showError("Error", "Error reading emails: " + e.getMessage());
            e.printStackTrace();
        } finally {
            try {
                if (folder != null && folder.isOpen()) folder.close(false);
                if (store != null && store.isConnected()) store.close();
            } catch (Exception e) {}
        }
        return new ArrayList<>();
    }
}