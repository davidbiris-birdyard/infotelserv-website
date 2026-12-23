// Slideshows: native horizontal scrollers with previous/next buttons and a "1 din 6" counter.
// A [data-go] button moves the track it names; a [data-slide] link jumps to one of the projects.
import { scrollBehavior } from './motion';

const GAP = 24; // px between slides, as in the track's inline style
const positions = new Map<HTMLElement, number>();

const step = (track: HTMLElement): number => (track.children[0] as HTMLElement).offsetWidth + GAP;

function go(track: HTMLElement, index: number): void {
  const count = track.children.length;
  track.scrollTo({ left: ((index + count) % count) * step(track), behavior: scrollBehavior() });
}

document.querySelectorAll<HTMLElement>('.track').forEach((track) => {
  positions.set(track, 0);
  const counter = document.querySelector<HTMLElement>(`[data-position="${track.id}"]`);
  track.addEventListener('scroll', () => {
    const count = track.children.length;
    const atEnd = track.scrollLeft >= track.scrollWidth - track.clientWidth - 4;
    const index = atEnd ? count - 1 : Math.round(track.scrollLeft / step(track));
    if (index !== positions.get(track)) {
      positions.set(track, index);
      if (counter) counter.textContent = `${index + 1} din ${count}`;
    }
  });
});

document.querySelectorAll<HTMLElement>('[data-go]').forEach((button) => {
  const track = document.getElementById(button.dataset.go ?? '');
  if (!track) return;
  button.addEventListener('click', () => go(track, (positions.get(track) ?? 0) + Number(button.dataset.by)));
});

const projects = document.getElementById('w-track');
document.querySelectorAll<HTMLElement>('[data-slide]').forEach((link) => {
  link.addEventListener('click', () => { if (projects) go(projects, Number(link.dataset.slide)); });
});
