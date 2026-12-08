package cz.sportres.domain;

/** The requested quantity of one piece of equipment within a reservation. */
public record EquipmentOrder(Equipment equipment, int quantity) {
}
