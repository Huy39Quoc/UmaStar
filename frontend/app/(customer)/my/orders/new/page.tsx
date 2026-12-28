import { OrderForm } from "@/components/customer/order-form";
import { WorkHeader } from "@/components/customer/work-header";
import { SHEET } from "@/lib/customer-classes";

export default function NewOrderPage() {
  return (
    <div className={SHEET}>
      <WorkHeader title="Đặt chuyến mới" />
      <OrderForm />
    </div>
  );
}
