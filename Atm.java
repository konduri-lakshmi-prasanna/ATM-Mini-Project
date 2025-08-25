import java.util.*;
import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;

// Custom Exceptions
class IncorrectAmount extends RuntimeException {
    public IncorrectAmount(String s) { super(s); }
}

class InsufficientBalance extends RuntimeException {
    public InsufficientBalance(String s) { super(s); }
}

class InvalidPinException extends RuntimeException {
    public InvalidPinException(String s) { super(s); }
}

// ATM Interface
interface ATMOperations {
    void withdraw(int amount, Scanner sc);
    void deposit(int amount);
    void checkBalance();
    void transferFunds(int amount, String targetAccount);
    void changePin(int oldPin, int newPin);
    void miniStatement();
    void exit();
}

// Abstract ATM class with common fields and methods
abstract class AbstractATM implements ATMOperations {
    protected int balance;
    protected int pin;
    protected List<String> transactionHistory = new LinkedList<>();

    // Twilio credentials (your provided ones)
    public static final String ACCOUNT_SID = "xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx";
    public static final String AUTH_TOKEN = "xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx";
    public static final String TWILIO_NUMBER = "+xxxxxxxxxxxxxx";

    protected int generateOTP() {
        Random rand = new Random();
        return 100000 + rand.nextInt(900000); // 6-digit OTP
    }

    protected abstract void sendOTP(String userNumber, int otp);

    protected void recordTransaction(String transaction) {
        if (transactionHistory.size() == 5) {
            transactionHistory.remove(0); // keep only last 5
        }
        transactionHistory.add(transaction);
    }
}

// ATM implementation class (keeping original class name ATMImpl)
class ATMImpl extends AbstractATM {

    public ATMImpl(int initialBalance, int initialPin) {
        this.balance = initialBalance;
        this.pin = initialPin;
    }

    @Override
    protected void sendOTP(String userNumber, int otp) {
        try {
            Twilio.init(ACCOUNT_SID, AUTH_TOKEN);
            String messageBody = "Your ATM OTP is: " + otp;
            Message message = Message.creator(
                new PhoneNumber(userNumber),
                new PhoneNumber(TWILIO_NUMBER),
                messageBody
            ).create();
            System.out.println("OTP sent to your phone. SID: " + message.getSid());
        } catch (Exception e) {
            System.out.println("Failed to send OTP: " + e.getMessage());
        }
    }

    @Override
    public void withdraw(int amount, Scanner sc) {
        if (amount <= 0) {
            System.out.println("Enter a valid amount to withdraw.");
            return;
        }
        if (amount % 100 != 0) {
            throw new IncorrectAmount("Please enter the amount in multiples of 100.");
        }
        if (amount > balance) {
            throw new InsufficientBalance("Withdrawal amount exceeds available balance.");
        }

        if (amount > 8000) {
            int otp = generateOTP();
            sendOTP("+91xxxxxxxxxxxx", otp);  // Replace with your verified phone number
            System.out.print("Enter OTP sent to your registered mobile: ");
            int enteredOtp = sc.nextInt();
            if (enteredOtp != otp) {
                System.out.println("Invalid OTP! Transaction cancelled.");
                return;
            }
        }

        balance -= amount;
        recordTransaction("Withdrawn: " + amount);
        System.out.println("Withdrawal successful.");
        System.out.println("Remaining Balance: " + balance);
    }

    @Override
    public void deposit(int amount) {
        if (amount <= 0) {
            System.out.println("Enter a valid amount to deposit.");
            return;
        }
        balance += amount;
        recordTransaction("Deposited: " + amount);
        System.out.println("Deposit successful.");
        System.out.println("Updated Balance: " + balance);
    }

    @Override
    public void checkBalance() {
        System.out.println("Current Balance: " + balance);
    }

