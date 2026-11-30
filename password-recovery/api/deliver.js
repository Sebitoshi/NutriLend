import { createHash, timingSafeEqual } from 'node:crypto';
import nodemailer from 'nodemailer';

function digest(value) {
  return createHash('sha256').update(value).digest();
}

function authorized(request, secret) {
  const header = request.headers.authorization;
  return typeof header === 'string' && secret?.length >= 32
    && timingSafeEqual(digest(header), digest('Bearer ' + secret));
}

export default async function handler(request, response) {
  response.setHeader('Cache-Control', 'no-store');
  if (request.method !== 'POST') {
    response.setHeader('Allow', 'POST');
    return response.status(405).end();
  }
  if (!authorized(request, process.env.PASSWORD_RESET_RELAY_SECRET)) {
    return response.status(401).end();
  }
  if (!request.headers['content-type']?.startsWith('application/json')) {
    return response.status(415).end();
  }

  const { email, token } = request.body ?? {};
  if (typeof email !== 'string' || email.length > 254 || !/^[^\s<>,;@]+@[^\s<>,;@]+$/u.test(email)
      || typeof token !== 'string' || !/^[A-Za-z0-9_-]{43}$/.test(token)) {
    return response.status(400).end();
  }

  const port = Number(process.env.MAIL_PORT || 587);
  const user = process.env.MAIL_USERNAME;
  if (![465, 587].includes(port) || !user || !process.env.MAIL_PASSWORD || !process.env.MAIL_HOST) {
    return response.status(503).end();
  }

  try {
    if (!process.env.RECOVERY_PUBLIC_URL && !process.env.VERCEL_PROJECT_PRODUCTION_URL) {
      return response.status(503).end();
    }
    const address = new URL(process.env.RECOVERY_PUBLIC_URL || 'https://' + process.env.VERCEL_PROJECT_PRODUCTION_URL);
    if (address.protocol !== 'https:' || address.username || address.password) {
      return response.status(503).end();
    }
    address.hash = 'token=' + token;

    const mail = nodemailer.createTransport({
      host: process.env.MAIL_HOST,
      port,
      secure: port === 465,
      requireTLS: port === 587,
      auth: { user, pass: process.env.MAIL_PASSWORD },
      connectionTimeout: 6500,
      greetingTimeout: 6500,
      socketTimeout: 11000,
      disableFileAccess: true,
      disableUrlAccess: true,
    });

    await mail.sendMail({
      from: { name: 'NutriLens', address: user },
      to: { address: email, name: '' },
      envelope: { from: user, to: [email] },
      subject: 'Recupera tu contraseña de NutriLens',
      text: [
        'Abre este enlace para crear una contraseña nueva.',
        address.href,
        'El enlace vence en 15 minutos y se puede usar una sola vez.',
        'Si no solicitaste este cambio, ignora este correo.',
      ].join('\n\n'),
    });
    return response.status(204).end();
  } catch (error) {
    console.warn('Falló el envío del correo de recuperación', error.name);
    return response.status(503).end();
  }
}
