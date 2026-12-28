"use client";

import { useState } from "react";
import { ArrowDown, ArrowUp, CirclePlus, Pencil, Plane, Trash2, Truck, X } from "lucide-react";
import type { LegPanelProps } from "@/interfaces/trip";
import { formatDateTime, VEHICLE_TYPE_LABELS } from "@/lib/format";
import { canSwap, confirmProblems, isRoad, STOP_TYPE_LABELS, toLocalInput } from "@/lib/trip-rules";
import { cn } from "@/lib/utils";
import { tripService } from "@/services";
import type { AssignmentRole, TripInput } from "@/types/trip";

const ROLES: { role: AssignmentRole; label: string }[] = [
  { role: "ESCORT", label: "Đi kèm" },
  { role: "DRIVER", label: "Tài xế" },
];
const ICON = "rounded-md p-1.5 hover:bg-muted disabled:opacity-25";
const INSERT = "-ml-1 inline-flex items-center gap-1 rounded-md px-1 py-0.5 font-medium text-muted-foreground hover:bg-muted hover:text-foreground disabled:opacity-40";
const TITLE = "text-xs font-semibold uppercase tracking-wide text-muted-foreground";

/** Chi tiết một chặng: điểm dừng, phương tiện, giờ và người đi. Đổi gì lưu ngay. */
export function LegPanel({ trip, clashes, order, vehicles, staff, busy, run, onInsertStop, onEditStop, onDeleteStop, onRemove, onCancel }: LegPanelProps) {
  const editable = trip.status === "PLANNED";
  const [start, setStart] = useState(toLocalInput(trip.plannedStart));
  const [end, setEnd] = useState(toLocalInput(trip.plannedEnd));
  const [flight, setFlight] = useState(trip.flightNumber ?? "");
  const byAir = !isRoad(trip.vehicle.vehicleType);
  const problems = confirmProblems(trip, order, vehicles.find((v) => v.id === trip.vehicle.id)?.status);
  const options = vehicles.filter((v) => v.id === trip.vehicle.id || (editable && v.status === "AVAILABLE" && v.capacityHorses >= order.horseCount));

  function save(change: Partial<TripInput>) {
    const vehicle = vehicles.find((v) => v.id === change.vehicleId) ?? trip.vehicle;
    const next: TripInput = {
      vehicleId: trip.vehicle.id,
      // Số hiệu chuyến bay chỉ dành cho chặng bay.
      flightNumber: isRoad(vehicle.vehicleType) ? null : flight.trim() || null,
      plannedStart: start ? new Date(start).toISOString() : trip.plannedStart,
      plannedEnd: end ? new Date(end).toISOString() : trip.plannedEnd,
      ...change,
    };
    // Dời giờ đi qua giờ đến thì giờ đến lùi theo, giữ nguyên thời lượng chặng.
    if (Date.parse(next.plannedEnd) <= Date.parse(next.plannedStart) && toLocalInput(trip.plannedStart) !== start) {
      const length = Date.parse(trip.plannedEnd) - Date.parse(trip.plannedStart);
      next.plannedEnd = new Date(Date.parse(next.plannedStart) + length).toISOString();
    }
    const same =
      next.vehicleId === trip.vehicle.id &&
      next.flightNumber === trip.flightNumber &&
      toLocalInput(next.plannedStart) === toLocalInput(trip.plannedStart) &&
      toLocalInput(next.plannedEnd) === toLocalInput(trip.plannedEnd);
    if (!same) void run(() => tripService.update(trip.id, next), "Đã lưu");
  }

  return (
    <div className="space-y-4 text-xs">
      <section className="space-y-1">
        <h3 className={TITLE}>Lộ trình</h3>
        {trip.stops[0]?.stopType !== "ORIGIN" && editable && (
          <button type="button" className={INSERT} disabled={busy} onClick={() => onInsertStop(0)}>
            <CirclePlus className="h-3.5 w-3.5" aria-hidden="true" />
            Thêm điểm dừng
          </button>
        )}
        <ol>
          {trip.stops.map((stop, index) => (
            <li key={stop.id} className="group flex gap-2.5">
              <span className="flex flex-col items-center">
                <span className="flex h-6 w-6 shrink-0 items-center justify-center rounded-full bg-primary text-[11px] font-bold text-primary-foreground">
                  {stop.sequenceNo}
                </span>
                {index < trip.stops.length - 1 && <span className="w-px flex-1 bg-border" />}
              </span>
              <div className="min-w-0 flex-1 pb-3">
                <p className="truncate text-[13px] font-semibold" title={stop.locationName}>
                  {stop.locationName}
                </p>
                <p className="text-muted-foreground">
                  {stop.customTypeName ?? STOP_TYPE_LABELS[stop.stopType]} · {formatDateTime(stop.plannedArrival)}
                  {stop.plannedDeparture && ` · Rời ${formatDateTime(stop.plannedDeparture)}`}
                </p>
                {editable && stop.stopType !== "DESTINATION" && (
                  <button type="button" className={cn(INSERT, "mt-1.5")} disabled={busy} aria-label={`Thêm điểm dừng sau ${stop.locationName}`} onClick={() => onInsertStop(index + 1)}>
                    <CirclePlus className="h-3.5 w-3.5" aria-hidden="true" />
                    Thêm điểm dừng
                  </button>
                )}
              </div>
              {editable && (
                <span className="flex items-start opacity-60 group-hover:opacity-100 focus-within:opacity-100">
                  {canSwap(trip.stops, index, -1) && (
                    <button type="button" className={ICON} disabled={busy} aria-label="Đưa lên" onClick={() => run(() => tripService.moveStop(trip, index, -1), "Đã đổi thứ tự")}>
                      <ArrowUp className="h-3.5 w-3.5" />
                    </button>
                  )}
                  {canSwap(trip.stops, index, 1) && (
                    <button type="button" className={ICON} disabled={busy} aria-label="Đưa xuống" onClick={() => run(() => tripService.moveStop(trip, index, 1), "Đã đổi thứ tự")}>
                      <ArrowDown className="h-3.5 w-3.5" />
                    </button>
                  )}
                  <button type="button" className={ICON} aria-label={`Sửa ${stop.locationName}`} onClick={() => onEditStop(stop)}>
                    <Pencil className="h-3.5 w-3.5" />
                  </button>
                  <button type="button" className={cn(ICON, "text-destructive")} aria-label={`Xóa ${stop.locationName}`} onClick={() => onDeleteStop(stop)}>
                    <Trash2 className="h-3.5 w-3.5" />
                  </button>
                </span>
              )}
            </li>
          ))}
        </ol>
      </section>

      <section className="space-y-2">
        <h3 className={TITLE}>Phương tiện</h3>
        <div className="grid grid-cols-2 gap-2">
          {options.map((v) => {
            const Icon = isRoad(v.vehicleType) ? Truck : Plane;
            const chosen = v.id === trip.vehicle.id;
            const taken = !chosen && clashes.some((t) => t.vehicle.id === v.id);
            return (
              <button
                key={v.id}
                type="button"
                aria-pressed={chosen}
                disabled={busy || !editable || taken}
                onClick={() => save({ vehicleId: v.id })}
                className={cn("rounded-xl border p-2.5 text-left", chosen ? "border-primary bg-primary text-primary-foreground" : "bg-uma-white/70 enabled:hover:border-primary", taken && "opacity-50")}
              >
                <span className="flex items-center gap-1.5 font-mono font-semibold">
                  <Icon className="h-4 w-4 shrink-0" aria-hidden="true" />
                  {v.codeOrPlate}
                </span>
                <span className="mt-1 block opacity-75">
                  {VEHICLE_TYPE_LABELS[v.vehicleType]} · {v.capacityHorses} ngựa{taken && " · Trùng lịch"}
                </span>
              </button>
            );
          })}
        </div>
        <div className="space-y-2">
          <label className="grid grid-cols-[48px_1fr] items-center gap-2 font-medium">
            Đi
            <input type="datetime-local" className="h-9 w-full rounded-lg border bg-card px-2" disabled={!editable} value={start} onChange={(e) => setStart(e.target.value)} onBlur={() => save({})} />
          </label>
          <label className="grid grid-cols-[48px_1fr] items-center gap-2 font-medium">
            Đến
            <input type="datetime-local" className="h-9 w-full rounded-lg border bg-card px-2" disabled={!editable} min={start} value={end} onChange={(e) => setEnd(e.target.value)} onBlur={() => save({})} />
          </label>
        </div>
        {byAir && (
          <label className="grid grid-cols-[48px_1fr] items-center gap-2 font-medium">
            Số hiệu
            <input className="h-9 w-full rounded-lg border bg-card px-2" maxLength={50} disabled={!editable} value={flight} onChange={(e) => setFlight(e.target.value)} onBlur={() => save({})} />
          </label>
        )}
      </section>

      <section className="space-y-2">
        <h3 className={TITLE}>Người đi cùng</h3>
        {ROLES.map(({ role, label }) => {
          const assigned = trip.assignments.filter((a) => a.assignmentRole === role);
          const free = staff[role].filter((u) => !trip.assignments.some((a) => a.userId === u.id));
          return (
            <div key={role} className="flex flex-wrap items-center gap-1.5">
              <span className="w-12 shrink-0 font-medium">{label}</span>
              {assigned.map((a) => (
                <span key={a.id} className="inline-flex items-center gap-1 rounded-full bg-primary py-1 pl-3 pr-1.5 font-medium text-primary-foreground">
                  {a.fullName}
                  {editable && (
                    <button type="button" aria-label={`Gỡ ${a.fullName}`} onClick={() => onRemove(a)}>
                      <X className="h-3.5 w-3.5" />
                    </button>
                  )}
                </span>
              ))}
              {editable &&
                free.map((u) => {
                  const taken = clashes.some((t) => t.assignments.some((a) => a.userId === u.id));
                  return (
                  <button
                    key={u.id}
                    type="button"
                    disabled={busy || taken}
                    onClick={() => run(() => tripService.assign(trip.id, u.id, role), "Đã phân công")}
                    className="rounded-full border border-dashed border-input px-3 py-1 enabled:hover:border-primary disabled:opacity-50"
                  >
                    {taken ? `${u.fullName} · Trùng lịch` : `+ ${u.fullName}`}
                  </button>
                  );
                })}
            </div>
          );
        })}
      </section>

      {editable && (
        // Dính đáy cột để nút xác nhận luôn nhìn thấy khi cuộn.
        <section className="sticky bottom-0 -mx-3.5 -mb-3.5 space-y-2 rounded-b-[15px] border-t bg-uma-white px-3.5 py-3">
          {!trip.confirmed && problems.length > 0 && <p className="text-[var(--status-warning-fg)]">{problems.join(" · ")}</p>}
          <div className="flex items-center gap-3">
          <button
            type="button"
            className="h-10 flex-1 rounded-[10px] bg-primary text-sm font-semibold text-primary-foreground disabled:opacity-40"
            disabled={busy || trip.confirmed || problems.length > 0}
            onClick={() => run(() => tripService.confirm(trip.id), "Đã xác nhận kế hoạch")}
          >
            {trip.confirmed ? "Đã xác nhận" : "Xác nhận chặng này"}
          </button>
          <button type="button" className="h-10 px-2 font-medium text-destructive" onClick={onCancel}>
            Hủy chặng
          </button>
          </div>
        </section>
      )}
      {trip.cancelReason && <p className="text-destructive">Lý do hủy: {trip.cancelReason}</p>}
    </div>
  );
}
