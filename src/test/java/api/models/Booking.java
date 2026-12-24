package api.models;

/** Request body for POST /api/bookings. */
public record Booking(
        long tableId,
        String date,
        String time,
        int partySize,
        String guestName,
        String phone) {

    public Booking withDate(String newDate) {
        return new Booking(tableId, newDate, time, partySize, guestName, phone);
    }

    public Booking withTime(String newTime) {
        return new Booking(tableId, date, newTime, partySize, guestName, phone);
    }

    public Booking withPartySize(int newPartySize) {
        return new Booking(tableId, date, time, newPartySize, guestName, phone);
    }
}
