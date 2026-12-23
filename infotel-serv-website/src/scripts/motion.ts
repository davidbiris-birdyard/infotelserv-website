// The visitor's "reduce motion" system setting.
export const calm = window.matchMedia('(prefers-reduced-motion: reduce)');

export const scrollBehavior = (): ScrollBehavior => (calm.matches ? 'auto' : 'smooth');
