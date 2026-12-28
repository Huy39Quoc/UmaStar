"use client";

import { useState } from "react";
import { Star } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Modal } from "@/components/ui/modal";
import { Textarea } from "@/components/ui/textarea";
import type { ConfirmHandoverDialogProps } from "@/interfaces/customer";
import { cn } from "@/lib/utils";
import { customerService } from "@/services";
import { toast } from "@/stores/toast-store";

const RATINGS = ["Rất tệ", "Chưa tốt", "Tạm được", "Hài lòng", "Rất hài lòng"];

/** Xác nhận nhận ngựa. Đánh giá để trống được và không chọn sẵn. */
export function ConfirmHandoverDialog({ handover, onClose, onDone }: ConfirmHandoverDialogProps) {
  const [rating, setRating] = useState<number | null>(null);
  const [feedback, setFeedback] = useState("");
  const [busy, setBusy] = useState(false);

  async function confirm() {
    setBusy(true);
    try {
      await customerService.confirmHandover(handover.id, rating, feedback.trim() || null);
      toast.success("Đã xác nhận nhận ngựa");
      onDone();
    } catch (cause) {
      toast.error("Chưa xác nhận được", cause instanceof Error ? cause.message : undefined);
      setBusy(false);
    }
  }

  return (
    <Modal
      open
      onClose={onClose}
      title="Xác nhận đã nhận ngựa"
      description={`${handover.handoverLocation}. Xác nhận rồi thì không đổi lại được.`}
      footer={
        <>
          <Button size="lg" variant="outline" onClick={onClose} disabled={busy}>
            Để sau
          </Button>
          <Button size="lg" loading={busy} onClick={() => void confirm()}>
            Xác nhận đã nhận ngựa
          </Button>
        </>
      }
    >
      <fieldset>
        <legend className="text-sm font-medium">Chuyến đi thế nào? (không bắt buộc)</legend>
        <div className="mt-2 flex flex-wrap items-center gap-x-3">
          <div className="flex">
            {RATINGS.map((label, index) => (
              <label key={label} className="grid h-11 w-11 cursor-pointer place-items-center rounded-lg focus-within:ring-2 focus-within:ring-ring">
                <input type="radio" name="rating" className="sr-only" aria-label={`${index + 1} sao, ${label}`} checked={rating === index + 1} onChange={() => setRating(index + 1)} />
                <Star className={cn("h-7 w-7 stroke-accent-text stroke-[1.5]", rating !== null && index < rating ? "fill-accent" : "fill-none")} aria-hidden="true" />
              </label>
            ))}
          </div>
          {rating !== null && <span className="text-[15px] font-medium">{RATINGS[rating - 1]}</span>}
        </div>
      </fieldset>
      <div className="mt-4">
        <Textarea label="Nhận xét" className="text-base" rows={3} maxLength={2000} value={feedback} onChange={(event) => setFeedback(event.target.value)} />
      </div>
    </Modal>
  );
}
