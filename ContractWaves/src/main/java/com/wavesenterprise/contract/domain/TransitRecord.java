package com.wavesenterprise.contract.domain;

import java.io.Serializable;

/**
 * Запись транзита отправления — фиксируется в каждой точке.
 */
public class TransitRecord implements Serializable {
    private String employee; // blockchain address сотрудника, обработавшего отправление
    private String trackNumber;
    private double weight;
    private long timestamp; // ms
    private String note;

    public TransitRecord() {}

    public TransitRecord(String employee, String trackNumber, double weight, long timestamp, String note) {
        this.employee = employee;
        this.trackNumber = trackNumber;
        this.weight = weight;
        this.timestamp = timestamp;
        this.note = note;
    }

    public String getEmployee() { return employee; }
    public void setEmployee(String employee) { this.employee = employee; }

    public String getTrackNumber() { return trackNumber; }
    public void setTrackNumber(String trackNumber) { this.trackNumber = trackNumber; }

    public double getWeight() { return weight; }
    public void setWeight(double weight) { this.weight = weight; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
}