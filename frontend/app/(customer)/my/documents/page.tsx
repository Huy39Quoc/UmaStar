"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { DocumentLine } from "@/components/customer/document-line";
import { Folio } from "@/components/customer/folio";
import { UploadDocumentDialog } from "@/components/customer/upload-document-dialog";
import { WorkHeader } from "@/components/customer/work-header";
import { LoadState } from "@/components/ui/load-state";
import { Tabs } from "@/components/ui/tabs";
import { useAsync } from "@/hooks";
import { LINK, SHEET } from "@/lib/customer-classes";
import { canUpload, dueDocuments, isActive } from "@/lib/customer-rules";
import { DOC_TYPE_LABELS, formatDate, REQUIREMENT_TYPE_LABELS } from "@/lib/format";
import { customerService, managerService } from "@/services";
import type { OrderDetail } from "@/types/domain";
import type { LegalDocument } from "@/types/manager";

export default function CustomerDocumentsPage() {
  const { data, error, reload } = useAsync(customerService.overview, "customer-documents");
  const [tab, setTab] = useState<"mine" | "rules">("mine");
  const rules = useAsync(async () => {
    if (tab !== "rules") return null;
    const [list, countries] = await Promise.all([managerService.allRegulations(), customerService.countries()]);
    // Quy định trả tên nước theo tiếng Anh, danh sách quốc gia mới có tên tiếng Việt.
    const names = new Map([...countries.home, ...countries.partners].map((item) => [item.id, item.nameVi]));
    return list.filter((rule) => rule.active).map((rule) => ({ ...rule, countryName: names.get(rule.countryId) || rule.countryName }));
  }, `rules:${tab}`);
  const [uploading, setUploading] = useState<{ doc: LegalDocument; horseName: string; order: OrderDetail } | null>(null);

  // Nội dung tải sau nên trình duyệt không tự nhảy tới giấy tờ ghi trên địa chỉ.
  const loaded = Boolean(data);
  useEffect(() => {
    if (loaded && window.location.hash) document.getElementById(decodeURIComponent(window.location.hash.slice(1)))?.scrollIntoView();
  }, [loaded]);

  const orders = (data?.orders ?? [])
    .filter((order) => isActive(order.status) && data?.documents[order.id]?.totalCount)
    // Đơn còn thiếu giấy đứng trước, rồi tới đơn đi sớm.
    .sort(
      (a, b) =>
        Number(dueDocuments(data?.documents[b.id]).length > 0) - Number(dueDocuments(data?.documents[a.id]).length > 0) ||
        a.requestedDeparture.localeCompare(b.requestedDeparture),
    );

  return (
    <div className={`${SHEET} pb-12`}>
      <WorkHeader title="Giấy tờ" />
      <div className="border-b border-border pb-5">
        <Tabs
          value={tab}
          onChange={setTab}
          options={[
            { value: "mine", label: "Theo chuyến đi" },
            { value: "rules", label: "Quy định từng nước" },
          ]}
        />
      </div>

      {tab === "mine" && !data && <LoadState error={error} onRetry={reload} />}
      {tab === "mine" && data && !orders.length && <p className="py-12 text-lg text-muted-foreground">Chưa có chuyến nào cần giấy tờ.</p>}
      {tab === "mine" &&
        data &&
        orders.map((order) => {
          const list = data.documents[order.id];
          return (
            <Folio
              key={order.id}
              id={order.id}
              title={`${order.origin.cityName} tới ${order.destination.cityName}`}
              aside={
                <>
                  <p>Khởi hành {formatDate(order.requestedDeparture)}.</p>
                  <p>
                    {list.approvedCount} trên {list.totalCount} giấy tờ đã đạt.
                  </p>
                  <Link href={`/my/orders/${order.id}`} className={`${LINK} mt-1 text-foreground`}>
                    Xem chuyến đi
                  </Link>
                </>
              }
            >
              <div className="space-y-9">
                {list.horses.map((horse) => (
                  <div key={horse.horseId}>
                    <h3 className="border-b border-foreground/60 pb-2 text-lg font-semibold">{horse.horseName}</h3>
                    <ul className="divide-y divide-border">
                      {horse.documents.map((doc) => (
                        <DocumentLine
                          key={doc.id}
                          doc={doc}
                          uploadable={order.status === "DOC_PROCESSING" && canUpload(doc.approvalStatus)}
                          onUpload={() => setUploading({ doc, horseName: horse.horseName, order })}
                        />
                      ))}
                    </ul>
                  </div>
                ))}
              </div>
            </Folio>
          );
        })}

      {tab === "rules" && !rules.data && <LoadState error={rules.error} onRetry={rules.reload} />}
      {tab === "rules" && rules.data?.length === 0 && <p className="py-12 text-lg text-muted-foreground">Chưa có quy định nào.</p>}
      {tab === "rules" &&
        rules.data?.map((rule) => (
          <Folio
            key={rule.id}
            title={rule.cityName ? `${rule.cityName}, ${rule.countryName}` : rule.countryName}
            aside={
              <p>
                {REQUIREMENT_TYPE_LABELS[rule.requirementType]}
                {rule.effectiveDate && `, áp dụng từ ${formatDate(rule.effectiveDate)}`}.
              </p>
            }
          >
            {rule.description && <p className="max-w-[65ch] text-lg leading-relaxed">{rule.description}</p>}
            <dl className="mt-5 grid gap-x-8 gap-y-5 text-base leading-relaxed sm:grid-cols-2">
              <div>
                <dt className="text-sm text-muted-foreground">Giấy tờ bắt buộc</dt>
                <dd className="font-medium">{rule.requiredDocTypes.map((type) => DOC_TYPE_LABELS[type]).join(", ") || "Không có"}</dd>
              </div>
              <div>
                <dt className="text-sm text-muted-foreground">Cách ly</dt>
                <dd className="font-medium">{rule.quarantineDays ? `${rule.quarantineDays} ngày` : "Không yêu cầu"}</dd>
              </div>
              {rule.checkpointName && (
                <div>
                  <dt className="text-sm text-muted-foreground">Trạm kiểm tra</dt>
                  <dd className="font-medium">{rule.checkpointName}</dd>
                </div>
              )}
            </dl>
          </Folio>
        ))}

      {uploading && (
        <UploadDocumentDialog
          doc={uploading.doc}
          horseName={uploading.horseName}
          // Máy chủ đòi giấy còn hạn tới ngày đến dự kiến.
          validUntil={(uploading.order.requestedArrival ?? uploading.order.requestedDeparture).slice(0, 10)}
          onClose={() => setUploading(null)}
          onDone={() => {
            setUploading(null);
            reload();
          }}
        />
      )}
    </div>
  );
}
