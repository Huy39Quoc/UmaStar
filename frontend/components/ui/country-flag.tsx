import "flag-icons/css/flag-icons.min.css";
import type { CountryFlagProps } from "@/interfaces/location";

/** Cờ tra theo mã ISO. Tên nước hoặc thành phố luôn đi kèm bên cạnh nên cờ chỉ để nhìn. */
export function CountryFlag({ iso }: CountryFlagProps) {
  if (!iso) return null;
  return <span aria-hidden="true" className={`fi fi-${iso.toLowerCase()} mr-1.5 rounded-[2px] border border-border-subtle align-[-2px] !w-5 !leading-[14px]`} />;
}
