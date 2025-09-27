package com;

package com.digitalbank;

import com.digitalbank.service.BankingService;
import com.digitalbank.util.HibernateUtil;
import java.util.Scanner;

public class App {
    public static void main(String[] args) {
        BankingService service = new BankingService();
        Scanner sc = new Scanner(System.in);
        System.out.println("Welcome to Digital Banking & Transaction Management System");
        service.ensureAdminExists();

        boolean running = true;
        while (running) {
            System.out.println("\n1. Login\n2. Register Customer\n3. Exit");
            int ch = Integer.parseInt(sc.nextLine());
            switch (ch) {
                case 1 -> service.loginMenu();
                case 2 -> service.registerCustomerInteractive();
                case 3 -> running = false;
                default -> System.out.println("Invalid choice");
            }
        }
        HibernateUtil.shutdown();
        sc.close();
        System.out.println("Goodbye!");
    }
}

