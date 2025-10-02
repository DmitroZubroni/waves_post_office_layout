package com.wavesenterprise.contract.app;

import com.wavesenterprise.contract.api.*;
import com.wavesenterprise.contract.domain.*;

import com.wavesenterprise.sdk.contract.api.annotation.ContractHandler;
import com.wavesenterprise.sdk.contract.api.domain.ContractCall;
import com.wavesenterprise.sdk.contract.api.state.ContractState;
import com.wavesenterprise.sdk.contract.api.state.mapping.Mapping;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import static com.wavesenterprise.contract.api.IContract.Keys.*;

/**
 * Реализация контрактной логики "Почта-сервис".
 *
 * Основные моменты:
 * - Инициализация стартовых пользователей (админ, 2 сотрудника, 1 обычный пользователь)
 * - Регистрация пользователей (registerUser) привязывает blockchain caller к User
 * - createShipment: проверка веса, расчет стоимости (по классу и весу), генерация трек-номера,
 *   списание средств отправителя, сохранение shipment и индексирование трека
 * - addTransit: добавление транзитной записи (только для сотрудников/админа)
 * - createTransfer / acceptTransfer / cancelTransfer: логика переводов с "резервированием" суммы
 * - getShipment / getAllShipments / refuseShipment: вспомогательные действия
 *
 * Примечание: 1 день логики задания = 5 секунд реального времени (используется при проверке lifetime переводов)
 */
@ContractHandler
public class Contract implements IContract {

    private final ContractState contractState;
    private final ContractCall call;
    private final Mapping<User> userMapping;
    private final Mapping<Shipment> shipmentMapping;
    private final Mapping<Transfer> transferMapping;

    // ключ для хранения списка треков (CSV) — упрощённо
    private static final String SHIPMENTS_INDEX_KEY = "SHIPMENTS_INDEX";

    public Contract(ContractState contractState, ContractCall call) {
        this.contractState = contractState;
        this.call = call;
        this.userMapping = contractState.getMapping(User.class, USER_MAPPING_PREFIX);
        this.shipmentMapping = contractState.getMapping(Shipment.class, SHIPMENT_MAPPING_PREFIX);
        this.transferMapping = contractState.getMapping(Transfer.class, TRANSFER_MAPPING_PREFIX);
    }

    /**
     * Инициализация контракта — создаёт стартовые аккаунты из ТЗ.
     * Администратор -> caller, остальные демо-адреса заданы строками (можно перезаписать при регистрации).
     */
    @Override
    public void init() {
        contractState.put(CONTRACT_Creator, call.getCaller());

        // Администратор (привязан к caller, который вызвал init)
        User admin = new User("admin@confident", "admin", "adminpass");
        admin.setFullName("Семенов Семен Семенович");
        admin.setBalance(50.0);
        admin.setRole(Role.ADMIN);
        admin.setBlockchainAddress(call.getCaller());
        userMapping.put(admin.getEmail(), admin);
        contractState.put("ADDR_" + admin.getBlockchainAddress(), admin.getEmail());

        // Сотрудник в Ростове-на-Дону (центральное отделение)
        User emp1 = new User("petrov@rostov", "petrov", "pass1");
        emp1.setFullName("Петров Петр Петрович");
        emp1.setBalance(50.0);
        emp1.setRole(Role.EMPLOYEE);
        emp1.setEmployeeId("RR344000");
        emp1.setBlockchainAddress("RR_EMP_PETROV"); // демонстрационный адрес сотрудника
        userMapping.put(emp1.getEmail(), emp1);
        contractState.put("ADDR_" + emp1.getBlockchainAddress(), emp1.getEmail());

        // Сотрудник в Таганроге (центральное отделение)
        User emp2 = new User("antonov@taganrog", "antonov", "pass2");
        emp2.setFullName("Антонов Антон Антонович");
        emp2.setBalance(50.0);
        emp2.setRole(Role.EMPLOYEE);
        emp2.setEmployeeId("RR347900");
        emp2.setBlockchainAddress("RR_EMP_ANTONOV");
        userMapping.put(emp2.getEmail(), emp2);
        contractState.put("ADDR_" + emp2.getBlockchainAddress(), emp2.getEmail());

        // Обычный пользователь
        User simple = new User("yuriev@user", "yuriev", "pass3");
        simple.setFullName("Юрьев Юрий Юрьевич");
        simple.setBalance(50.0);
        simple.setRole(Role.USER);
        simple.setBlockchainAddress("RR_USER_YURIEV");
        userMapping.put(simple.getEmail(), simple);
        contractState.put("ADDR_" + simple.getBlockchainAddress(), simple.getEmail());

        // Инициируем пустой индекс отправлений
        contractState.put(SHIPMENTS_INDEX_KEY, "");
    }

    @Override
    public void addUser(User user) {
        // Добавить пользователя вручную (админ может вызвать)
        userMapping.put(user.getEmail(), user);
        if (user.getBlockchainAddress() != null) {
            contractState.put("ADDR_" + user.getBlockchainAddress(), user.getEmail());
        }
    }

