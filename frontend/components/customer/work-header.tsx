import type { WorkHeaderProps } from "@/interfaces/customer";
import { TITLE } from "@/lib/customer-classes";

export function WorkHeader({ title, children }: WorkHeaderProps) {
  return (
    <header className="flex flex-wrap items-end justify-between gap-x-6 gap-y-4 pb-6 pt-8 sm:pt-12">
      <h1 className={TITLE}>{title}</h1>
      {children && <div className="flex flex-wrap items-center gap-3">{children}</div>}
    </header>
  );
}
