package emailclient.app;

import emailclient.model.EmailAccount;
import emailclient.model.EmailMessage;
import emailclient.service.EmailService;
import emailclient.util.CustomAlert;
import emailclient.util.HostManager;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import java.io.File;
import java.util.List;

public class EmailClientController {

    // --- FXML Injections ---
    @FXML private BorderPane mainLayout;
    @FXML private ComboBox<EmailAccount> hostSelector;
    @FXML private Label currentHostLabel;
    
    // Main View
    @FXML private VBox mainViewPane;
    @FXML private TableView<EmailMessage> mailTable;
    @FXML private TableColumn<EmailMessage, String> senderCol;
    @FXML private TableColumn<EmailMessage, String> subjectCol;
    @FXML private TableColumn<EmailMessage, String> dateCol;
    @FXML private TableColumn<EmailMessage, String> attachmentCol;
    @FXML private TextArea detailsArea;
    @FXML private Button inboxButton; 
    @FXML private Button sentButton; 

    // Compose View
    @FXML private VBox composeViewPane;
    @FXML private TextField toField;
    @FXML private TextField subjectField;
    @FXML private TextArea messageBody;
    @FXML private Label attachmentStatusLabel;
    @FXML private Label composeTitleLabel;

    // Host View
    @FXML private VBox hostViewPane;
    @FXML private TextField receiveHostField;
    @FXML private TextField sendHostField;
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private TextField receivePortField;
    @FXML private TextField sendPortField;
    @FXML private RadioButton imapRadio;
    @FXML private RadioButton pop3Radio;
    
    // Top Bar Buttons
    @FXML private Button backButton;
    @FXML private Button refreshButton;
    @FXML private Button composeButton;
    @FXML private Button replyButton;
    @FXML private Button newHostButton;
    @FXML private Button deleteHostButton; 
    @FXML private Button saveHostButton; 

    // --- State ---
    private ObservableList<EmailAccount> accounts;
    private EmailAccount currentAccount;
    private EmailMessage selectedMessage;
    private final CustomAlert alerter = new CustomAlert();
    private File fileToAttach = null;
    
    // UPDATED: Use logical names "INBOX" or "SENT"
    private String currentFolder = "INBOX"; 

