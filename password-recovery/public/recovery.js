const requestForm = document.querySelector('#request-form');
const resetForm = document.querySelector('#reset-form');
const title = document.querySelector('#title');
const intro = document.querySelector('#intro');
const status = document.querySelector('#status');
const newLink = document.querySelector('#new-link');
const password = document.querySelector('#password');
const confirmation = document.querySelector('#confirmation');

const fragment = new URLSearchParams(location.hash.slice(1));
let token = fragment.get('token');
if (location.hash) {
  history.replaceState(null, '', location.pathname);
}

function message(text, error = false) {
  status.textContent = text;
  status.toggleAttribute('data-error', error);
  status.hidden = !text;
}

function showRequest() {
  token = null;
  resetForm.hidden = true;
  resetForm.reset();
  requestForm.hidden = false;
  title.textContent = 'Recupera tu contraseña';
  intro.textContent = 'Ingresa el correo de tu cuenta y te enviaremos un enlace de recuperación.';
  message('');
}

async function submit(form, body) {
  const button = form.querySelector('[type="submit"]');
  const originalText = button.textContent;
  button.disabled = true;
  button.textContent = 'Procesando…';
  message('');
  try {
    const response = await fetch('/api/recovery', {
      method: 'POST',
      headers: { 'content-type': 'application/json' },
      body: JSON.stringify(body),
      cache: 'no-store',
    });
    return response.status;
  } catch {
    return 503;
  } finally {
    button.textContent = originalText;
    button.disabled = false;
  }
}

if (token && /^[A-Za-z0-9_-]{43}$/.test(token)) {
  title.textContent = 'Crea una contraseña nueva';
  intro.textContent = 'Elige una contraseña para volver a iniciar sesión en NutriLens.';
  requestForm.hidden = true;
  resetForm.hidden = false;
} else if (token) {
  showRequest();
  message('El enlace no es válido. Solicita uno nuevo.', true);
}

requestForm.addEventListener('submit', async (event) => {
  event.preventDefault();
  const email = String(new FormData(requestForm).get('email')).trim();
  const result = await submit(requestForm, { action: 'request', email });
  if (result === 202) {
    requestForm.reset();
    message('Si el correo está asociado a una cuenta, recibirás un enlace en unos minutos.');
  } else {
    message('No pudimos procesar la solicitud. Inténtalo en unos minutos.', true);
  }
});

newLink.addEventListener('click', () => {
  showRequest();
  document.querySelector('#email').focus();
});

resetForm.addEventListener('submit', async (event) => {
  event.preventDefault();
  if (!token) return;
  if (password.value !== confirmation.value) {
    message('Las contraseñas deben coincidir.', true);
    confirmation.focus();
    return;
  }
  if (new TextEncoder().encode(password.value).length > 72) {
    message('La contraseña supera el límite de 72 bytes. Usa una más corta.', true);
    password.focus();
    return;
  }

  newLink.disabled = true;
  try {
    const result = await submit(resetForm, { action: 'reset', token, password: password.value });
    if (result === 204) {
      token = null;
      resetForm.reset();
      resetForm.hidden = true;
      title.textContent = 'Contraseña actualizada';
      intro.textContent = 'Ya puedes volver a NutriLens e iniciar sesión con tu nueva contraseña.';
    } else if (result === 400) {
      message('El enlace no es válido o ya venció. Solicita uno nuevo.', true);
    } else {
      message('No pudimos cambiar la contraseña. Inténtalo en unos minutos.', true);
    }
  } finally {
    newLink.disabled = false;
  }
});
