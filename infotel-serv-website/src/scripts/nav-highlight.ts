// Marks the menu link of the section in the middle of the screen.
const links = [...document.querySelectorAll<HTMLAnchorElement>('.nl[href^="#"]')];

const observer = new IntersectionObserver((entries) => {
  for (const entry of entries) {
    const link = links.find((a) => a.hash === `#${entry.target.id}`);
    if (entry.isIntersecting) link?.setAttribute('aria-current', 'true');
    else link?.removeAttribute('aria-current');
  }
}, { rootMargin: '-45% 0px -50% 0px' });

for (const link of links) {
  const section = document.querySelector(link.hash);
  if (section) observer.observe(section);
}
