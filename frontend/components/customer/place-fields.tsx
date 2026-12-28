"use client";

import { Input } from "@/components/ui/input";
import { Select } from "@/components/ui/select";
import { useAsync } from "@/hooks";
import type { PlaceFieldsProps } from "@/interfaces/customer";
import { FIELD } from "@/lib/customer-classes";
import { managerService } from "@/services";

export function PlaceFields({ title, countries, countryId, cityId, address, error, onChange }: PlaceFieldsProps) {
  const cities = useAsync(async () => (countryId ? managerService.placeCities(countryId) : []), countryId);
  const options = cities.loading ? [] : (cities.data ?? []);

  return (
    <fieldset className="space-y-4">
      <legend className="mb-3 text-lg font-semibold">{title}</legend>
      <div className="grid gap-4 sm:grid-cols-2">
        <Select
          label="Quốc gia"
          required
          className={FIELD}
          placeholder="Chọn quốc gia"
          value={countryId}
          options={countries.map((item) => ({ value: item.id, label: item.nameVi || item.name }))}
          onChange={(event) => onChange({ countryId: event.target.value, cityId: "" })}
        />
        <Select
          label="Thành phố"
          required
          className={FIELD}
          placeholder={countryId ? "Chọn thành phố" : "Chọn quốc gia trước"}
          disabled={!countryId || cities.loading}
          value={cityId}
          options={options.map((item) => ({ value: item.id, label: item.nameVi || item.name }))}
          error={error ?? cities.error ?? undefined}
          onChange={(event) => onChange({ cityId: event.target.value })}
        />
      </div>
      <Input label="Địa chỉ cụ thể" className={FIELD} maxLength={255} placeholder="Trại, trường đua hoặc số nhà" value={address} onChange={(event) => onChange({ address: event.target.value })} />
    </fieldset>
  );
}
