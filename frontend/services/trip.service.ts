"use client";

import { ApiError } from "@/api/client";
import { tripsApi } from "@/api/trips";
import { MOCK_HORSE_CONDITIONS, MOCK_TRIP_PLANS, MOCK_USERS, MOCK_VEHICLES } from "@/const";
import { APP_CONFIG } from "@/lib/config";
import { searchPlaces } from "@/lib/geoapify";
import { coordinatesOf, stopCoordinates } from "@/lib/geo-places";
import { canSwap, confirmProblems, loggableStops } from "@/lib/trip-rules";
import { orderService } from "@/services/order.service";
import type { OrderDetail, OrderSummary, Vehicle } from "@/types/domain";
import type { AssignmentRole, HorseConditionLog, LiveTrip, StatusLogInput, StopInput, Trip, TripInput, TripStop } from "@/types/trip";

const mock = APP_CONFIG.useMock;
// Bản sao trong bộ nhớ để thao tác ở chế độ mẫu thấy được kết quả.
const trips: Trip[] = structuredClone(MOCK_TRIP_PLANS);
const PLANNABLE = ["APPROVED", "DOC_PROCESSING", "READY"];

function fail(message: string): never {
  throw new ApiError({ message, status: 409, code: 0 });
}

function find(id: string): Trip {
  return trips.find((item) => item.id === id) ?? fail("Không tìm thấy chuyến");
}

/** Mọi thay đổi kế hoạch đều bỏ xác nhận, như máy chủ. */
function editable(id: string): Trip {
  const trip = find(id);
  if (trip.status !== "PLANNED") fail("Chuyến đã khởi hành hoặc đã hủy, không sửa được");
  trip.confirmed = false;
  return trip;
}

function schedule(input: TripInput, horseCount: number, tripId?: string) {
  const vehicle = MOCK_VEHICLES.find((item) => item.id === input.vehicleId) ?? fail("Chọn phương tiện");
  if (vehicle.status !== "AVAILABLE") fail("Phương tiện không sẵn sàng");
  if (vehicle.capacityHorses < horseCount) fail(`Phương tiện chỉ chở được ${vehicle.capacityHorses} ngựa`);
  if (input.plannedEnd <= input.plannedStart) fail("Giờ kết thúc phải sau giờ bắt đầu");
  if (Date.parse(input.plannedStart) < Date.now()) fail("Giờ bắt đầu không được ở quá khứ");
  const clash = trips.some(
    (t) =>
      t.id !== tripId &&
      t.vehicle.id === vehicle.id &&
      t.status !== "CANCELLED" &&
      t.status !== "DELIVERED" &&
      t.plannedStart < input.plannedEnd &&
      input.plannedStart < t.plannedEnd,
  );
  if (clash) fail("Phương tiện trùng lịch với chuyến khác");
  return { vehicle, flightNumber: input.flightNumber, plannedStart: input.plannedStart, plannedEnd: input.plannedEnd };
}

/** Đánh số lại và kiểm tra thứ tự điểm dừng trước khi ghi vào chuyến. */
function setStops(trip: Trip, stops: TripStop[]) {
  stops.forEach((stop, index) => {
    if (stop.stopType === "ORIGIN" && index !== 0) fail("Điểm xuất phát phải đứng đầu và chỉ có một");
    if (stop.stopType === "DESTINATION" && index !== stops.length - 1) fail("Điểm đến phải đứng cuối và chỉ có một");
    if (stop.plannedArrival < trip.plannedStart || stop.plannedArrival > trip.plannedEnd) fail("Giờ đến phải nằm trong lịch của chuyến");
    if (index && stop.plannedArrival <= stops[index - 1].plannedArrival) fail("Giờ đến phải sau điểm dừng liền trước");
  });
  trip.stops = stops.map((stop, index) => ({ ...stop, sequenceNo: index + 1 }));
}

/** Gom hết các trang để lọc và đếm đúng trên toàn bộ dữ liệu. */
async function everyPage<T>(request: (page: number) => Promise<{ content: T[]; last: boolean }>) {
  const items: T[] = [];
  for (let page = 0; ; page++) {
    const result = await request(page);
    items.push(...result.content);
    if (result.last) return items;
  }
}

