import { UmaBrandMark } from "@/components/landing/uma-brand-mark";
import { StoredPhoto } from "@/components/ui/stored-photo";
import type { HorsePortraitProps } from "@/interfaces/customer";
import { cn } from "@/lib/utils";

/** Chân dung ngựa trong khung vòm. Chưa có ảnh thì hiện nét vẽ của logo. */
export function HorsePortrait({ name, photo, className }: HorsePortraitProps) {
  const frame = cn("my-arch block aspect-[4/5] overflow-hidden bg-uma-midnight", className);
  if (photo) return <StoredPhoto url={photo} label={`Xem ảnh ${name}`} className={cn(frame, "bg-cover bg-[position:50%_20%]")} />;
  return (
    <div className={cn(frame, "grid place-items-center")}>
      <UmaBrandMark className="w-2/5 fill-none stroke-uma-champagne stroke-[.7]" />
    </div>
  );
}
