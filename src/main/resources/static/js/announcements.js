function showAnnouncementMessage(type, text) {
  const message = document.getElementById('announcement-message');
  message.className = `status-message ${type}`;
  message.textContent = text;
}

async function refreshA() {
  const res = await fetch('/api/announcements?limit=20');
  const data = await res.json();
  const ul = document.getElementById('list');
  ul.innerHTML = '';
  data.forEach(a => {
    const li = document.createElement('li');
    li.textContent = a.announcementText;
    ul.appendChild(li);
  });
}

async function loadAnnouncementComposerState() {
  const compose = document.getElementById('announcement-compose');

  try {
    const res = await fetch('/api/auth/me');
    if (!res.ok) {
      compose.hidden = true;
      showAnnouncementMessage('error', 'Unable to verify your account permissions right now.');
      return;
    }

    const user = await res.json();
    if (user.isAdmin) {
      compose.hidden = false;
      showAnnouncementMessage('info', 'You are signed in as an admin and can post announcements.');
    } else {
      compose.hidden = true;
      showAnnouncementMessage('info', 'Only admin users can post announcements.');
    }
  } catch (error) {
    compose.hidden = true;
    showAnnouncementMessage('error', 'Unable to verify your account permissions right now.');
  }
}

document.getElementById('post').addEventListener('click', async () => {
  const text = document.getElementById('announcement').value;
  const res = await fetch('/api/announcements', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ announcement: text })
  });

  if (res.ok) {
    document.getElementById('announcement').value = '';
    showAnnouncementMessage('success', 'Announcement posted successfully.');
    refreshA();
  } else {
    const data = await res.json();
    showAnnouncementMessage('error', data.error || 'Unable to post announcement.');
  }
});

loadAnnouncementComposerState();
refreshA();
