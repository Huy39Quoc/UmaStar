import { StoredPhoto } from "@/components/ui/stored-photo";
import { FileLink } from "@/components/ui/file-link";
import type { HandoverNoteProps } from "@/interfaces/customer";
import { BUTTON_PRIMARY, LINK } from "@/lib/customer-classes";
import { autoConfirmAt } from "@/lib/customer-rules";
import { formatDate, formatDateTime } from "@/lib/format";

/** Biên bản bàn giao của một chặng. */
export function HandoverNote({ handover, onConfirm }: HandoverNoteProps) {
  return (
    <article className="grid gap-x-8 gap-y-5 py-8 first:pt-0 last:pb-0 sm:grid-cols-[minmax(0,1fr)_auto]">
      <div>
        <h3 className="text-lg font-semibold">
          Chặng {handover.tripSequenceNo}, {handover.handoverLocation}
        </h3>
        {handover.horseConditionOnArrival && <p className="mt-2 max-w-[60ch] text-base leading-relaxed">{handover.horseConditionOnArrival}</p>}
        <p className="mt-2 text-[15px] leading-relaxed text-muted-foreground">
          {handover.handedOverByName} giao cho {handover.receiverName}
          {handover.receiverPhone && ` (${handover.receiverPhone})`}, {formatDateTime(handover.handedOverAt)}.
        </p>
        {handover.confirmedByCustomer && (
          <p className="mt-2 text-[15px] font-medium text-[var(--status-success-fg)]">
            Đã xác nhận{handover.confirmedAt && ` ${formatDateTime(handover.confirmedAt)}`}
            {handover.rating !== null && `, chấm ${handover.rating} trên 5 sao`}.
          </p>
        )}
        {!handover.confirmedByCustomer && <p className="mt-2 text-[15px] font-medium">Tự động xác nhận sau ngày {formatDate(autoConfirmAt(handover.handedOverAt))}.</p>}
        {handover.feedback && <p className="mt-1 text-[15px] text-muted-foreground">“{handover.feedback}”</p>}
        <div className="mt-4 flex flex-wrap items-center gap-x-6 gap-y-2">
          {!handover.confirmedByCustomer && (
            <button type="button" onClick={onConfirm} className={BUTTON_PRIMARY}>
              Xác nhận đã nhận ngựa
            </button>
          )}
          {handover.signatureUrl && (
            <FileLink url={handover.signatureUrl} className={LINK}>
              Xem chữ ký
            </FileLink>
          )}
        </div>
      </div>
      {handover.photoUrl && <StoredPhoto url={handover.photoUrl} label="Xem ảnh lúc bàn giao" className="order-first block h-64 w-full rounded-2xl bg-cover bg-[position:50%_20%] sm:order-none sm:w-56" />}
    </article>
  );
}
