document.getElementById('registerForm').addEventListener('submit', async (e) => {
  e.preventDefault();
  const form = e.target;
  const msg = document.getElementById('message');
  const submitButton = form.querySelector('button[type="submit"]');
  const payload = {
    username: form.username.value,
    email: form.email.value,
    password: form.password.value
  };

  msg.className = 'status-message';
  msg.textContent = '';
  submitButton.disabled = true;
  submitButton.textContent = 'Sending confirmation email...';

  try {
    const res = await fetch('/api/auth/register', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload)
    });

    const contentType = res.headers.get('content-type') || '';
    const data = contentType.includes('application/json')
      ? await res.json()
      : { error: await res.text() };

    if (res.ok) {
      msg.className = 'status-message success';
      msg.textContent = `${data.message} Check your inbox and spam folder for the confirmation link.`;
      form.reset();
    } else {
      msg.className = 'status-message error';
      msg.textContent = data.error || `Registration failed with status ${res.status}.`;
    }
  } catch (error) {
    msg.className = 'status-message error';
    msg.textContent = 'Registration failed because the server could not be reached. Please try again.';
  } finally {
    submitButton.disabled = false;
    submitButton.textContent = 'Register';
  }
});
