// Sends the quote form to the backend (POST /api/quote) and turns its responses into plain
// Romanian messages. The site and the API share one origin: the reverse proxy forwards /api in
// production, and the Astro dev server does the same locally (astro.config.mjs).
import { contacts } from '../data/contacts';
import { scrollBehavior } from './motion';

type TurnstileOptions = {
  sitekey: string;
  theme: 'light';
  language: 'ro';
  size: 'normal' | 'compact';
  appearance: 'interaction-only';
  'before-interactive-callback': () => void;
  'after-interactive-callback': () => void;
  'error-callback': () => boolean;
};

declare global {
  interface Window {
    turnstile?: {
      render(container: HTMLElement, options: TurnstileOptions): string;
      reset(widgetId?: string): void;
      getResponse(widgetId?: string): string | undefined;
    };
  }
}

// The standard widget is a fixed 300 px wide; on narrower forms (most phones) it would be cut off.
const NORMAL_WIDGET_WIDTH = 300;
// How long a submission waits for the invisible spam check to finish in the background.
const TOKEN_TIMEOUT_MS = 10_000;

const API_URL = '/api/quote';
const CALL_US = `sună-ne la ${contacts[0].phone}`;

// Shown for the backend's field errors; the backend's own wording is meant for developers.
const FIELD_MESSAGES: Record<string, string> = {
  services: 'Alege din nou de ce ai nevoie.',
  name: 'Scrie numele tău (cel mult 255 de caractere).',
  phone: 'Scrie un număr de telefon valid, de exemplu 0745 123 456.',
  email: 'Scrie o adresă de email validă, de exemplu nume@firma.ro.',
  city: 'Scrie localitatea lucrării (cel mult 255 de caractere).',
  company: 'Numele firmei poate avea cel mult 255 de caractere.',
  timeline: 'Alege când vrei să înceapă lucrarea.',
  message: 'Descrierea proiectului poate avea cel mult 5.000 de caractere.',
  consent: 'Avem nevoie de acordul tău ca să îți putem răspunde.',
};

const MESSAGES = {
  completeCheck: 'Completează verificarea anti-spam de deasupra butonului, apoi trimite din nou.',
  verificationFailed: 'Verificarea anti-spam nu a reușit. Trimite din nou cererea.',
  tooLarge: 'Descrierea proiectului este prea lungă. Scurteaz-o și trimite din nou.',
  unavailable: `Verificarea anti-spam nu este disponibilă acum. Încearcă din nou peste câteva minute sau ${CALL_US}.`,
  failed: `Ceva nu a mers și cererea nu a fost trimisă. Încearcă din nou sau ${CALL_US}.`,
  invalid: 'Verifică datele din formular și trimite din nou.',
};

type ProblemDetail = { errors?: { field: string; message: string }[] };

const form = document.querySelector<HTMLFormElement>('#oform');
const done = document.querySelector<HTMLElement>('#done');
const button = form?.querySelector<HTMLButtonElement>('button[type="submit"]');
const errorBox = form?.querySelector<HTMLElement>('[data-form-error]');
const widget = form?.querySelector<HTMLElement>('.cf-turnstile');

function tooManyRequests(retryAfter: string | null): string {
  const minutes = Math.ceil(Number(retryAfter) / 60);
  const wait = !Number.isFinite(minutes) || minutes <= 0 ? 'câteva minute'
    : minutes === 1 ? 'un minut'
    : `${minutes}${minutes >= 20 ? ' de' : ''} minute`;
  return `Ai trimis mai multe cereri într-un timp scurt. Încearcă din nou peste ${wait} sau ${CALL_US}.`;
}

function showError(lines: string[]): void {
  if (!errorBox) return;
  errorBox.replaceChildren(...lines.map((line) => {
    const span = document.createElement('span');
    span.style.display = 'block';
    span.textContent = line;
    return span;
  }));
  errorBox.hidden = false;
}

function clearErrors(): void {
  if (errorBox) {
    errorBox.hidden = true;
    errorBox.replaceChildren();
  }
  form?.querySelectorAll('[aria-invalid]').forEach((el) => el.removeAttribute('aria-invalid'));
}

function renderTurnstile(): void {
  if (!widget || !form || widget.dataset.widgetId || !window.turnstile || !widget.dataset.sitekey) return;
  widget.dataset.widgetId = window.turnstile.render(widget, {
    sitekey: widget.dataset.sitekey,
    theme: 'light',
    language: 'ro',
    size: form.clientWidth >= NORMAL_WIDGET_WIDTH ? 'normal' : 'compact',
    // Invisible for nearly everyone; global.css gives it room only while it needs a click.
    appearance: 'interaction-only',
    'before-interactive-callback': () => widget.toggleAttribute('data-interactive', true),
    'after-interactive-callback': () => widget.toggleAttribute('data-interactive', false),
    // Handled: the submission reports it if there is still no token by then.
    'error-callback': () => true,
  });
}

