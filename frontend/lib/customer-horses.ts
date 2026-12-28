import { formatDate } from "@/lib/format";
import type { OrderDetail } from "@/types/domain";

/** Hồ sơ ngựa không có trường ảnh, nên lấy ảnh trước chuyến ở đơn mới nhất của từng con. */
export function horsePhotos(orders: OrderDetail[]): Map<string, string> {
  const photos = new Map<string, string>();
  for (const order of [...orders].sort((a, b) => b.createdAt.localeCompare(a.createdAt))) {
    for (const horse of order.horses) {
      if (!photos.has(horse.horseId) && horse.preTransportPhotoUrls[0]) photos.set(horse.horseId, horse.preTransportPhotoUrls[0]);
    }
  }
  return photos;
}

/** Ngựa đang ở đâu, suy từ các đơn. */
export function horseWhereabouts(horseId: string, orders: OrderDetail[]): string {
  const mine = orders.filter((order) => order.horses.some((horse) => horse.horseId === horseId));
  const running = mine.find((order) => order.status === "IN_TRANSIT");
  if (running) return `Đang tới ${running.destination.cityName}`;
  const arrived = mine.find((order) => order.status === "DELIVERED");
  if (arrived) return `Đã tới ${arrived.destination.cityName}`;
  const next = mine
    .filter((order) => ["PENDING", "APPROVED", "DOC_PROCESSING", "READY"].includes(order.status))
    .sort((a, b) => a.requestedDeparture.localeCompare(b.requestedDeparture))[0];
  return next ? `Đi ${next.destination.cityName} ngày ${formatDate(next.requestedDeparture).slice(0, 5)}` : "Chưa có lịch đi";
}
