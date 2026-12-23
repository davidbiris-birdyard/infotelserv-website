// Generates /sitemap.xml from the pages in this folder, so a new page is listed automatically.
// The 404 page and these generated files (sitemap.xml, robots.txt) are left out.
import type { APIRoute } from 'astro';

const pages = Object.keys(import.meta.glob('./**/*.{astro,md}'));

function toPath(file: string): string {
  const route = file.replace(/^\.\//, '').replace(/\.(astro|md)$/, '').replace(/(^|\/)index$/, '');
  return route ? `/${route}/` : '/';
}

export const GET: APIRoute = ({ site }) => {
  if (!site) throw new Error('Set `site` in astro.config.mjs to generate the sitemap');
  const urls = pages
    .filter((file) => !/(^|\/)404\.(astro|md)$/.test(file))
    .map(toPath)
    .sort()
    .map((path) => `  <url><loc>${new URL(path, site).href}</loc></url>`);

  const xml = `<?xml version="1.0" encoding="UTF-8"?>
<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">
${urls.join('\n')}
</urlset>
`;
  return new Response(xml, { headers: { 'Content-Type': 'application/xml; charset=utf-8' } });
};
