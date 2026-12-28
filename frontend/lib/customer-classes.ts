/** Lớp dùng chung cho các trang Khách hàng. Chữ và vùng bấm lớn hơn màn nhân viên. */
export const WRAP = "mx-auto w-full max-w-[1200px] px-5 sm:px-8 lg:px-12";
/** Tấm ngà chứa nội dung, nằm trên ảnh nền của khung. */
export const SHEET = `${WRAP} flex-1 bg-background`;
const BUTTON =
  "inline-flex min-h-[46px] cursor-pointer items-center justify-center gap-2 rounded-[10px] border px-5 text-[15px] font-semibold transition-colors disabled:cursor-not-allowed disabled:opacity-50";
export const BUTTON_PRIMARY = `${BUTTON} border-transparent bg-primary text-primary-foreground hover:bg-primary/85`;
export const BUTTON_OUTLINE = `${BUTTON} border-foreground/35 hover:border-foreground hover:bg-foreground/5`;
export const BUTTON_DANGER = `${BUTTON} border-transparent px-0 text-destructive hover:underline`;
export const LINK = "inline-flex min-h-[44px] cursor-pointer items-center text-[15px] font-semibold underline decoration-accent decoration-2 underline-offset-[6px] hover:decoration-foreground";
export const TITLE = "font-display text-[34px] leading-[1.12] tracking-[-0.02em] sm:text-[46px]";
/** Ô nhập lớn, phủ lên `Input`/`Select` dùng chung. */
export const FIELD = "h-12 text-base";
