package com.wavesenterprise.contract.domain;

import java.io.Serializable;

/**
 * Модель пользователя в контракте.
 * Содержит email (ключ), логин, пароль (для демонстрации), полное имя,
 * адрес, баланс в WEST, роль, идентификатор сотрудника (если есть),
 * и поле blockchainAddress — адрес аккаунта, вызвавшего регистрацию.
 */
public class User implements Serializable {

    private String email;
    private String login;
    private String password;
    private String fullName;
    private Address address;
    private double balance; // в WEST
    private Role role;
    private String employeeId; // например "RR346782"
    private String blockchainAddress; // адрес в блокчейне (caller)

    public User() {}

    public User(String email, String login, String password) {
        this.email = email;
        this.login = login;
        this.password = password;
        this.fullName = "";
        this.address = null;
        this.balance = 0.0;
        this.role = Role.USER;
        this.employeeId = null;
        this.blockchainAddress = null;
    }

    // getters / setters
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getLogin() { return login; }
    public void setLogin(String login) { this.login = login; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public Address getAddress() { return address; }
    public void setAddress(Address address) { this.address = address; }

    public double getBalance() { return balance; }
    public void setBalance(double balance) { this.balance = balance; }

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }

    public String getEmployeeId() { return employeeId; }
    public void setEmployeeId(String employeeId) { this.employeeId = employeeId; }

    public String getBlockchainAddress() { return blockchainAddress; }
    public void setBlockchainAddress(String blockchainAddress) { this.blockchainAddress = blockchainAddress; }
}