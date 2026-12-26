import type { FactProps } from "@/interfaces/manager";

/** Một ô nhãn, giá trị và dòng phụ. */
export function Fact({ label, value, hint }: FactProps) {
  return (
    <div>
      <p className="text-xs font-medium text-muted-foreground">{label}</p>
      <p className="mt-0.5 text-[13px] font-semibold leading-[19px]">{value}</p>
      {hint && <p className="mt-0.5 text-xs text-muted-foreground">{hint}</p>}
    </div>
  );
}
