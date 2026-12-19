package umastar.service.impl;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import umastar.dto.response.MyTripDetailResponse;
import umastar.dto.response.MyTripSummaryResponse;
import umastar.dto.response.PageResponse;
import umastar.entity.OrderHorse;
import umastar.entity.Trip;
import umastar.entity.TripAssignment;
import umastar.enums.AssignmentRole;
import umastar.enums.TripStatus;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;
import umastar.mapper.MyTripMapper;
import umastar.repository.OrderHorseRepository;
import umastar.repository.TripAssignmentRepository;
import umastar.repository.TripRepository;
import umastar.service.MyTripService;
import umastar.util.PageableFactory;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class MyTripServiceImpl implements MyTripService {

    private final TripRepository tripRepository;
    private final TripAssignmentRepository assignmentRepository;
    private final OrderHorseRepository orderHorseRepository;
    private final MyTripMapper myTripMapper;

    public MyTripServiceImpl(TripRepository tripRepository,
                             TripAssignmentRepository assignmentRepository,
                             OrderHorseRepository orderHorseRepository,
                             MyTripMapper myTripMapper) {
        this.tripRepository = tripRepository;
        this.assignmentRepository = assignmentRepository;
        this.orderHorseRepository = orderHorseRepository;
        this.myTripMapper = myTripMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<MyTripSummaryResponse> getMyTrips(UUID userId, TripStatus status, Integer page, Integer size) {
        Pageable pageable = PageableFactory.of(page, size, null, Set.of(),
                Sort.by(Sort.Order.desc("plannedStart"), Sort.Order.desc("id")));
        Page<Trip> result = status == null
                ? tripRepository.findAssignedToUser(userId, pageable)
                : tripRepository.findAssignedToUserAndStatus(userId, status, pageable);

        // Vai trò của tôi và số ngựa được nạp một lần cho cả trang để không phát sinh truy vấn theo từng chuyến.
        List<Trip> trips = result.getContent();
        Map<UUID, AssignmentRole> myRoles = new HashMap<>();
        Map<UUID, Long> horseCounts = new HashMap<>();
        if (!trips.isEmpty()) {
            assignmentRepository.findByUserIdAndTripIdIn(userId, trips.stream().map(Trip::getId).toList())
                    .forEach(a -> myRoles.putIfAbsent(a.getTrip().getId(), a.getAssignmentRole()));
            orderHorseRepository.countHorsesByOrderIds(trips.stream().map(t -> t.getOrder().getId()).distinct().toList())
                    .forEach(c -> horseCounts.put(c.getOrderId(), c.getHorseCount()));
        }
        return PageResponse.from(result,
                trip -> myTripMapper.toSummary(trip, myRoles.get(trip.getId()), horseCounts.getOrDefault(trip.getOrder().getId(), 0L)));
    }

    @Override
    @Transactional(readOnly = true)
    public MyTripDetailResponse getMyTrip(UUID userId, UUID tripId) {
        Trip trip = tripRepository.findWithDetailsById(tripId).orElseThrow(() -> new AppException(ErrorCode.TRIP_NOT_FOUND));
        // Không được phân công thì coi như chuyến không tồn tại (404), không tiết lộ chuyến của người khác.
        TripAssignment mine = trip.getAssignments().stream()
                .filter(a -> a.getUser().getId().equals(userId))
                .findFirst()
                .orElseThrow(() -> new AppException(ErrorCode.TRIP_NOT_FOUND));
        List<OrderHorse> horses = orderHorseRepository.findByOrderId(trip.getOrder().getId());
        return myTripMapper.toDetail(trip, mine, horses);
    }
}
