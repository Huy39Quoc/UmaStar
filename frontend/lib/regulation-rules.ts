import type { Regulation } from "@/types/domain";

/** Báo cho sidebar đếm lại sau khi quy định thay đổi. */
export const REGULATIONS_CHANGED = "umastar:regulations-changed";

/** Đang áp dụng và đã tới ngày hiệu lực, tính theo ngày UTC như máy chủ. */
export const isInEffect = (item: Regulation) => item.active && (!item.effectiveDate || item.effectiveDate <= new Date().toISOString().slice(0, 10));

/** Quy định máy chủ dùng để sinh giấy tờ cho một điểm đến: toàn quốc hoặc đúng thành phố. */
export const appliesTo = (item: Regulation, cityId: string) => isInEffect(item) && (!item.cityId || item.cityId === cityId);

/** Có quy định khác đang áp dụng cho cùng nước, thành phố và loại yêu cầu không. Backend không chặn việc này. */
export function hasDuplicate(all: Regulation[], target: { id?: string; countryId: string; cityId: string | null; requirementType: string }) {
  return all.some(
    (item) =>
      item.active &&
      item.id !== target.id &&
      item.countryId === target.countryId &&
      (item.cityId ?? null) === (target.cityId || null) &&
      item.requirementType === target.requirementType,
  );
}
