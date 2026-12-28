import { FileLink } from "@/components/ui/file-link";
import type { TripStopsProps } from "@/interfaces/customer";
import { LINK } from "@/lib/customer-classes";
import { shortTime } from "@/lib/customer-rules";
import { TRIP_LOG_LABELS, TRIP_STATUS_META } from "@/lib/format";
import { STOP_TYPE_LABELS } from "@/lib/trip-rules";
import { cn } from "@/lib/utils";

/** Các điểm dừng theo từng chặng, kèm những gì nhân viên đã báo tại đó. */
export function TripStops({ trips }: TripStopsProps) {
  return (
    <div className="space-y-9">
      {trips.map((trip) => (
        <div key={trip.tripId}>
          <h3 className="text-lg font-semibold">
            Chặng {trip.sequenceNo}, {TRIP_STATUS_META[trip.status].label.toLowerCase()}
          </h3>
          <p className="text-[15px] text-muted-foreground">
            Phương tiện <span className="font-mono text-sm">{trip.vehicleCodeOrPlate}</span>
          </p>
          <ol className="mt-3">
            {trip.stops.map((stop) => {
              const passed = stop.status !== "PENDING";
              const reports = trip.statusLogs.filter((log) => log.stopId === stop.id);
              return (
                <li key={stop.id} className="group relative pb-6 pl-7 last:pb-0">
                  <span aria-hidden="true" className={cn("absolute bottom-0 left-[5px] top-2 w-0.5 group-last:hidden", passed ? "bg-accent" : "bg-border")} />
                  <span aria-hidden="true" className={cn("absolute left-0 top-1.5 h-3 w-3 rounded-full border-2 border-accent", passed ? "bg-accent" : "bg-background")} />
                  <div className="flex flex-wrap items-baseline justify-between gap-x-4">
                    <p className={cn("text-base", passed ? "font-semibold" : "text-foreground/80")}>
                      {stop.locationName}
                      <span className="font-normal text-muted-foreground">, {(stop.customTypeName ?? STOP_TYPE_LABELS[stop.stopType]).toLowerCase()}</span>
                    </p>
                    <p className="text-[15px] tabular-nums text-muted-foreground">
                      {stop.status === "SKIPPED" ? "Bỏ qua" : `Dự kiến ${shortTime(stop.plannedArrival)}`}
                    </p>
                  </div>
                  {reports.map((log) => (
                    <div key={log.id} className="mt-1 text-[15px] leading-relaxed">
                      <p>
                        {TRIP_LOG_LABELS[log.status]} {shortTime(log.reportedAt)}
                        {log.reportedByName && <span className="text-muted-foreground">, {log.reportedByName} báo</span>}
                      </p>
                      {log.note && <p className="text-muted-foreground">{log.note}</p>}
                      {log.photoUrl && (
                        <FileLink url={log.photoUrl} className={LINK}>
                          Xem ảnh tại {stop.locationName}
                        </FileLink>
                      )}
                    </div>
                  ))}
                  {/* Có mốc đã qua mà nhân viên không ghi nhật ký thì vẫn cho biết giờ. */}
                  {!reports.length && stop.actualArrival && <p className="mt-1 text-[15px]">Đã tới {shortTime(stop.actualArrival)}</p>}
                  {stop.stopType !== "ORIGIN" && stop.actualDeparture && <p className="text-[15px]">Rời đi {shortTime(stop.actualDeparture)}</p>}
                </li>
              );
            })}
          </ol>
        </div>
      ))}
    </div>
  );
}
