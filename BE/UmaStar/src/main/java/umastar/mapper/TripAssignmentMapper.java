package umastar.mapper;

import org.springframework.stereotype.Component;
import umastar.dto.response.TripAssignmentResponse;
import umastar.entity.Trip;
import umastar.entity.TripAssignment;
import umastar.entity.User;
import umastar.enums.AssignmentRole;

import java.time.Instant;

/** Chuyển đổi Entity ↔ DTO cho phân công Tài xế / Escort. Mọi kiểm tra nghiệp vụ do service làm trước khi gọi vào đây. */
@Component
public class TripAssignmentMapper {

    /** Dựng phân công mới; chưa thêm vào danh sách phân công của chuyến (service làm việc đó). */
    public TripAssignment toNewAssignment(Trip trip, User user, AssignmentRole role, User assignedBy, Instant assignedAt) {
        TripAssignment assignment = new TripAssignment();
        assignment.setTrip(trip);
        assignment.setUser(user);
        assignment.setAssignmentRole(role);
        assignment.setAssignedBy(assignedBy);
        assignment.setAssignedAt(assignedAt);
        return assignment;
    }

    public TripAssignmentResponse toAssignmentResponse(TripAssignment assignment) {
        User user = assignment.getUser();
        User assignedBy = assignment.getAssignedBy();
        return new TripAssignmentResponse(
                assignment.getId(),
                user.getId(),
                user.getFullName(),
                user.getPhone(),
                assignment.getAssignmentRole(),
                assignedBy == null ? null : assignedBy.getFullName(),
                assignment.getAssignedAt()
        );
    }
}
