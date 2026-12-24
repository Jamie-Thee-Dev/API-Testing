package com.selassies.table.apitests.support;

import java.util.Map;
import java.util.UUID;

/** Request bodies and unique values. Dates are in 2099 so the "no past dates" rule never trips. */
public final class TestData {

    public static final String FUTURE_DATE = "2099-06-01";
    public static final String EVENING = "19:30";
    public static final String GUEST_NAME = "Yaa Boateng";
    public static final String PHONE = "0209988776";

    private TestData() {
    }

    public static Map<String, Object> table(int seats) {
        return Map.of("label", "QA-" + shortId(), "seats", seats, "area", "Test area");
    }

    public static Map<String, Object> reservation(long tableId, String date, int partySize) {
        return Map.of("tableId", tableId, "date", date, "time", EVENING, "partySize", partySize,
                "guestName", GUEST_NAME, "phone", PHONE);
    }

    public static Map<String, Object> booking(long tableId, String time) {
        return Map.of("tableId", tableId, "date", FUTURE_DATE, "time", time, "partySize", 2,
                "guestName", GUEST_NAME, "phone", PHONE);
    }

    public static String newIdempotencyKey() {
        return UUID.randomUUID().toString();
    }

    private static String shortId() {
        return UUID.randomUUID().toString().substring(0, 8);
    }
}
