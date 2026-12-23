// All the content that changes: contacts, company details, projects and reviews.
// Text in [square brackets] is a placeholder waiting for the real details (docs/before-launch.md).
import type { ImageMetadata } from 'astro';
import ansamblu from '../assets/media/ansamblu.jpg';
import bloc from '../assets/media/bloc.jpg';
import casa from '../assets/media/casa.jpg';
import hala from '../assets/media/hala.jpg';
import hangar from '../assets/media/hangar.jpg';
import parcare from '../assets/media/parcare.jpg';

export interface Photo {
  image: ImageMetadata;
  alt: string;
  // CSS object-position: which part of the photo stays visible when it is cropped.
  position?: string;
  // Shows the "Poză demonstrativă" label. Remove it when the photo is of a real project.
  demo?: boolean;
}

export const company = {
  legalName: '[DENUMIRE JURIDICĂ]',
  cui: '[CUI]',
  tradeRegister: '[NR. REGISTRUL COMERȚULUI]',
  address: '[ADRESĂ, ORAȘ, JUDEȚ]',
  facebook: 'https://www.facebook.com',
  // "Te sunăm în ... ca să stabilim vizita."
  responseTime: '[TERMEN DE RĂSPUNS]',
};

export const contacts = [
  { name: 'Ihoș Dorel', role: 'Administrator', phone: '0745 191 933', tel: '+40745191933', email: 'ihosd@yahoo.com' },
  { name: 'Ihoș Iarina', role: 'Marketing', phone: '0744 216 598', tel: '+40744216598', email: 'iarinaihos@gmail.com' },
];

// The first three are for companies, the last three residential. The links in Services.astro
// ("Vezi lucrările pentru companii" / "rezidențiale") jump to the first slide of each group.
export const projects: { photo: Photo; name: string; details: string }[] = [
  { photo: { image: hala, alt: 'Hală cu uși de încărcare', position: 'center 75%', demo: true }, name: '[Nume proiect]', details: 'Hală, acces și uși industriale, [localitate], [an]' },
  { photo: { image: hangar, alt: 'Hangar cu porți culisante deschise și avioane', demo: true }, name: '[Nume proiect]', details: 'Hangar sau cort industrial, acces, [localitate], [an]' },
  { photo: { image: parcare, alt: 'Intrare în parcare subterană cu barieră', demo: true }, name: '[Nume proiect]', details: 'Parcare de companie, barieră și control acces, [localitate], [an]' },
  { photo: { image: ansamblu, alt: 'Case înșiruite cu uși de garaj', demo: true }, name: '[Nume proiect]', details: 'Ansamblu rezidențial, porți și bariere, [localitate], [an]' },
  { photo: { image: casa, alt: 'Casă modernă cu curte pavată', demo: true }, name: '[Nume proiect]', details: 'Casă individuală, poartă automată, [localitate], [an]' },
  { photo: { image: bloc, alt: 'Bloc de locuințe alb cu balcoane', demo: true }, name: '[Nume proiect]', details: 'Bloc de locuințe, uși de garaj și interfon, [localitate], [an]' },
];
export const firstCompanyProject = 0;
export const firstResidentialProject = 3;

export const reviews = [
  { quote: '[Recenzia unei companii, cu cuvintele ei]', client: '[Nume client]', details: 'Companie, [lucrarea], [localitate]' },
  { quote: '[Recenzia unui dezvoltator imobiliar, cu cuvintele lui]', client: '[Nume client]', details: 'Dezvoltator imobiliar, [lucrarea], [localitate]' },
  { quote: '[Recenzia unui proprietar de casă, cu cuvintele lui]', client: '[Nume client]', details: 'Casă individuală, [lucrarea], [localitate]' },
];

// The quote form's options. The values are the backend's enums (backend/.../quote/ServiceType.java
// and Timeline.java): keep both sides in step.
export const serviceOptions = [
  { value: 'AUTOMATIC_GATE', label: 'Poartă automată' },
  { value: 'GARAGE_DOOR', label: 'Ușă de garaj' },
  { value: 'BARRIER_PARKING', label: 'Parcare cu barieră' },
  { value: 'VIDEO_SURVEILLANCE', label: 'Supraveghere video' },
  { value: 'INTERCOM_ACCESS', label: 'Interfon și acces' },
  { value: 'NETWORK', label: 'Rețea' },
];
export const timelineOptions = [
  { value: 'ASAP', label: 'Cât mai repede' },
  { value: 'WITHIN_3_MONTHS', label: 'În următoarele 3 luni' },
  { value: 'LATER', label: 'Mai târziu' },
  { value: 'EXPLORING', label: 'Doar mă informez' },
];

// Structured data for search engines (schema.org), printed in the page head.
export const structuredData = {
  '@context': 'https://schema.org',
  '@type': 'HomeAndConstructionBusiness',
  name: 'Infotel Serv',
  slogan: 'Inteligență. Tehnologie. Servicii.',
  description: 'Proiectare, montaj și punere în funcțiune pentru porți automate, uși de garaj, bariere de parcare, interfoane, control acces, supraveghere video și rețele, în România.',
  areaServed: { '@type': 'Country', name: 'România' },
  makesOffer: [
    'Porți automate',
    'Uși de garaj și uși industriale',
    'Parcări cu barieră',
    'Supraveghere video',
    'Interfoane și control acces',
    'Rețele',
  ].map((name) => ({ '@type': 'Offer', itemOffered: { '@type': 'Service', name } })),
  telephone: contacts[0].tel,
  email: contacts[0].email,
  contactPoint: contacts.map((c) => ({ '@type': 'ContactPoint', name: c.name, contactType: c.role, telephone: c.tel, email: c.email })),
};
