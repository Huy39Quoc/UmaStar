"use client";

import { CountryFlag } from "@/components/ui/country-flag";
import { useAsync } from "@/hooks/use-async";
import { managerService } from "@/services";

/** Đơn chỉ kèm mã quốc gia nội bộ nên tra mã ISO theo danh mục; tải lỗi thì chỉ thiếu cờ. */
export function useCountryFlag() {
  const countries = useAsync(managerService.placeCountries, "place-countries");
  return function flag(countryId: string) {
    return <CountryFlag iso={countries.data?.find((c) => c.id === countryId)?.isoCode} />;
  };
}
