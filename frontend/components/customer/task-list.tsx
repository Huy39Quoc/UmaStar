import Link from "next/link";
import type { TaskListProps } from "@/interfaces/customer";
import { BUTTON_OUTLINE, BUTTON_PRIMARY } from "@/lib/customer-classes";

/** Việc đang chờ khách. Chỉ việc đầu tiên mang nút đậm. */
export function TaskList({ tasks }: TaskListProps) {
  return (
    <ul className="divide-y divide-border">
      {tasks.map((task, index) => (
        <li key={task.key} className="flex flex-col gap-4 py-5 first:pt-0 last:pb-0 sm:flex-row sm:items-center sm:justify-between">
          <div className="max-w-[56ch]">
            <p className="text-lg font-semibold leading-snug">{task.title}</p>
            <p className="mt-1 text-[15px] leading-relaxed text-muted-foreground">{task.detail}</p>
          </div>
          <Link href={task.href} className={index ? BUTTON_OUTLINE : BUTTON_PRIMARY}>
            {task.action}
          </Link>
        </li>
      ))}
    </ul>
  );
}
