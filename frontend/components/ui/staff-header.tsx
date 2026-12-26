import type { StaffHeaderProps } from "@/interfaces/staff";

export function StaffHeader({ title, description, children }: StaffHeaderProps) {
  return (
    <header className="flex flex-wrap items-center justify-between gap-3">
      <div className="min-w-0 flex-1 basis-[320px]">
        <h1 className="text-2xl font-semibold leading-8">{title}</h1>
        <p className="mt-1 text-[13px] text-muted-foreground">{description}</p>
      </div>
      {children && <div className="flex flex-wrap gap-3">{children}</div>}
    </header>
  );
}
