package umastar.mapper;

import org.springframework.stereotype.Component;
import umastar.dto.request.CreateHorseRequest;
import umastar.dto.request.UpdateHorseRequest;
import umastar.dto.response.HorseResponse;
import umastar.entity.Customer;
import umastar.entity.Horse;

/** Chuyển đổi Entity ↔ DTO cho ngựa đua. */
@Component
public class HorseMapper {

    public HorseResponse toHorseResponse(Horse horse) {
        Customer owner = horse.getCustomer();
        return new HorseResponse(
                horse.getId(),
                owner.getId(),
                owner.getOrganizationName(),
                horse.getName(),
                horse.getMicrochipNo(),
                horse.getPassportNo(),
                horse.getBreed(),
                horse.getSex(),
                horse.getBirthDate(),
                horse.getColor(),
                horse.getWeightKg(),
                horse.getHealthNotes(),
                horse.getCreatedAt(),
                horse.getUpdatedAt()
        );
    }

    public Horse toNewHorse(CreateHorseRequest request, Customer owner) {
        Horse horse = new Horse();
        horse.setCustomer(owner);
        horse.setName(request.name());
        horse.setMicrochipNo(request.microchipNo());
        horse.setPassportNo(request.passportNo());
        horse.setBreed(request.breed());
        horse.setSex(request.sex());
        horse.setBirthDate(request.birthDate());
        horse.setColor(request.color());
        horse.setWeightKg(request.weightKg());
        horse.setHealthNotes(request.healthNotes());
        return horse;
    }

    /** Ghi đè toàn bộ thông tin mô tả; chủ sở hữu không bao giờ đổi. */
    public void updateHorse(Horse horse, UpdateHorseRequest request) {
        horse.setName(request.name());
        horse.setMicrochipNo(request.microchipNo());
        horse.setPassportNo(request.passportNo());
        horse.setBreed(request.breed());
        horse.setSex(request.sex());
        horse.setBirthDate(request.birthDate());
        horse.setColor(request.color());
        horse.setWeightKg(request.weightKg());
        horse.setHealthNotes(request.healthNotes());
    }
}
