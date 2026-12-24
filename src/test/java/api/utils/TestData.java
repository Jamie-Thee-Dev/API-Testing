package api.utils;

import api.models.Booking;
import api.models.Reservation;
import api.models.Table;

import java.util.UUID;

/** Valid request bodies and unique values. Dates are in 2099 so "no past dates" never trips. */
public final class TestData {

    public static final String FUTURE_DATE = "2099-06-01";
    public static final String EVENING = "19:30";
    public static final String GUEST_NAME = "Yaa Boateng";
    public static final String PHONE = "0209988776";
    public static final String TEST_AREA = "Test area";

    private TestData() {
    }

    public static Table table(int seats) {
        return new Table("QA-" + UUID.randomUUID().toString().substring(0, 8), seats, TEST_AREA);
    }

    public static Reservation reservation(long tableId, String date) {
        return new Reservation(tableId, date, EVENING, 2, GUEST_NAME, PHONE);
    }

    public static Booking booking(long tableId) {
        return new Booking(tableId, FUTURE_DATE, EVENING, 2, GUEST_NAME, PHONE);
    }

    public static String newIdempotencyKey() {
        return UUID.randomUUID().toString();
    }
}
