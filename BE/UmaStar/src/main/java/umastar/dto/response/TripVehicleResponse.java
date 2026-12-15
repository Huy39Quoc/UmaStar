package umastar.dto.response;

import umastar.enums.VehicleStatus;
import umastar.enums.VehicleType;

import java.util.UUID;

/** Tóm tắt phương tiện của một chuyến. */
public record TripVehicleResponse(UUID id, VehicleType vehicleType, String codeOrPlate, int capacityHorses,
                                  String carrierName, VehicleStatus status) {
}
