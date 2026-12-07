package cz.sportres.domain;

/** Požadovaný počet kusů jednoho vybavení v rámci rezervace. */
public record EquipmentOrder(Equipment equipment, int quantity) {
}
