import type { SwitchRowProps } from "@/interfaces/staff";

export function SwitchRow({ label, hint, checked, onChange }: SwitchRowProps) {
  return (
    <label className="flex cursor-pointer items-center justify-between gap-3 rounded-lg bg-uma-white/50 px-3 py-2.5 text-xs font-medium">
      <span>
        {label}
        {hint && <span className="block font-normal text-muted-foreground">{hint}</span>}
      </span>
      <input type="checkbox" role="switch" checked={checked} onChange={(e) => onChange(e.target.checked)} className="peer sr-only" />
      <span
        aria-hidden="true"
        className="relative h-[20px] w-[36px] shrink-0 rounded-full bg-border after:absolute after:left-0.5 after:top-0.5 after:size-4 after:rounded-full after:bg-uma-white after:transition-transform peer-checked:bg-primary peer-checked:after:translate-x-4 peer-focus-visible:ring-2 peer-focus-visible:ring-ring"
      />
    </label>
  );
}
