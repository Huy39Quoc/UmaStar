package umastar.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import umastar.dto.request.ReorderStopsRequest;
import umastar.dto.request.TripStopRequest;
import umastar.dto.response.TripStopResponse;
import umastar.entity.City;
import umastar.entity.Trip;
import umastar.entity.TripStop;
import umastar.enums.StopType;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;
import umastar.mapper.TripStopMapper;
import umastar.repository.CityRepository;
import umastar.repository.TripRepository;
import umastar.service.TripStopService;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class TripStopServiceImpl implements TripStopService {

    private final TripRepository tripRepository;
    private final CityRepository cityRepository;
    private final TripStopMapper tripStopMapper;

    public TripStopServiceImpl(TripRepository tripRepository, CityRepository cityRepository, TripStopMapper tripStopMapper) {
        this.tripRepository = tripRepository;
        this.cityRepository = cityRepository;
        this.tripStopMapper = tripStopMapper;
    }

    @Override
    @Transactional
    public List<TripStopResponse> addStop(UUID coordinatorId, UUID tripId, TripStopRequest request) {
        Trip trip = findEditableTrip(coordinatorId, tripId);
        City city = resolveCity(request.cityId());
        validateCoordinates(request);

        List<TripStop> current = sortedStops(trip);
        int position = resolveInsertPosition(request, current);
        TripStop created = tripStopMapper.toNewStop(request, trip, city);
        List<TripStop> ordered = new ArrayList<>(current);
        ordered.add(position - 1, created);
        validateStops(trip, ordered);

        if (position <= current.size()) {
            moveOutOfTheWay(trip, current);
        }
        trip.getStops().add(created);
        TripServiceImpl.clearConfirmation(trip);
        Trip saved = renumber(trip, ordered);
        return toResponses(sortedStops(saved));
    }

    @Override
    @Transactional
    public List<TripStopResponse> updateStop(UUID coordinatorId, UUID tripId, UUID stopId, TripStopRequest request) {
        Trip trip = findEditableTrip(coordinatorId, tripId);
        City city = resolveCity(request.cityId());
        validateCoordinates(request);

        List<TripStop> ordered = sortedStops(trip);
        TripStop stop = findStop(ordered, stopId);
        // Kiểm tra trên bản sao đã áp dụng thay đổi, rồi mới ghi vào entity thật để lỗi thì không đổi dở.
        TripStop preview = tripStopMapper.toNewStop(request, trip, city);
        preview.setId(stop.getId());
        preview.setSequenceNo(stop.getSequenceNo());
        List<TripStop> candidate = new ArrayList<>(ordered);
        candidate.set(candidate.indexOf(stop), preview);
        validateStops(trip, candidate);

        tripStopMapper.applyStop(stop, request, city);
        TripServiceImpl.clearConfirmation(trip);
        Trip saved = tripRepository.saveAndFlush(trip);
        return toResponses(sortedStops(saved));
    }

    @Override
    @Transactional
    public List<TripStopResponse> deleteStop(UUID coordinatorId, UUID tripId, UUID stopId) {
        Trip trip = findEditableTrip(coordinatorId, tripId);
        List<TripStop> current = sortedStops(trip);
        TripStop stop = findStop(current, stopId);

        List<TripStop> remaining = new ArrayList<>(current);
        remaining.remove(stop);
        // Xóa và flush orphan trước khi đánh số lại để DELETE chạy trước UPDATE, tránh đụng uk_trip_stop_seq.
        trip.getStops().remove(stop);
        TripServiceImpl.clearConfirmation(trip);
        Trip saved = tripRepository.saveAndFlush(trip);
        if (!remaining.isEmpty()) {
            List<TripStop> savedRemaining = sortedStops(saved);
            moveOutOfTheWay(saved, savedRemaining);
            saved = renumber(saved, savedRemaining);
        }
        return toResponses(sortedStops(saved));
    }

    /**
     * Mỗi phần tử có thể kèm giờ mới; việc kiểm tra chạy trên bản sao mang thứ tự và giờ mới, chỉ khi hợp lệ mới ghi vào entity thật.
     */
    @Override
    @Transactional
    public List<TripStopResponse> reorderStops(UUID coordinatorId, UUID tripId, ReorderStopsRequest request) {
        Trip trip = findEditableTrip(coordinatorId, tripId);
        List<TripStop> current = sortedStops(trip);
        Map<UUID, TripStop> byId = new LinkedHashMap<>();
        for (TripStop stop : current) {
            byId.put(stop.getId(), stop);
        }
        List<UUID> requestedIds = request.stops().stream().map(ReorderStopsRequest.Item::stopId).toList();
        if (new HashSet<>(requestedIds).size() != requestedIds.size() || !new HashSet<>(requestedIds).equals(byId.keySet())) {
            throw new AppException(ErrorCode.TRIP_STOP_INVALID, "Danh sách phải liệt kê đúng một lần mọi điểm dừng hiện có của chuyến");
        }

        List<TripStop> ordered = new ArrayList<>();
        List<TripStop> previews = new ArrayList<>();
        for (ReorderStopsRequest.Item item : request.stops()) {
            TripStop stop = byId.get(item.stopId());
            ordered.add(stop);
            previews.add(preview(stop, item));
        }
        validateStops(trip, previews);

        for (int i = 0; i < ordered.size(); i++) {
            ordered.get(i).setPlannedArrival(previews.get(i).getPlannedArrival());
            ordered.get(i).setPlannedDeparture(previews.get(i).getPlannedDeparture());
        }
        TripServiceImpl.clearConfirmation(trip);
        moveOutOfTheWay(trip, current);
        Trip saved = renumber(trip, ordered);
        return toResponses(sortedStops(saved));
    }

    /** Bản sao nhẹ của điểm dừng mang giờ mới (nếu có) để kiểm tra trước khi ghi. */
    private static TripStop preview(TripStop stop, ReorderStopsRequest.Item item) {
        TripStop copy = new TripStop();
        copy.setStopType(stop.getStopType());
        copy.setCustomTypeName(stop.getCustomTypeName());
        copy.setLocationName(stop.getLocationName());
        copy.setPlannedArrival(item.plannedArrival() != null ? item.plannedArrival() : stop.getPlannedArrival());
        copy.setPlannedDeparture(item.plannedDeparture() != null ? item.plannedDeparture() : stop.getPlannedDeparture());
        return copy;
    }

    // ===================== kiểm tra =====================

    private Trip findEditableTrip(UUID coordinatorId, UUID tripId) {
        Trip trip = tripRepository.findWithDetailsById(tripId).orElseThrow(() -> new AppException(ErrorCode.TRIP_NOT_FOUND));
        TripServiceImpl.requireAssignedCoordinator(trip.getOrder(), coordinatorId);
        TripServiceImpl.requirePlannedTrip(trip);
        return trip;
    }

    private City resolveCity(UUID cityId) {
        if (cityId == null) {
            return null;
        }
        City city = cityRepository.findById(cityId).orElseThrow(() -> new AppException(ErrorCode.CITY_NOT_FOUND));
        if (!city.isActive()) {
            throw new AppException(ErrorCode.CITY_NOT_FOUND, "Thành phố này hiện không còn hoạt động");
        }
        return city;
    }

    private static void validateCoordinates(TripStopRequest request) {
        if ((request.latitude() == null) != (request.longitude() == null)) {
            throw invalid("Vui lòng nhập đủ cả vĩ độ và kinh độ");
        }
    }

    private static int resolveInsertPosition(TripStopRequest request, List<TripStop> current) {
        int count = current.size();
        if (request.sequenceNo() != null) {
            if (request.sequenceNo() > count + 1) {
                throw invalid("Số thứ tự điểm dừng phải từ 1 đến " + (count + 1));
            }
            return request.sequenceNo();
        }
        return switch (request.stopType()) {
            case ORIGIN -> 1;
            case DESTINATION -> count + 1;
            default -> !current.isEmpty() && current.get(count - 1).getStopType() == StopType.DESTINATION ? count : count + 1;
        };
    }

    /**
     * Kiểm tra toàn bộ danh sách điểm dừng theo thứ tự đã định: OTHER có tên loại; ORIGIN chỉ một điểm và ở đầu; DESTINATION chỉ một điểm
     * và ở cuối; giờ đến dự kiến nằm trong khoảng chuyến và tăng dần; giờ rời (nếu có) không trước giờ đến.
     */
    private static void validateStops(Trip trip, List<TripStop> ordered) {
        Instant previousArrival = null;
        Instant previousDeparture = null;
        for (int i = 0; i < ordered.size(); i++) {
            TripStop stop = ordered.get(i);
            String label = "Điểm dừng " + (i + 1) + " (" + stop.getLocationName() + ")";
            if (stop.getStopType() == StopType.OTHER && (stop.getCustomTypeName() == null || stop.getCustomTypeName().isBlank())) {
                throw invalid(label + ": loại OTHER bắt buộc nhập tên loại điểm dừng");
            }
            if (stop.getStopType() == StopType.ORIGIN && i != 0) {
                throw invalid(label + ": điểm xuất phát (ORIGIN) phải đứng đầu danh sách và chỉ có một");
            }
            if (stop.getStopType() == StopType.DESTINATION && i != ordered.size() - 1) {
                throw invalid(label + ": điểm đến (DESTINATION) phải đứng cuối danh sách và chỉ có một");
            }
            Instant arrival = stop.getPlannedArrival();
            if (arrival == null) {
                throw invalid(label + ": thiếu thời gian dự kiến đến");
            }
            if (arrival.isBefore(trip.getPlannedStart()) || arrival.isAfter(trip.getPlannedEnd())) {
                throw invalid(label + ": thời gian dự kiến đến phải nằm trong khoảng thời gian của chuyến");
            }
            if (previousArrival != null && !arrival.isAfter(previousArrival)) {
                throw invalid(label + ": thời gian dự kiến đến phải sau điểm dừng liền trước");
            }
            if (previousDeparture != null && arrival.isBefore(previousDeparture)) {
                throw invalid(label + ": thời gian dự kiến đến không được trước giờ rời điểm dừng liền trước");
            }
            Instant departure = stop.getPlannedDeparture();
            if (departure != null && departure.isBefore(arrival)) {
                throw invalid(label + ": thời gian rời đi không được trước thời gian đến");
            }
            if (departure != null && departure.isAfter(trip.getPlannedEnd())) {
                throw invalid(label + ": thời gian rời đi không được vượt quá thời gian kết thúc chuyến");
            }
            previousArrival = arrival;
            previousDeparture = departure;
        }
    }

    private static AppException invalid(String message) {
        return new AppException(ErrorCode.TRIP_STOP_INVALID, message);
    }

    // ===================== đánh số lại =====================

    private static List<TripStop> sortedStops(Trip trip) {
        return trip.getStops().stream().sorted(Comparator.comparingInt(TripStop::getSequenceNo)).collect(java.util.stream.Collectors.toCollection(ArrayList::new));
    }

    private static TripStop findStop(List<TripStop> stops, UUID stopId) {
        return stops.stream().filter(s -> stopId.equals(s.getId())).findFirst()
                .orElseThrow(() -> new AppException(ErrorCode.TRIP_STOP_NOT_FOUND));
    }

    /**
     * Cột (trip_id, sequence_no) là duy nhất nên không thể đổi trực tiếp số thứ tự từ vị trí này sang vị trí khác trong cùng một lần ghi:
     * bước 1 chuyển các điểm dừng đang có sang số âm tạm thời (đôi một khác nhau) và ghi xuống DB, bước 2 ({@link #renumber}) mới gán số cuối cùng.
     */
    private void moveOutOfTheWay(Trip trip, List<TripStop> existing) {
        if (existing.isEmpty()) {
            return;
        }
        for (int i = 0; i < existing.size(); i++) {
            existing.get(i).setSequenceNo(-(i + 1));
        }
        tripRepository.saveAndFlush(trip);
    }

    private Trip renumber(Trip trip, List<TripStop> ordered) {
        for (int i = 0; i < ordered.size(); i++) {
            ordered.get(i).setSequenceNo(i + 1);
        }
        return tripRepository.saveAndFlush(trip);
    }

    private List<TripStopResponse> toResponses(List<TripStop> ordered) {
        return ordered.stream().map(tripStopMapper::toStopResponse).toList();
    }
}
