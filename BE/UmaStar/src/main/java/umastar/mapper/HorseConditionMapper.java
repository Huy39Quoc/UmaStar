package umastar.mapper;

import org.springframework.stereotype.Component;
import umastar.dto.request.CreateHorseConditionRequest;
import umastar.dto.response.HorseConditionResponse;
import umastar.entity.Horse;
import umastar.entity.HorseConditionLog;
import umastar.entity.Trip;
import umastar.entity.User;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Chuyển đổi Entity ↔ DTO cho nhật ký sức khỏe ngựa. Mọi kiểm tra nghiệp vụ do service làm trước khi gọi vào đây. */
@Component
public class HorseConditionMapper {

    public HorseConditionLog toNewLog(Trip trip, Horse horse, User recorder, Instant recordedAt, CreateHorseConditionRequest request) {
        HorseConditionLog log = new HorseConditionLog();
        log.setTrip(trip);
        log.setHorse(horse);
        log.setStage(request.stage());
        log.setCondition(request.condition());
        log.setNote(request.note());
        log.setPhotoUrls(new ArrayList<>(request.photoUrls()));
        log.setRecordedBy(recorder);
        log.setRecordedAt(recordedAt);
        return log;
    }

    public HorseConditionResponse toResponse(HorseConditionLog log) {
        Horse horse = log.getHorse();
        User recorder = log.getRecordedBy();
        List<String> photos = List.copyOf(log.getPhotoUrls());
        return new HorseConditionResponse(
                log.getId(),
                log.getTrip().getId(),
                horse.getId(),
                horse.getName(),
                horse.getMicrochipNo(),
                log.getStage(),
                log.getCondition(),
                log.getNote(),
                photos,
                recorder.getId(),
                recorder.getFullName(),
                log.getRecordedAt());
    }
}
