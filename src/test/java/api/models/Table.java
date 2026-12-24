package api.models;

/** Request body for POST and PUT /api/tables. */
public record Table(String label, int seats, String area) {
}