    @FXML
    public void initialize() {
        senderCol.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(cell.getValue().getSender()));
        subjectCol.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(cell.getValue().getSubject()));
        dateCol.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(cell.getValue().getDate()));
        attachmentCol.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(cell.getValue().getAttachmentIndicator()));

        mailTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            selectedMessage = newVal;
            if (newVal != null) {
                detailsArea.setText(String.format("From: %s\nSubject: %s\nDate: %s\n\n%s", 
                    newVal.getSender(), newVal.getSubject(), newVal.getDate(), newVal.getContent()));
            }
        });

        accounts = FXCollections.observableArrayList(HostManager.loadAccounts());
        hostSelector.setItems(accounts);

        if (!accounts.isEmpty()) {
            selectAccount(accounts.get(0));
        } else {
            updateHostLabel();
        }

        hostSelector.setOnAction(e -> {
            EmailAccount selected = hostSelector.getValue();
            if (selected != null) {
                selectAccount(selected);
            }
        });

        showMainView();
    }
    
    private void selectAccount(EmailAccount account) {
        currentAccount = account;
        hostSelector.getSelectionModel().select(account);
        updateHostLabel();
        handleRefresh();
    }
    
    private void updateHostLabel() {
        if (currentAccount != null) {
            currentHostLabel.setText("Current: " + currentAccount.getSendHost());
        } else {
            currentHostLabel.setText("Current: Not Configured");
        }
    }

    // --- Navigation ---
    @FXML
    private void showMainView() {
        mainViewPane.setVisible(true);
        composeViewPane.setVisible(false);
        hostViewPane.setVisible(false);
        
        refreshButton.setVisible(true);
        composeButton.setVisible(true);
        replyButton.setVisible(true);
        newHostButton.setVisible(true);
        deleteHostButton.setVisible(true); 
        hostSelector.setVisible(true);
        backButton.setVisible(false);
        currentHostLabel.setVisible(true);
    }

    @FXML
    private void showComposeView() {
        toField.clear();
        subjectField.clear();
        messageBody.clear();
        fileToAttach = null;
        attachmentStatusLabel.setText("No file attached");
        composeTitleLabel.setText("Compose New");

        mainViewPane.setVisible(false);
        composeViewPane.setVisible(true);
        hostViewPane.setVisible(false);
        setNavigationMode();
    }

    @FXML
    private void showHostView() {
        receiveHostField.setText("imap.gmail.com");
        sendHostField.setText("smtp.gmail.com");
        receivePortField.setText("993");
        sendPortField.setText("465");
        usernameField.clear();
        passwordField.clear();
        imapRadio.setSelected(true);
        saveHostButton.setDisable(false);
        saveHostButton.setText("Save Configuration");

        mainViewPane.setVisible(false);
        composeViewPane.setVisible(false);
        hostViewPane.setVisible(true);
        setNavigationMode();
    }

    private void setNavigationMode() {
        refreshButton.setVisible(false);
        composeButton.setVisible(false);
        replyButton.setVisible(false);
        newHostButton.setVisible(false);
        deleteHostButton.setVisible(false); 
        hostSelector.setVisible(false);
        backButton.setVisible(true);
        currentHostLabel.setVisible(false);
    }

    // --- Folder Navigation ---

    @FXML
    private void handleShowInbox() {
        currentFolder = "INBOX";
        inboxButton.setStyle("-fx-font-weight: bold; -fx-base: #bdc3c7;");
        sentButton.setStyle("-fx-font-weight: normal;");
        handleRefresh();
    }

    @FXML
    private void handleShowSent() {
        currentFolder = "SENT";
        sentButton.setStyle("-fx-font-weight: bold; -fx-base: #bdc3c7;");
        inboxButton.setStyle("-fx-font-weight: normal;");
        handleRefresh();
    }

    // --- Actions ---

    @FXML
    private void handleDeleteHost() {
        if (currentAccount == null) {
            alerter.showError("Error", "No host selected to delete.");
            return;
        }

        accounts.remove(currentAccount);
        HostManager.saveAccounts(accounts);
        
        hostSelector.getSelectionModel().clearSelection();
        mailTable.getItems().clear();
        detailsArea.clear();
        
        if (!accounts.isEmpty()) {
            selectAccount(accounts.get(0));
            alerter.showInfo("Deleted", "Host removed.");
        } else {
            currentAccount = null;
            updateHostLabel();
            alerter.showInfo("Deleted", "All hosts removed. Please add a new host.");
        }
    }

    @FXML
    private void handleRefresh() {
        if (currentAccount == null) return;
        
        String displayFolder = currentFolder.equals("SENT") ? "Sent Items" : "Inbox";
        detailsArea.setText("Fetching " + displayFolder + "...");
        
        new Thread(() -> {
            EmailService service = new EmailService(currentAccount);
            // Pass the logical folder name (INBOX or SENT)
            List<EmailMessage> messages = service.fetchEmails(currentFolder);
            
            Platform.runLater(() -> {
                mailTable.setItems(FXCollections.observableArrayList(messages));
                if (messages.isEmpty()) {
                    detailsArea.setText("Folder is empty or connection failed.");
                } else {
                    detailsArea.setText("Select a message to view details.");
                }
            });
        }).start();
    }

    @FXML
    private void handleReply() {
        if (selectedMessage == null) {
            alerter.showError("Select Message", "Please select a message to reply to.");
            return;
        }
        showComposeView();
        composeTitleLabel.setText("Reply");
        toField.setText(selectedMessage.getSender());
        subjectField.setText("Re: " + selectedMessage.getSubject());
    }

    @FXML
    private void handleSend() {
        String to = toField.getText();
        String subject = subjectField.getText();
        String body = messageBody.getText();

        if (to == null || to.trim().isEmpty() || subject == null || subject.trim().isEmpty() || body == null || body.trim().isEmpty()) {
            alerter.showError("Missing Fields", "Please fill all fields.");
            return;
        }

        new Thread(() -> {
            EmailService service = new EmailService(currentAccount);
            boolean success = service.sendEmail(to, subject, body, fileToAttach);
            Platform.runLater(() -> {
                if (success) {
                    showMainView();
                    handleRefresh(); 
                }
            });
        }).start();
    }

    @FXML
    private void handleAttach() {
        FileChooser fc = new FileChooser();
        fileToAttach = fc.showOpenDialog(mainLayout.getScene().getWindow());
        if (fileToAttach != null) attachmentStatusLabel.setText("Attached: " + fileToAttach.getName());
    }

    @FXML
    private void handleSaveHost() {
        try {
            int rPort = Integer.parseInt(receivePortField.getText());
            int sPort = Integer.parseInt(sendPortField.getText());
            String proto = imapRadio.isSelected() ? "imaps" : "pop3s";
            
            EmailAccount tempAccount = new EmailAccount(
                usernameField.getText(), passwordField.getText(), 
                proto, receiveHostField.getText(), rPort, 
                sendHostField.getText(), sPort
            );

            if (tempAccount.getUsername().trim().isEmpty() || tempAccount.getPassword().trim().isEmpty()) {
                alerter.showError("Error", "Username and Password cannot be empty.");
                return;
            }

            saveHostButton.setDisable(true);
            saveHostButton.setText("Verifying...");
            
            new Thread(() -> {
                EmailService service = new EmailService(tempAccount);
                boolean isConnected = service.verifyConnection();

                Platform.runLater(() -> {
                    saveHostButton.setDisable(false);
                    saveHostButton.setText("Save Configuration");

                    if (isConnected) {
                        accounts.add(tempAccount);
                        HostManager.saveAccounts(accounts);
                        selectAccount(tempAccount);
                        alerter.showInfo("Success", "Host verified and saved!");
                        showMainView();
                    } else {
                        alerter.showError("Verification Failed", "Could not login. Check credentials.");
                    }
                });
            }).start();

        } catch (NumberFormatException e) {
            alerter.showError("Error", "Ports must be valid numbers.");
        } catch (Exception e) {
            alerter.showError("Error", "Invalid input: " + e.getMessage());
        }
    }
}