function whenTurnstileLoads(callback: () => void): void {
  // The Turnstile script loads asynchronously; wait up to 15 s for it.
  let attempts = 0;
  const timer = window.setInterval(() => {
    if (window.turnstile || ++attempts > 150) {
      window.clearInterval(timer);
      if (window.turnstile) callback();
    }
  }, 100);
}

function token(): string {
  return (widget?.dataset.widgetId && window.turnstile?.getResponse(widget.dataset.widgetId)) || '';
}

const needsClick = (): boolean => widget?.hasAttribute('data-interactive') ?? false;

// The check runs out of sight, so a quick visitor can press the button before it finishes.
async function waitForToken(): Promise<string> {
  const deadline = Date.now() + TOKEN_TIMEOUT_MS;
  while (!token() && !needsClick() && Date.now() < deadline) {
    await new Promise((resolve) => window.setTimeout(resolve, 100));
  }
  return token();
}

function resetTurnstile(): void {
  // Tokens are single-use, so every attempt needs a fresh one.
  if (widget?.dataset.widgetId) window.turnstile?.reset(widget.dataset.widgetId);
}

async function messagesFor(response: Response, sentForm: HTMLFormElement): Promise<string[]> {
  switch (response.status) {
    case 400: {
      const problem: ProblemDetail = await response.json().catch(() => ({}));
      // "services[]" is an error about one entry of the services list.
      const fields = [...new Set((problem.errors ?? []).map((e) => e.field.replace(/\[.*$/, '')))];
      if (fields.length === 0) return [MESSAGES.verificationFailed];
      for (const field of fields) {
        const input = sentForm.elements.namedItem(field);
        if (input instanceof Element) input.setAttribute('aria-invalid', 'true');
      }
      return [...new Set(fields.map((field) => FIELD_MESSAGES[field] ?? MESSAGES.invalid))];
    }
    case 413:
      return [MESSAGES.tooLarge];
    case 429:
      return [tooManyRequests(response.headers.get('Retry-After'))];
    case 503:
      return [MESSAGES.unavailable];
    default:
      return [MESSAGES.failed];
  }
}

function showDone(sentForm: HTMLFormElement): void {
  sentForm.reset();
  sentForm.hidden = true;
  if (!done) return;
  done.hidden = false;
  // The form is gone: move focus to the confirmation so it is announced (WCAG 4.1.3).
  done.focus({ preventScroll: true });
  document.getElementById('oferta')?.scrollIntoView({ behavior: scrollBehavior() });
}

async function submit(sentForm: HTMLFormElement, submitButton: HTMLButtonElement): Promise<void> {
  clearErrors();
  const data = new FormData(sentForm);
  const value = (name: string): string => String(data.get(name) ?? '').trim();

  const label = submitButton.textContent;
  submitButton.disabled = true;
  submitButton.textContent = 'Se trimite…';
  sentForm.setAttribute('aria-busy', 'true');
  let attempted = false;
  try {
    const turnstileToken = await waitForToken();
    if (!turnstileToken) {
      showError([needsClick() ? MESSAGES.completeCheck : MESSAGES.unavailable]);
      return;
    }

    attempted = true;
    const response = await fetch(API_URL, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Accept: 'application/json' },
      body: JSON.stringify({
        services: data.getAll('services'),
        name: value('name'),
        phone: value('phone'),
        email: value('email'),
        city: value('city'),
        company: value('company') || null,
        timeline: value('timeline'),
        message: value('message') || null,
        consent: data.has('consent'),
        turnstileToken,
        website: value('website') || null,
      }),
    });

    if (response.status === 202) showDone(sentForm);
    else showError(await messagesFor(response, sentForm));
  } catch {
    // Network failure: the request never reached the backend.
    showError([MESSAGES.failed]);
  } finally {
    if (attempted) resetTurnstile();
    submitButton.disabled = false;
    submitButton.textContent = label;
    sentForm.removeAttribute('aria-busy');
  }
}

if (form && button) {
  whenTurnstileLoads(renderTurnstile);
  form.addEventListener('submit', (e) => {
    e.preventDefault();
    if (!button.disabled) void submit(form, button);
  });
  document.getElementById('again')?.addEventListener('click', () => {
    if (done) done.hidden = true;
    form.hidden = false;
    document.getElementById('need-0')?.focus();
  });
}
