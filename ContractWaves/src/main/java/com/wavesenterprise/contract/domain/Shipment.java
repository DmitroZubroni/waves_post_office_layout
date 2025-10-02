package com.wavesenterprise.contract.domain;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Сущность почтового отправления.
 * - trackNumber генерируется автоматически в контракте
 * - sender/recipient — email пользователей (ключи в userMapping)
 * - класс, вес, объявленная ценность, итоговая стоимость и т.п.
 * - history — список TransitRecord
 * - поля для возможности отказа от получения
 */
public class Shipment implements Serializable {
    private String trackNumber;
    private String sender; // email
    private String recipient; // email
    private String type; // letter, banderole, parcel
    private int clazz; // 1,2,3
    private int deliveryDays;
    private double costPerKg;
    private double weight;
    private double declaredValue;
    private double totalCost;
    private Address addressFrom;
    private Address addressTo;
    private List<TransitRecord> history;
    private boolean refused;
    private String refusedBy;
    private String refuseReason;

    public Shipment() {
        this.history = new ArrayList<>();
        this.refused = false;
    }

    // getters / setters
    public String getTrackNumber() { return trackNumber; }
    public void setTrackNumber(String trackNumber) { this.trackNumber = trackNumber; }

    public String getSender() { return sender; }
    public void setSender(String sender) { this.sender = sender; }

    public String getRecipient() { return recipient; }
    public void setRecipient(String recipient) { this.recipient = recipient; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public int getClazz() { return clazz; }
    public void setClazz(int clazz) { this.clazz = clazz; }

    public int getDeliveryDays() { return deliveryDays; }
    public void setDeliveryDays(int deliveryDays) { this.deliveryDays = deliveryDays; }

    public double getCostPerKg() { return costPerKg; }
    public void setCostPerKg(double costPerKg) { this.costPerKg = costPerKg; }

    public double getWeight() { return weight; }
    public void setWeight(double weight) { this.weight = weight; }

    public double getDeclaredValue() { return declaredValue; }
    public void setDeclaredValue(double declaredValue) { this.declaredValue = declaredValue; }

    public double getTotalCost() { return totalCost; }
    public void setTotalCost(double totalCost) { this.totalCost = totalCost; }

    public Address getAddressFrom() { return addressFrom; }
    public void setAddressFrom(Address addressFrom) { this.addressFrom = addressFrom; }

    public Address getAddressTo() { return addressTo; }
    public void setAddressTo(Address addressTo) { this.addressTo = addressTo; }

    public List<TransitRecord> getHistory() { return history; }
    public void addTransitRecord(TransitRecord r) { this.history.add(r); }

    public boolean isRefused() { return refused; }
    public void setRefused(boolean refused) { this.refused = refused; }

    public String getRefusedBy() { return refusedBy; }
    public void setRefusedBy(String refusedBy) { this.refusedBy = refusedBy; }

    public String getRefuseReason() { return refuseReason; }
    public void setRefuseReason(String refuseReason) { this.refuseReason = refuseReason; }
}