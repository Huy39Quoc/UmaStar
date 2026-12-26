/**
 * Cho một khối trôi theo vùng cuộn `<main>`: đi sau một nhịp rồi lướt vào vị trí (độ mượt do CSS transition).
 * Khối chỉ trôi trong phạm vi khung cha và chỉ khi có hai cột (từ `xl`). Gắn làm `ref`.
 */
export function floatFollow(element: HTMLElement | null) {
  const scroller = element?.closest("main");
  const track = element?.parentElement;
  if (!element || !scroller || !track) return;

  const update = () => {
    const gap = 16;
    const passed = scroller.getBoundingClientRect().top + gap - track.getBoundingClientRect().top;
    const room = track.offsetHeight - element.offsetHeight;
    const y = window.matchMedia("(min-width: 1280px)").matches ? Math.max(0, Math.min(passed, room)) : 0;
    element.style.transform = `translate3d(0, ${y}px, 0)`;
  };
  const observer = new ResizeObserver(update);
  observer.observe(track);
  scroller.addEventListener("scroll", update, { passive: true });
  return () => {
    observer.disconnect();
    scroller.removeEventListener("scroll", update);
  };
}
