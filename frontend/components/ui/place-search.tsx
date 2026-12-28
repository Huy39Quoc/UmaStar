"use client";

import { useState } from "react";
import { Search } from "lucide-react";
import { useAsync, useDebounce } from "@/hooks";
import type { PlaceSearchProps } from "@/interfaces/trip";
import { searchPlaces } from "@/lib/geoapify";

export function PlaceSearch({ label, onPick }: PlaceSearchProps) {
  const [text, setText] = useState("");
  // Chờ gõ xong mới tìm để đỡ tốn lượt gọi.
  const query = useDebounce(text.trim(), 500);
  const { data, loading } = useAsync(async () => (query.length >= 3 ? searchPlaces(query) : []), query);
  const results = text.trim().length >= 3 ? (data ?? []) : [];
  const empty = query.length >= 3 && query === text.trim() && !loading && data?.length === 0;

  return (
    <div className="rounded-xl border bg-uma-white">
      <label className="flex h-11 items-center gap-2 px-3">
        <Search className="h-4 w-4 shrink-0 text-muted-foreground" aria-hidden="true" />
        <input
          type="search"
          aria-label={label}
          placeholder={`${label}...`}
          value={text}
          onChange={(e) => setText(e.target.value)}
          // Nằm trong biểu mẫu thì Enter không được gửi biểu mẫu đi.
          onKeyDown={(e) => e.key === "Enter" && e.preventDefault()}
          className="min-w-0 flex-1 bg-transparent text-sm outline-none"
        />
      </label>
      {empty && <p className="border-t px-3 py-2.5 text-xs text-muted-foreground">Không tìm thấy địa điểm.</p>}
      {results.length > 0 && (
        <ul className="max-h-56 overflow-y-auto border-t text-xs">
          {results.map((place) => (
            <li key={`${place.latitude},${place.longitude}`}>
              <button
                type="button"
                className="w-full px-3 py-2.5 text-left hover:bg-muted"
                onClick={() => {
                  setText("");
                  onPick(place);
                }}
              >
                {place.name}
              </button>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
