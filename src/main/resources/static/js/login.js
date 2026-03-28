const message = document.getElementById('message');
const params = new URLSearchParams(window.location.search);
const panels = {
  login: document.getElementById('login-panel'),
  request: document.getElementById('reset-request-panel'),
  verify: document.getElementById('reset-verify-panel'),
  password: document.getElementById('reset-password-panel')
};

let resetEmail = '';
let resetCode = '';

function renderMessage(type, text) {
  if (!text) {
    message.textContent = '';
    message.className = 'status-message';
    return;
  }

  message.className = `status-message ${type}`;
  message.textContent = text;
}

function showPanel(name) {
  Object.entries(panels).forEach(([key, panel]) => {
    panel.hidden = key !== name;
  });
}

async function postJson(url, payload) {
  const res = await fetch(url, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload)
  });
  const data = await res.json();
  return { res, data };
}

function resetFlowToLogin(type, text) {
  resetEmail = '';
  resetCode = '';
  showPanel('login');
  renderMessage(type, text);
}

function setButtonLoading(button, loadingText) {
  button.dataset.originalText = button.textContent;
  button.disabled = true;
  button.textContent = loadingText;
}

function clearButtonLoading(button) {
  button.disabled = false;
  button.textContent = button.dataset.originalText || button.textContent;
}

const error = params.get('error');
const confirm = params.get('confirm');
const loggedOut = params.get('logout');

if (error) {
  renderMessage('error', error);
} else if (confirm === 'success') {
  renderMessage('success', 'Your email has been confirmed. You can log in now.');
} else if (confirm === 'expired') {
  renderMessage('error', 'Your confirmation link has expired. Please register again.');
} else if (confirm === 'invalid') {
  renderMessage('error', 'That confirmation link is invalid.');
} else if (loggedOut) {
  renderMessage('success', 'You have been logged out.');
}

document.getElementById('forgot-password-link').addEventListener('click', () => {
  showPanel('request');
  renderMessage('info', 'Enter your email address to receive an 8-digit reset code.');
});

document.getElementById('back-to-login-request').addEventListener('click', () => resetFlowToLogin('', ''));
document.getElementById('back-to-login-verify').addEventListener('click', () => resetFlowToLogin('', ''));
document.getElementById('back-to-login-password').addEventListener('click', () => resetFlowToLogin('', ''));

document.getElementById('send-reset-code').addEventListener('click', async () => {
  const button = document.getElementById('send-reset-code');
  const email = document.getElementById('reset-email').value.trim();
  resetEmail = email;
  renderMessage('info', 'Sending your reset code. This can take a few seconds.');
  setButtonLoading(button, 'Sending Code...');

  try {
    const { res, data } = await postJson('/api/auth/password-reset/request', { email });
    if (!res.ok) {
      renderMessage('error', data.error || 'Could not send reset code.');
      return;
    }

    showPanel('verify');
    renderMessage('success', data.message);
  } finally {
    clearButtonLoading(button);
  }
});

document.getElementById('verify-reset-code').addEventListener('click', async () => {
  const button = document.getElementById('verify-reset-code');
  const code = document.getElementById('reset-code').value.trim();
  resetCode = code;
  renderMessage('info', 'Checking your reset code...');
  setButtonLoading(button, 'Verifying...');

  try {
    const { res, data } = await postJson('/api/auth/password-reset/verify', { email: resetEmail, code });
    if (!res.ok) {
      resetFlowToLogin('error', data.error || 'Code invalid');
      return;
    }

    showPanel('password');
    renderMessage('success', data.message);
  } finally {
    clearButtonLoading(button);
  }
});

document.getElementById('update-password').addEventListener('click', async () => {
  const button = document.getElementById('update-password');
  const newPassword = document.getElementById('reset-new-password').value;
  renderMessage('info', 'Updating your password...');
  setButtonLoading(button, 'Updating...');

  try {
    const { res, data } = await postJson('/api/auth/password-reset/complete', {
      email: resetEmail,
      code: resetCode,
      newPassword
    });

    if (!res.ok) {
      if ((data.error || '').toLowerCase().includes('code invalid')) {
        resetFlowToLogin('error', 'Code invalid');
        return;
      }
      renderMessage('error', data.error || 'Could not reset password.');
      return;
    }

    document.getElementById('reset-email').value = '';
    document.getElementById('reset-code').value = '';
    document.getElementById('reset-new-password').value = '';
    resetFlowToLogin('success', data.message);
  } finally {
    clearButtonLoading(button);
  }
});
