package org.example;

import org.example.model.Account;
import org.example.util.HibernateUtil;
import org.hibernate.LockMode;
import org.hibernate.Session;
import org.hibernate.Transaction;

import java.math.BigDecimal;

//TIP To <b>Run</b> code, press <shortcut actionId="Run"/> or
// click the <icon src="AllIcons.Actions.Execute"/> icon in the gutter.
public class Main {
    public static void main(String[] args) {
        // Stvaranje dvije račun
        Account account1 = new Account("123456", new BigDecimal(1000));
        Account account2 = new Account("789012", new BigDecimal(2000));

        // Spremanje računa u bazu
        saveAccount(account1);
        saveAccount(account2);

        // Pokretanje dviju transakcija koje uzrokuju deadlock
        new Thread(() -> transferMoney(account1, account2, new BigDecimal(500))).start();
        new Thread(() -> transferMoney(account2, account1, new BigDecimal(300))).start();

    }

    public static void saveAccount(Account account) {
        Session session = HibernateUtil.getSessionFactory().openSession();
        Transaction tx = session.beginTransaction();

        session.save(account);

        tx.commit();
        session.close();
    }

    public static void transferMoney(Account from, Account to, BigDecimal amount) {
        Session session = HibernateUtil.getSessionFactory().openSession();
        Transaction tx = null;

        try {
            tx = session.beginTransaction();

            Account fromDb = session.get(
                    Account.class,
                    from.getId(),
                    LockMode.PESSIMISTIC_WRITE
            );

            // simulacija kašnjenja
            Thread.sleep(2000);

            Account toDb = session.get(
                    Account.class,
                    to.getId(),
                    LockMode.PESSIMISTIC_WRITE
            );

            fromDb.setBalance(fromDb.getBalance().subtract(amount));
            toDb.setBalance(toDb.getBalance().add(amount));

            session.update(fromDb);
            session.update(toDb);

            tx.commit();
            System.out.println("Transfer uspješan: " + amount);

        } catch (Exception e) {
            if (tx != null) tx.rollback();
            System.err.println("Deadlock detektiran!");
            e.printStackTrace();
        } finally {
            session.close();
        }
    }

}