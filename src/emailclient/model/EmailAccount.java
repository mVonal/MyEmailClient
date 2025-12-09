package emailclient.model;

import java.io.Serializable;
import java.util.Properties;
import javax.mail.Authenticator;
import javax.mail.PasswordAuthentication;

public class EmailAccount implements Serializable {
    private static final long serialVersionUID = 1L;

    private String username; 
    private String password;
    private String receiveProtocol;
    private String receiveHost;
    private int receivePort;
    private String sendHost;
    private int sendPort;

    public EmailAccount(String username, String password, String receiveProtocol, String receiveHost, int receivePort, String sendHost, int sendPort) {
        this.username = username;
        this.password = password;
        this.receiveProtocol = receiveProtocol;
        this.receiveHost = receiveHost;
        this.receivePort = receivePort;
        this.sendHost = sendHost;
        this.sendPort = sendPort;
    }

    public String getUsername() { return username; }
    public String getPassword() { return password; }
    public String getReceiveProtocol() { return receiveProtocol; }
    public String getReceiveHost() { return receiveHost; }
    public int getReceivePort() { return receivePort; }
    public String getSendHost() { return sendHost; }
    public int getSendPort() { return sendPort; }
    
    public Properties getProperties() {
        Properties props = new Properties();
        props.put("mail.store.protocol", receiveProtocol);
        props.put("mail.transport.protocol", "smtp");
        props.put("mail.smtp.host", sendHost);
        props.put("mail.smtp.port", String.valueOf(sendPort));
        props.put("mail.smtp.auth", "true"); 
        
        if (sendPort == 465) {
            props.put("mail.smtp.socketFactory.port", "465");
            props.put("mail.smtp.socketFactory.class", "javax.net.ssl.SSLSocketFactory");
        } else if (sendPort == 587) {
            props.put("mail.smtp.starttls.enable", "true");
        }
        return props;
    }
    
    public Authenticator getAuthenticator() {
        return new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(username, password);
            }
        };
    }

    @Override
    public String toString() {
        return username + " (" + sendHost + ")";
    }
}