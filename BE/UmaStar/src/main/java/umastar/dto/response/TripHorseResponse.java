package umastar.dto.response;

import umastar.enums.HorseSex;

import java.util.UUID;

/** Con ngựa mà đội vận chuyển cần chăm sóc trên chuyến, kèm số chuồng và các ghi chú chăm sóc của đơn. */
public record TripHorseResponse(
        UUID horseId,
        String name,
        String microchipNo,
        String breed,
        HorseSex sex,
        String color,
        String stallNumber,
        String specialNote,
        String preTransportNote,
        String healthNotes) {
}