    @Override
    public void transferFunds(int amount, String targetAccount) {
        if (amount <= 0) {
            System.out.println("Enter a valid amount to transfer.");
            return;
        }
        if (amount > balance) {
            System.out.println("Insufficient balance to transfer.");
            return;
        }

        balance -= amount;
        recordTransaction("Transferred: " + amount + " to " + targetAccount);
        System.out.println("Transferred " + amount + " to account " + targetAccount);
        System.out.println("Remaining Balance: " + balance);
    }

    @Override
    public void changePin(int oldPin, int newPin) {
        if (this.pin != oldPin) {
            throw new InvalidPinException("Old PIN is incorrect.");
        }
        if (newPin < 1000 || newPin > 9999) {
            System.out.println("New PIN must be a 4-digit number.");
            return;
        }
        this.pin = newPin;
        System.out.println("PIN changed successfully.");
    }

    @Override
    public void miniStatement() {
        System.out.println("---- Mini Statement (Last 5 Transactions) ----");
        if (transactionHistory.isEmpty()) {
            System.out.println("No transactions available.");
            return;
        }
        for (String t : transactionHistory) {
            System.out.println(t);
        }
    }

    @Override
    public void exit() {
        System.out.println("Thank you for using the ATM.");
    }
}

// Main class with the same name as before: ATM
public class ATM {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        final int MAX_ATTEMPTS = 3;
        int attempts = MAX_ATTEMPTS;
        boolean verified = false;
        int defaultPin = 1234;

        System.out.println("INSERT YOUR ATM CARD");

        while (attempts > 0) {
            System.out.print("Enter your 4-digit PIN: ");
            int enteredPin = sc.nextInt();
            if (enteredPin == defaultPin) {
                verified = true;
                break;
            } else {
                attempts--;
                System.out.println("INVALID PIN! Attempts left: " + attempts);
                if (attempts == 0) {
                    System.out.println("Card temporarily blocked due to security reasons.");
                    sc.close();
                    return;
                }
            }
        }

        if (verified) {
            ATMOperations atm = new ATMImpl(20000, defaultPin);

            while (true) {
                System.out.println("\n===== ATM MENU =====");
                System.out.println("1. WITHDRAW");
                System.out.println("2. DEPOSIT");
                System.out.println("3. CHECK BALANCE");
                System.out.println("4. TRANSFER FUNDS");
                System.out.println("5. CHANGE PIN");
                System.out.println("6. MINI STATEMENT");
                System.out.println("7. EXIT");
                System.out.print("Enter your choice: ");

                try {
                    int choice = sc.nextInt();
                    switch (choice) {
                        case 1:
                            System.out.print("Enter amount to withdraw: ");
                            int w = sc.nextInt();
                            atm.withdraw(w, sc);
                            break;
                        case 2:
                            System.out.print("Enter amount to deposit: ");
                            int d = sc.nextInt();
                            atm.deposit(d);
                            break;
                        case 3:
                            atm.checkBalance();
                            break;
                        case 4:
                            System.out.print("Enter amount to transfer: ");
                            int amount = sc.nextInt();
                            System.out.print("Enter target account number: ");
                            sc.nextLine(); // consume newline
                            String targetAcc = sc.nextLine();
                            atm.transferFunds(amount, targetAcc);
                            break;
                        case 5:
                            System.out.print("Enter current PIN: ");
                            int oldPin = sc.nextInt();
                            System.out.print("Enter new 4-digit PIN: ");
                            int newPin = sc.nextInt();
                            atm.changePin(oldPin, newPin);
                            break;
                        case 6:
                            atm.miniStatement();
                            break;
                        case 7:
                            atm.exit();
                            sc.close();
                            return;
                        default:
                            System.out.println("Invalid option! Please try again.");
                    }
                } catch (IncorrectAmount | InsufficientBalance | InvalidPinException ex) {
                    System.out.println("Error: " + ex.getMessage());
                } catch (InputMismatchException ime) {
                    System.out.println("Invalid input type. Please enter numbers where required.");
                    sc.nextLine(); // clear buffer
                } catch (Exception e) {
                    System.out.println("An unexpected error occurred: " + e.getMessage());
                }
            }
        }
    }
}
