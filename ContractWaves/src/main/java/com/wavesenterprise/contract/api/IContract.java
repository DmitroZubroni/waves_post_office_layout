package com.wavesenterprise.contract.api;

import com.wavesenterprise.contract.domain.User;
import com.wavesenterprise.contract.domain.Shipment;
import com.wavesenterprise.contract.domain.TransitRecord;
import com.wavesenterprise.contract.domain.Transfer;
import com.wavesenterprise.sdk.contract.api.annotation.*;

import java.util.List;

/**
 * Интерфейс контрактных действий для "Почта-сервиса".
 * Все методы помечены аннотациями Waves Enterprise SDK.
 */
public interface IContract {

    @ContractInit
    void init();

    @ContractAction
    void addUser(@InvokeParam(name = "addUser") User user);

    @ContractAction
    void registerUser(@InvokeParam(name = "user") User user);

    @ContractAction
    void createShipment(@InvokeParam(name = "shipment") Shipment shipment);

    @ContractAction
    void addTransit(@InvokeParam(name = "track") String trackNumber, @InvokeParam(name = "record") TransitRecord record);

    @ContractAction
    void createTransfer(@InvokeParam(name = "transfer") Transfer transfer);

    @ContractAction
    void acceptTransfer(@InvokeParam(name = "transferId") String transferId);

    @ContractAction
    void cancelTransfer(@InvokeParam(name = "transferId") String transferId);

    @ContractAction
    Shipment getShipment(@InvokeParam(name = "track") String track);

    @ContractAction
    List<String> getAllShipments();

    @ContractAction
    void refuseShipment(@InvokeParam(name = "track") String track, @InvokeParam(name = "reason") String reason);

    class Keys {
        public static final String USER_MAPPING_PREFIX = "USERS";
        public static final String CONTRACT_Creator = "CONTRACT_Creator";

        public static final String SHIPMENT_MAPPING_PREFIX = "SHIPMENTS";
        public static final String TRANSFER_MAPPING_PREFIX = "TRANSFERS";
        public static final String DAILY_COUNTER = "DAILY_COUNTER_"; // + date
    }
}