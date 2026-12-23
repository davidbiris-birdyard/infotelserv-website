// The background video's pause/play button (WCAG 2.2.2). The video doesn't play for visitors who
// prefer reduced motion, unless they start it themselves.
import { calm } from './motion';

const video = document.querySelector<HTMLVideoElement>('#bgv');
const button = document.querySelector<HTMLButtonElement>('#vbtn');

if (video && button) {
  const showPlaying = (playing: boolean): void => {
    document.getElementById('ipause')?.toggleAttribute('hidden', !playing);
    document.getElementById('iplay')?.toggleAttribute('hidden', playing);
    button.setAttribute('aria-label', playing ? 'Oprește videoul' : 'Pornește videoul');
  };
  const run = (play: boolean): void => {
    if (play) video.play().catch(() => showPlaying(false));
    else {
      video.pause();
      // Pausing before autoplay has started fires no event, so the button is updated here too.
      showPlaying(false);
    }
  };

  video.muted = true;
  video.addEventListener('play', () => showPlaying(true));
  video.addEventListener('pause', () => showPlaying(false));
  button.addEventListener('click', () => run(video.paused));
  run(!calm.matches);
  calm.addEventListener('change', () => run(!calm.matches));
}