export const tripService = {
  list: async (): Promise<Trip[]> => (mock ? structuredClone(trips) : everyPage(tripsApi.list)),
  get: async (id: string): Promise<Trip> => (mock ? structuredClone(find(id)) : tripsApi.get(id)),

  async tracking(id: string): Promise<LiveTrip> {
    if (!mock) return tripsApi.tracking(id);
    const trip = structuredClone(find(id));
    const started = trip.status !== "PLANNED" && trip.status !== "CANCELLED";
    const passed = [...trip.stops].reverse().find((stop) => stop.actualArrival);
    const moving = trip.status === "DEPARTED" || trip.status === "IN_TRANSIT";
    return {
      actualStart: started ? trip.plannedStart : null,
      currentLat: moving ? (passed?.latitude ?? null) : null,
      currentLng: moving ? (passed?.longitude ?? null) : null,
      lastLocationAt: moving ? (passed?.actualArrival ?? null) : null,
      stops: trip.stops,
    };
  },

  async horseConditions(id: string): Promise<HorseConditionLog[]> {
    if (!mock) return everyPage((page) => tripsApi.horseConditions(id, page));
    return MOCK_HORSE_CONDITIONS[id] ?? [];
  },

  /** Ghi mốc thay tổ hiện trường. */
  async report(id: string, input: StatusLogInput) {
    if (!mock) return void (await tripsApi.report(id, input));
    const trip = find(id);
    if (trip.status !== "DEPARTED" && trip.status !== "IN_TRANSIT") fail("Chuyến không đang chạy");
    const stop = loggableStops(trip.stops)[input.status].find((item) => item.id === input.stopId) ?? fail("Mốc này không ghi được nữa");
    const time = Date.parse(input.reportedAt);
    if (time > Date.now() + 300_000 || time < Date.now() - 86_400_000) fail("Giờ ghi nhận phải trong 24 giờ qua");
    if (input.status === "ARRIVED_STOP") Object.assign(stop, { status: "ARRIVED", actualArrival: input.reportedAt });
    else stop.status = "CLEARED";
    trip.status = "IN_TRANSIT";
  },

  /** Đơn được giao cho điều phối viên đang đăng nhập và còn lập chuyến được. */
  async plannableOrders(): Promise<OrderSummary[]> {
    const orders = await everyPage((page) => orderService.search({ page, size: 100 }));
    return orders.filter((order) => PLANNABLE.includes(order.status));
  },

  /** Lập chuyến rồi điền sẵn hai đầu lộ trình để bản đồ không trống. */
  async create(orderId: string, input: TripInput): Promise<string> {
    const previous = (await tripService.list().catch(() => [] as Trip[]))
      .filter((t) => t.orderId === orderId && t.status !== "CANCELLED")
      .sort((a, b) => a.plannedStart.localeCompare(b.plannedStart))
      .at(-1);
    const id = await tripService.createEmpty(orderId, input);
    const order = await orderService.get(orderId);
    // Chặng sau đi tiếp từ nơi chặng trước dừng.
    const from = previous?.stops.at(-1);
    // Chặng nối tiếp đi tới đúng địa chỉ giao, nếu không thì hai đầu trùng tên thành phố.
    const { address, cityName, countryName } = order.destination;
    const detail = from && address ? `${address}, ${countryName}` : null;
    const ends = [
      { stopType: "ORIGIN" as const, at: input.plannedStart, name: from?.locationName ?? order.origin.cityName, known: from },
      { stopType: "DESTINATION" as const, at: input.plannedEnd, name: detail ?? cityName, known: undefined },
    ];
    for (const end of ends) {
      let spot = end.known ? stopCoordinates(end.known) : end.name === detail ? undefined : coordinatesOf(end.name);
      const found = spot ? undefined : (await searchPlaces(end.name).catch(() => []))[0];
      if (!spot && !found) spot = coordinatesOf(end.name);
      // Không điền được thì điều phối viên tự thêm trên bản đồ, chuyến vẫn đã lập.
      await tripService
        .saveStop(id, null, {
          stopType: end.stopType,
          customTypeName: null,
          locationName: end.name,
          cityId: null,
          latitude: spot?.[1] ?? found?.latitude ?? null,
          longitude: spot?.[0] ?? found?.longitude ?? null,
          plannedArrival: end.at,
          plannedDeparture: null,
        })
        .catch(() => undefined);
    }
    return id;
  },

  /**
   * Lập ngay một chặng với phương tiện và giờ gợi ý, để vào thẳng bản đồ rồi chỉnh sau.
   * Máy chủ bắt buộc có phương tiện và giờ mới tạo được chuyến.
   */
  async createSuggested(order: OrderDetail, vehicles: Vehicle[], after?: string): Promise<string> {
    const HOUR = 3_600_000;
    const future = (iso: string | null | undefined) => (iso && Date.parse(iso) > Date.now() ? Date.parse(iso) : undefined);
    const tomorrow = new Date(Date.now() + 24 * HOUR).setHours(8, 0, 0, 0);
    const start = after ? (future(after) ?? Date.now()) + HOUR : (future(order.requestedDeparture) ?? tomorrow);
    const arrival = after ? undefined : future(order.requestedArrival);
    const end = arrival && arrival > start ? arrival : start + (after ? 6 : 24) * HOUR;
    // Chặng đầu của đơn quốc tế thường là bay, còn lại là xe tải.
    const preferred = !after && order.transportType === "INTERNATIONAL" ? "AIR_STALL" : "HORSE_TRUCK";
    const candidates = vehicles
      .filter((v) => v.status === "AVAILABLE" && v.capacityHorses >= order.horseCount)
      .sort((a, b) => Number(b.vehicleType === preferred) - Number(a.vehicleType === preferred));
    let failure: unknown = new ApiError({ message: "Không có phương tiện sẵn sàng đủ chỗ", status: 409, code: 0 });
    for (const vehicle of candidates) {
      try {
        return await tripService.create(order.id, {
          vehicleId: vehicle.id,
          flightNumber: null,
          plannedStart: new Date(start).toISOString(),
          plannedEnd: new Date(end).toISOString(),
        });
      } catch (error) {
        // Trùng lịch thì thử phương tiện kế tiếp.
        failure = error;
      }
    }
    throw failure;
  },

  async createEmpty(orderId: string, input: TripInput): Promise<string> {
    if (!mock) return (await tripsApi.create(orderId, input)).id;
    const order = await orderService.get(orderId);
    const id = `trip-new-${trips.length + 1}`;
    trips.push({
      id,
      orderId,
      orderCode: order.orderCode,
      sequenceNo: trips.filter((t) => t.orderId === orderId).length + 1,
      ...schedule(input, order.horseCount),
      status: "PLANNED",
      confirmed: false,
      cancelReason: null,
      stops: [],
      assignments: [],
    });
    return id;
  },

  async update(id: string, input: TripInput) {
    if (!mock) return void (await tripsApi.update(id, input));
    const order = await orderService.get(find(id).orderId);
    const next = schedule(input, order.horseCount, id);
    if (find(id).stops.some((s) => s.plannedArrival < input.plannedStart || s.plannedArrival > input.plannedEnd)) {
      fail("Có điểm dừng nằm ngoài lịch mới, hãy sửa điểm dừng trước");
    }
    Object.assign(editable(id), next);
  },

  async confirm(id: string) {
    if (!mock) return void (await tripsApi.confirm(id));
    const trip = find(id);
    const problems = confirmProblems(trip, await orderService.get(trip.orderId));
    if (problems.length) fail(problems.join("; "));
    trip.confirmed = true;
  },

  async cancel(id: string, reason: string) {
    if (!mock) return void (await tripsApi.cancel(id, reason));
    Object.assign(editable(id), { status: "CANCELLED", cancelReason: reason });
  },

  /** `stopId` null là thêm mới; điểm mới xếp theo giờ đến. */
  async saveStop(id: string, stopId: string | null, input: StopInput) {
    if (!mock) return void (await (stopId ? tripsApi.updateStop(id, stopId, input) : tripsApi.addStop(id, input)));
    const trip = editable(id);
    const next = stopId
      ? trip.stops.map((stop) => (stop.id === stopId ? { ...stop, ...input } : stop))
      : [...trip.stops, { ...input, id: `${id}-s${Date.now()}`, sequenceNo: 0, actualArrival: null, status: "PENDING" as const }].sort((a, b) =>
          a.plannedArrival.localeCompare(b.plannedArrival),
        );
    setStops(trip, next);
  },

  async deleteStop(id: string, stopId: string) {
    if (!mock) return void (await tripsApi.deleteStop(id, stopId));
    const trip = editable(id);
    setStops(trip, trip.stops.filter((stop) => stop.id !== stopId));
  },

  /** Đổi chỗ hai điểm liền nhau; giờ dự kiến ở lại theo vị trí để vẫn tăng dần. */
  async moveStop(trip: Trip, index: number, step: -1 | 1) {
    if (!canSwap(trip.stops, index, step)) return;
    const order = [...trip.stops];
    [order[index], order[index + step]] = [order[index + step], order[index]];
    const next = order.map((stop, i) => ({
      ...stop,
      plannedArrival: trip.stops[i].plannedArrival,
      plannedDeparture: trip.stops[i].plannedDeparture,
    }));
    if (!mock) {
      return void (await tripsApi.reorderStops(
        trip.id,
        next.map((s) => ({ stopId: s.id, plannedArrival: s.plannedArrival, plannedDeparture: s.plannedDeparture })),
      ));
    }
    setStops(editable(trip.id), next);
  },

  async assign(id: string, userId: string, assignmentRole: AssignmentRole) {
    if (!mock) return void (await tripsApi.assign(id, userId, assignmentRole));
    const user = MOCK_USERS.find((item) => item.id === userId) ?? fail("Không tìm thấy người được phân công");
    const trip = editable(id);
    if (trip.assignments.some((a) => a.userId === userId)) fail("Người này đã có trong chuyến");
    trip.assignments.push({ id: `${id}-${userId}`, userId, fullName: user.fullName, phone: user.phone, assignmentRole });
  },

  async unassign(id: string, assignmentId: string) {
    if (!mock) return void (await tripsApi.unassign(id, assignmentId));
    const trip = editable(id);
    trip.assignments = trip.assignments.filter((item) => item.id !== assignmentId);
  },
};
