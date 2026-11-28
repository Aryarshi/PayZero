package com.demo.upimesh.model;

import jakarta.persistence.*;

/**
 * Registered user of PayZero.
 * vpa is unique (e.g. alice@payzero).
 * pin is stored as BCrypt hash.
 */
@Entity
@Table(name = "app_user")
public class User {

    @Id
    @Column(length = 64)
    private String vpa;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String phone;

    /** BCrypt hash of the 4-6 digit UPI PIN. */
    @Column(nullable = false)
    private String pinHash;

    /** Simulated bank account number (12 digits). */
    @Column(nullable = false)
    private String bankAccount;

    /** IFSC code of simulated bank. */
    @Column(nullable = false, length = 11)
    private String ifsc;

    /** FCM/push token for real-time notifications (optional). */
    @Column
    private String pushToken;

    public User() {}

    public User(String vpa, String name, String phone, String pinHash,
                String bankAccount, String ifsc) {
        this.vpa = vpa;
        this.name = name;
        this.phone = phone;
        this.pinHash = pinHash;
        this.bankAccount = bankAccount;
        this.ifsc = ifsc;
    }

    // Getters & setters
    public String getVpa()          { return vpa; }
    public void   setVpa(String v)  { this.vpa = v; }
    public String getName()         { return name; }
    public void   setName(String n) { this.name = n; }
    public String getPhone()        { return phone; }
    public void   setPhone(String p){ this.phone = p; }
    public String getPinHash()      { return pinHash; }
    public void   setPinHash(String h){ this.pinHash = h; }
    public String getBankAccount()  { return bankAccount; }
    public void   setBankAccount(String b){ this.bankAccount = b; }
    public String getIfsc()         { return ifsc; }
    public void   setIfsc(String i) { this.ifsc = i; }
    public String getPushToken()    { return pushToken; }
    public void   setPushToken(String t){ this.pushToken = t; }
}
