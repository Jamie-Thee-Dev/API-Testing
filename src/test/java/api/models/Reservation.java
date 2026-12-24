package api.models;

/** Request body for POST and PUT /api/reservations. */
public record Reservation(
        long tableId,
        String date,
        String time,
        int partySize,
        String guestName,
        String phone) {

    public Reservation withPartySize(int newPartySize) {
        return new Reservation(tableId, date, time, newPartySize, guestName, phone);
    }
}
