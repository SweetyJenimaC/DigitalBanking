package com;

package com.digitalbank.service;

import com.digitalbank.dao.*;
import com.digitalbank.dao.impl.*;
import com.digitalbank.model.*;
import com.digitalbank.util.HibernateUtil;
import org.hibernate.Session;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Random;
import java.util.Scanner;

public class BankingService {

    private final UserDao userDao = new UserDaoImpl();
    private final CustomerDao customerDao = new CustomerDaoImpl();
    private final AccountDao accountDao = new AccountDaoImpl();
    private final TransactionDao transactionDao = new TransactionDaoImpl();
    private final Scanner sc = new Scanner(System.in);

    // Ensure a default admin exists
    public void ensureAdminExists() {
        if (userDao.findByUsername("admin") == null) {
            User u = new User();
            u.setUsername("admin");
            u.setPassword("admin123");
            u.setRole("ADMIN");
            userDao.save(u);
            System.out.println("Default admin created (admin/admin123)");
        }
    }

    // Register a new customer and create a default account
    public void registerCustomerInteractive() {
        System.out.print("Enter name: ");
        String name = sc.nextLine();
        System.out.print("Enter email: ");
        String email = sc.nextLine();
        System.out.print("Enter phone: ");
        String phone = sc.nextLine();
        System.out.print("Choose username: ");
        String username = sc.nextLine();
        System.out.print("Choose password: ");
        String password = sc.nextLine();

        User user = new User();
        user.setUsername(username);
        user.setPassword(password);
        user.setRole("USER");

        Customer customer = new Customer();
        customer.setName(name);
        customer.setEmail(email);
        customer.setPhone(phone);
        customer.setUser(user);

        customerDao.save(customer);

        // Create default account
        Account account = new Account();
        account.setAccountNumber(generateAccountNumber());
        account.setCustomer(customer);
        account.setBalance(BigDecimal.ZERO);
        accountDao.save(account);

        System.out.println("Customer registered. Account Number: " + account.getAccountNumber());
    }

    private String generateAccountNumber() {
        Random r = new Random();
        long num = 1000000000L + (long)(r.nextDouble() * 8999999999L);
        return String.valueOf(num);
    }

    // Login menu
    public void loginMenu() {
        System.out.print("Username: ");
        String username = sc.nextLine();
        System.out.print("Password: ");
        String password = sc.nextLine();

        User u = userDao.findByUsername(username);
        if (u == null || !u.getPassword().equals(password)) {
            System.out.println("Invalid credentials");
            return;
        }

        if (u.getRole().equals("ADMIN")) {
            adminMenu();
        } else {
            userMenu(u);
        }
    }

    // Admin menu
    private void adminMenu() {
        boolean loop = true;
        while (loop) {
            System.out.println("\nADMIN MENU:\n1. View Customer by username\n2. Exit Admin");
            System.out.print("Choose: ");
            int choice = Integer.parseInt(sc.nextLine());
            switch (choice) {
                case 1 -> {
                    System.out.print("Enter customer username: ");
                    String uname = sc.nextLine();
                    Customer cust = customerDao.findByUserUsername(uname);
                    if (cust == null) System.out.println("Customer not found");
                    else System.out.println("Customer: " + cust.getName() + ", email=" + cust.getEmail());
                }
                case 2 -> loop = false;
                default -> System.out.println("Invalid choice");
            }
        }
    }

    // User menu
    private void userMenu(User u) {
        Customer cust = customerDao.findByUserUsername(u.getUsername());
        boolean loop = true;
        while (loop) {
            System.out.println("\nUSER MENU:\n1. View Accounts\n2. Deposit\n3. Withdraw\n4. Transfer\n5. Transaction History\n6. Logout");
            System.out.print("Choose: ");
            int choice = Integer.parseInt(sc.nextLine());
            switch (choice) {
                case 1 -> viewAccounts(cust);
                case 2 -> depositInteractive();
                case 3 -> withdrawInteractive();
                case 4 -> transferInteractive();
                case 5 -> transactionHistoryInteractive();
                case 6 -> loop = false;
                default -> System.out.println("Invalid choice");
            }
        }
    }

    private void viewAccounts(Customer cust) {
        if (cust.getAccounts() == null || cust.getAccounts().isEmpty()) {
            System.out.println("No accounts available.");
        } else {
            cust.getAccounts().forEach(a ->
                    System.out.println(a.getAccountNumber() + " -> " + a.getBalance()));
        }
    }

