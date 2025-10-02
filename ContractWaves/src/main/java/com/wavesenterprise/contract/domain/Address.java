package com.wavesenterprise.contract.domain;

import java.io.Serializable;

/**
 * Адресная сущность: индекс, город, улица, дом.
 */
public class Address implements Serializable {
    private String index;
    private String city;
    private String street;
    private String house;

    public Address() {}

    public Address(String index, String city, String street, String house) {
        this.index = index;
        this.city = city;
        this.street = street;
        this.house = house;
    }

    public String getIndex() { return index; }
    public void setIndex(String index) { this.index = index; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getStreet() { return street; }
    public void setStreet(String street) { this.street = street; }

    public String getHouse() { return house; }
    public void setHouse(String house) { this.house = house; }

    @Override
    public String toString() {
        return index + ", " + city + ", " + street + " " + house;
    }
}