    @Override
    public void registerUser(User user) {
        // Регистрация: привязываем caller к user, роль по умолчанию USER
        String caller = call.getCaller();
        if (user.getRole() == null) user.setRole(Role.USER);
        user.setBlockchainAddress(caller);
        // если баланс не задан, оставляем 0.0
        userMapping.put(user.getEmail(), user);
        contractState.put("ADDR_" + caller, user.getEmail());
    }

    /**
     * Создание отправления.
     * - Проверка веса <= 10 кг
     * - Установка класса (по умолчанию 3)
     * - Расчет стоимости и сроков (таблица 5)
     * - Генерация трек-номера: RR + DDMMYYYY + dailyCounter(3 digits) + fromIndex + toIndex
     * - Списание средств с отправителя (если достаточно)
     * - Сохранение отправления и добавление трека в индекс
     */
    @Override
    public void createShipment(Shipment shipment) {
        String caller = call.getCaller();
        User callerUser = getUserByCaller(caller);
        if (callerUser == null) throw new RuntimeException("Caller не зарегистрирован в системе");

        // Ограничение по весу
        if (shipment.getWeight() > 10.0) {
            throw new RuntimeException("Вес не может превышать 10 кг");
        }

        int clazz = shipment.getClazz() == 0 ? 3 : shipment.getClazz();
        shipment.setClazz(clazz);

        double costPerKg;
        int days;
        if (clazz == 1) { days = 5; costPerKg = 0.5; }
        else if (clazz == 2) { days = 10; costPerKg = 0.3; }
        else { days = 15; costPerKg = 0.1; }
        shipment.setDeliveryDays(days);
        shipment.setCostPerKg(costPerKg);

        double declared = shipment.getDeclaredValue();
        double total = costPerKg * shipment.getWeight() + declared * 0.1;
        shipment.setTotalCost(total);

        // Найти отправителя в userMapping
        User sender = userMapping.get(shipment.getSender());
        if (sender == null) throw new RuntimeException("Отправитель не зарегистрирован");

        // Проверка прав: если caller не совпадает с адресом отправителя, то он должен быть сотрудником или админом
        if (!caller.equals(sender.getBlockchainAddress())) {
            if (!(callerUser.getRole() == Role.EMPLOYEE || callerUser.getRole() == Role.ADMIN)) {
                throw new RuntimeException("Нет прав создавать отправление от имени другого пользователя");
            }
        }

        // Проверка баланса
        if (sender.getBalance() < total) throw new RuntimeException("Недостаточно средств на счёте отправителя");

        // Генерация трек-номера
        LocalDate today = LocalDate.now();
        String date = today.format(DateTimeFormatter.ofPattern("ddMMyyyy"));
        String key = DAILY_COUNTER + date;
        Integer counter = contractState.get(key, Integer.class);
        if (counter == null) counter = 0;
        counter += 1;
        contractState.put(key, counter);

        String fromIndex = shipment.getAddressFrom() != null ? shipment.getAddressFrom().getIndex() : "000000";
        String toIndex = shipment.getAddressTo() != null ? shipment.getAddressTo().getIndex() : "000000";
        String track = "RR" + date + String.format("%03d", counter) + fromIndex + toIndex;
        shipment.setTrackNumber(track);

        // Списание средств (итоговая стоимость)
        sender.setBalance(sender.getBalance() - total);
        userMapping.put(sender.getEmail(), sender);

        // Сохранение отправления и индексирование
        shipmentMapping.put(track, shipment);
        addTrackToIndex(track);
    }

    /**
     * Добавление транзитной записи.
     * Доступно только сотруднику (EMPLOYEE) или админу (ADMIN).
     */
    @Override
    public void addTransit(String trackNumber, TransitRecord record) {
        String caller = call.getCaller();
        User callerUser = getUserByCaller(caller);
        if (callerUser == null) throw new RuntimeException("Caller не зарегистрирован");
        if (!(callerUser.getRole() == Role.EMPLOYEE || callerUser.getRole() == Role.ADMIN)) {
            throw new RuntimeException("Только сотрудник или администратор может добавлять транзитные записи");
        }

        Shipment s = shipmentMapping.get(trackNumber);
        if (s == null) throw new RuntimeException("Отправление не найдено: " + trackNumber);
        s.addTransitRecord(record);
        shipmentMapping.put(trackNumber, s);
    }

    /**
     * Создание денежного перевода.
     * - Резервируем средства сразу (списываем с баланса отправителя).
     * - Перевод хранится в mapping TRANSFERS до принятия/отмены.
     */
    @Override
    public void createTransfer(Transfer transfer) {
        User sender = userMapping.get(transfer.getSender());
        if (sender == null) throw new RuntimeException("Отправитель не найден");
        if (sender.getBalance() < transfer.getAmount()) throw new RuntimeException("Недостаточно средств для перевода");

        // Списание (резервирование)
        sender.setBalance(sender.getBalance() - transfer.getAmount());
        userMapping.put(sender.getEmail(), sender);

        transferMapping.put(transfer.getId(), transfer);
    }