    private void depositInteractive() {
        System.out.print("Enter account number: ");
        String accNo = sc.nextLine();
        System.out.print("Amount to deposit: ");
        BigDecimal amount = new BigDecimal(sc.nextLine());
        deposit(accNo, amount, "Deposit by user");
    }

    private void withdrawInteractive() {
        System.out.print("Enter account number: ");
        String accNo = sc.nextLine();
        System.out.print("Amount to withdraw: ");
        BigDecimal amount = new BigDecimal(sc.nextLine());
        withdraw(accNo, amount, "Withdrawal by user");
    }

    private void transferInteractive() {
        System.out.print("From account: ");
        String from = sc.nextLine();
        System.out.print("To account: ");
        String to = sc.nextLine();
        System.out.print("Amount: ");
        BigDecimal amount = new BigDecimal(sc.nextLine());
        transfer(from, to, amount);
    }

    private void transactionHistoryInteractive() {
        System.out.print("Enter account number: ");
        String accNo = sc.nextLine();
        printTransactions(accNo);
    }

    // Deposit logic
    public void deposit(String accountNumber, BigDecimal amount, String remarks) {
        Account acc = accountDao.findByAccountNumber(accountNumber);
        if (acc == null) {
            System.out.println("Account not found");
            return;
        }
        Session session = HibernateUtil.getSessionFactory().openSession();
        try {
            session.beginTransaction();
            acc = session.get(Account.class, acc.getId());
            acc.setBalance(acc.getBalance().add(amount));
            session.update(acc);

            TransactionRecord tr = new TransactionRecord();
            tr.setAccount(acc);
            tr.setType("DEPOSIT");
            tr.setAmount(amount);
            tr.setTimestamp(LocalDateTime.now());
            tr.setRemarks(remarks);
            session.save(tr);

            session.getTransaction().commit();
            System.out.println("Deposit successful. New balance: " + acc.getBalance());
        } catch (Exception e) {
            session.getTransaction().rollback();
            System.out.println("Deposit failed: " + e.getMessage());
        } finally {
            session.close();
        }
    }

    // Withdraw logic
    public void withdraw(String accountNumber, BigDecimal amount, String remarks) {
        Account acc = accountDao.findByAccountNumber(accountNumber);
        if (acc == null) {
            System.out.println("Account not found");
            return;
        }
        Session session = HibernateUtil.getSessionFactory().openSession();
        try {
            session.beginTransaction();
            acc = session.get(Account.class, acc.getId());
            if (acc.getBalance().compareTo(amount) < 0) {
                System.out.println("Insufficient funds");
                session.getTransaction().rollback();
                return;
            }
            acc.setBalance(acc.getBalance().subtract(amount));
            session.update(acc);

            TransactionRecord tr = new TransactionRecord();
            tr.setAccount(acc);
            tr.setType("WITHDRAWAL");
            tr.setAmount(amount);
            tr.setTimestamp(LocalDateTime.now());
            tr.setRemarks(remarks);
            session.save(tr);

            session.getTransaction().commit();
            System.out.println("Withdrawal successful. New balance: " + acc.getBalance());
        } catch (Exception e) {
            session.getTransaction().rollback();
            System.out.println("Withdrawal failed: " + e.getMessage());
        } finally {
            session.close();
        }
    }

    // Transfer logic
    public void transfer(String fromAccNo, String toAccNo, BigDecimal amount) {
        Account from = accountDao.findByAccountNumber(fromAccNo);
        Account to = accountDao.findByAccountNumber(toAccNo);
        if (from == null || to == null) {
            System.out.println("Invalid account(s)");
            return;
        }

        Session session = HibernateUtil.getSessionFactory().openSession();
        try {
            session.beginTransaction();
            from = session.get(Account.class, from.getId());
            to = session.get(Account.class, to.getId());

            if (from.getBalance().compareTo(amount) < 0) {
                System.out.println("Insufficient funds");
                session.getTransaction().rollback();
                return;
            }

            from.setBalance(from.getBalance().subtract(amount));
            to.setBalance(to.getBalance().add(amount));
            session.update(from);
            session.update(to);

            TransactionRecord t1 = new TransactionRecord();
            t1.setAccount(from);
            t1.setType("TRANSFER_OUT");
            t1.setAmount(amount);
            t1.setTimestamp(LocalDateTime.now());
            t1.setRemarks("Transfer to " + to.getAccountNumber());
            session.save(t1);

            TransactionRecord t2 = new TransactionRecord();
            t2.setAccount(to);
            t2.setType("TRANSFER_IN");
           

