"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { OrderForm } from "@/components/customer/order-form";
import { WorkHeader } from "@/components/customer/work-header";
import { LoadState } from "@/components/ui/load-state";
import { useAsync } from "@/hooks";
import { LINK, SHEET } from "@/lib/customer-classes";
import { canEdit } from "@/lib/customer-rules";
import { customerService } from "@/services";

export default function EditOrderPage() {
  const { id } = useParams<{ id: string }>();
  const { data, error, reload } = useAsync(() => customerService.order(id), id);
  const order = data?.id === id ? data : undefined;

  return (
    <div className={SHEET}>
      <WorkHeader title={order ? `Sửa đơn ${order.orderCode}` : "Sửa đơn"} />
      {!order && <LoadState error={error} onRetry={reload} />}
      {order && canEdit(order.status) && <OrderForm key={order.id} order={order} />}
      {order && !canEdit(order.status) && (
        <div className="border-t border-border py-12 text-lg">
          <p>Đơn này đã được xử lý nên không sửa được nữa.</p>
          <Link href={`/my/orders/${order.id}`} className={`${LINK} mt-3`}>
            Xem chuyến đi
          </Link>
        </div>
      )}
    </div>
  );
}
