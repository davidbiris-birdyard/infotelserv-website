// Generates /robots.txt: every page may be indexed, and crawlers are pointed at the sitemap.
// The /api/ endpoint has nothing to index.
import type { APIRoute } from 'astro';

export const GET: APIRoute = ({ site }) => {
  if (!site) throw new Error('Set `site` in astro.config.mjs to generate robots.txt');
  const body = `User-agent: *
Disallow: /api/

Sitemap: ${new URL('/sitemap.xml', site).href}
`;
  return new Response(body, { headers: { 'Content-Type': 'text/plain; charset=utf-8' } });
};