    /**
     * Принятие денежного перевода.
     * - Проверяется, что не истёк lifetime (1 день = 5 секунд)
     * - Только получатель (caller) может принять перевод
     */
    @Override
    public void acceptTransfer(String transferId) {
        Transfer t = transferMapping.get(transferId);
        if (t == null) throw new RuntimeException("Перевод не найден");
        if (t.isAccepted()) throw new RuntimeException("Перевод уже принят");
        if (t.isCancelled()) throw new RuntimeException("Перевод отменён");

        long now = System.currentTimeMillis();
        long expiry = t.getCreatedAt() + (long) t.getLifetimeDays() * 5_000L; // 1день = 5000ms
        if (now > expiry) throw new RuntimeException("Перевод истёк");

        String caller = call.getCaller();
        User callerUser = getUserByCaller(caller);
        if (callerUser == null) throw new RuntimeException("Caller не зарегистрирован");
        // Проверка: caller должен быть получателем
        if (!callerUser.getBlockchainAddress().equals(t.getRecipient())) {
            throw new RuntimeException("Только получатель может принять перевод");
        }

        User recipient = userMapping.get(t.getRecipient());
        if (recipient == null) throw new RuntimeException("Получатель не найден");
        recipient.setBalance(recipient.getBalance() + t.getAmount());
        userMapping.put(recipient.getEmail(), recipient);

        t.accept();
        transferMapping.put(transferId, t);
    }

    /**
     * Отмена денежного перевода.
     * - Разрешено отправителю или администратору до принятия перевода.
     * - Возврат средств отправителю.
     */
    @Override
    public void cancelTransfer(String transferId) {
        Transfer t = transferMapping.get(transferId);
        if (t == null) throw new RuntimeException("Перевод не найден");
        if (t.isAccepted()) throw new RuntimeException("Перевод уже принят");
        if (t.isCancelled()) throw new RuntimeException("Перевод уже отменён");

        String caller = call.getCaller();
        User callerUser = getUserByCaller(caller);
        if (callerUser == null) throw new RuntimeException("Caller не зарегистрирован");
        if (!(caller.equals(t.getSender()) || callerUser.getRole() == Role.ADMIN)) {
            throw new RuntimeException("Нет прав отменить перевод");
        }

        User sender = userMapping.get(t.getSender());
        if (sender != null) {
            sender.setBalance(sender.getBalance() + t.getAmount());
            userMapping.put(sender.getEmail(), sender);
        }

        t.cancel();
        transferMapping.put(transferId, t);
    }

    /**
     * Получить отправление по треку.
     */
    @Override
    public Shipment getShipment(String track) {
        Shipment s = shipmentMapping.get(track);
        if (s == null) throw new RuntimeException("Отправление не найдено");
        return s;
    }

    /**
     * Получить список всех трек-номеров (возвращает список строк).
     * (реализовано как CSV в state для простоты)
     */
    @Override
    public List<String> getAllShipments() {
        String csv = contractState.get(SHIPMENTS_INDEX_KEY, String.class);
        List<String> res = new ArrayList<>();
        if (csv == null || csv.isEmpty()) return res;
        for (String t : csv.split(",")) {
            if (!t.trim().isEmpty()) res.add(t.trim());
        }
        return res;
    }

    /**
     * Отказ от получения отправления — может выполнить получатель или админ.
     */
    @Override
    public void refuseShipment(String track, String reason) {
        String caller = call.getCaller();
        User callerUser = getUserByCaller(caller);
        if (callerUser == null) throw new RuntimeException("Caller не зарегистрирован");

        Shipment s = shipmentMapping.get(track);
        if (s == null) throw new RuntimeException("Отправление не найдено");

        // Только получатель (caller == recipient) или админ может отказаться
        if (!(caller.equals(getBlockchainAddressByEmail(s.getRecipient())) || callerUser.getRole() == Role.ADMIN)) {
            throw new RuntimeException("Нет прав отказать от получения");
        }

        s.setRefused(true);
        s.setRefusedBy(caller);
        s.setRefuseReason(reason);
        shipmentMapping.put(track, s);
    }

    // ----------------- Вспомогательные приватные методы -----------------

    // Получить User по caller (ищем опосредованно: contractState "ADDR_<caller>" -> email -> user)
    private User getUserByCaller(String caller) {
        String email = contractState.get("ADDR_" + caller, String.class);
        if (email != null) return userMapping.get(email);
        return null;
    }

    // Вернуть blockchainAddress пользователя по email (если задан)
    private String getBlockchainAddressByEmail(String email) {
        User u = userMapping.get(email);
        return u != null ? u.getBlockchainAddress() : null;
    }

    // Добавить трек в CSV-индекс (упрощённый индекс всех отправлений)
    private void addTrackToIndex(String track) {
        String csv = contractState.get(SHIPMENTS_INDEX_KEY, String.class);
        if (csv == null) csv = "";
        if (csv.isEmpty()) csv = track;
        else csv = csv + "," + track;
        contractState.put(SHIPMENTS_INDEX_KEY, csv);
    }
}