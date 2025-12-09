package emailclient.util;

import emailclient.model.EmailAccount;
import java.io.*;
import java.util.ArrayList;
import java.util.List;

public class HostManager {

    private static final String FILE_NAME = "email_accounts.dat";

    public static void saveAccounts(List<EmailAccount> accounts) {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(FILE_NAME))) {
            oos.writeObject(accounts);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @SuppressWarnings("unchecked")
    public static List<EmailAccount> loadAccounts() {
        File file = new File(FILE_NAME);
        if (!file.exists()) return new ArrayList<>();

        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(FILE_NAME))) {
            return (List<EmailAccount>) ois.readObject();
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }
}