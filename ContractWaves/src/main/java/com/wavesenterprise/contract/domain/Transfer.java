package com.wavesenterprise.contract.domain;

import java.io.Serializable;

/**
 * Денежный перевод между пользователями.
 * Поля:
 *  - id: уникальный идентификатор перевода (строка)
 *  - sender: email отправителя (ключ в userMapping)
 *  - recipient: email получателя
 *  - amount: сумма в WEST
 *  - lifetimeDays: целые дни (1 день = 5 секунд реального времени)
 *  - createdAt: время создания в ms
 *  - accepted / cancelled: статусы
 */
public class Transfer implements Serializable {
    private String id;
    private String sender;
    private String recipient;
    private double amount;
    private int lifetimeDays;
    private long createdAt;
    private boolean accepted;
    private boolean cancelled;

    public Transfer() {}

    public Transfer(String id, String sender, String recipient, double amount, int lifetimeDays, long createdAt) {
        this.id = id;
        this.sender = sender;
        this.recipient = recipient;
        this.amount = amount;
        this.lifetimeDays = lifetimeDays;
        this.createdAt = createdAt;
        this.accepted = false;
        this.cancelled = false;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getSender() { return sender; }
    public void setSender(String sender) { this.sender = sender; }

    public String getRecipient() { return recipient; }
    public void setRecipient(String recipient) { this.recipient = recipient; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public int getLifetimeDays() { return lifetimeDays; }
    public void setLifetimeDays(int lifetimeDays) { this.lifetimeDays = lifetimeDays; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public boolean isAccepted() { return accepted; }
    public void accept() { this.accepted = true; }

    public boolean isCancelled() { return cancelled; }
    public void cancel() { this.cancelled = true; }
}