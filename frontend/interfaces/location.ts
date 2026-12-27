import type { CityRecord, CountryRecord } from "@/types/manager";

export interface CountryDialogProps {
  /** `null` là thêm mới. */
  country: CountryRecord | null;
  onClose: () => void;
  onSaved: () => void;
}

export interface CityDialogProps {
  /** `null` là thêm mới. */
  city: CityRecord | null;
  countries: CountryRecord[];
  onClose: () => void;
  onSaved: () => void;
}

export interface CountryFlagProps {
  iso?: string;
}
