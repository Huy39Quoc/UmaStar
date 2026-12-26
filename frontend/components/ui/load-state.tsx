import { Inbox } from "lucide-react";
import { Button } from "@/components/ui/button";
import { EmptyState } from "@/components/ui/empty-state";
import { PageSkeleton } from "@/components/ui/loading";
import type { LoadStateProps } from "@/interfaces/manager";

/** Đang tải hoặc lỗi của một trang. */
export function LoadState({ error, onRetry }: LoadStateProps) {
  if (!error) return <PageSkeleton />;
  return (
    <EmptyState
      icon={Inbox}
      title="Không tải được dữ liệu"
      description={error}
      action={<Button onClick={onRetry}>Thử lại</Button>}
    />
  );
}
