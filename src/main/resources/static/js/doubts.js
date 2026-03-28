let currentUser = null;

function showPageMessage(type, text) {
  const message = document.getElementById('doubt-message');
  message.className = `status-message ${type}`;
  message.textContent = text;
}

async function loadCurrentUser() {
  const res = await fetch('/api/auth/me');
  if (!res.ok) {
    throw new Error('Unable to load current user');
  }
  currentUser = await res.json();
}

function canCloseDoubt(doubt) {
  if (!currentUser) {
    return false;
  }
  return currentUser.isAdmin || (doubt.user && doubt.user.id === currentUser.id);
}

function createActionButton(text, className, onClick) {
  const button = document.createElement('button');
  button.type = 'button';
  button.className = className;
  button.textContent = text;
  button.addEventListener('click', onClick);
  return button;
}

function createInlineForm(placeholder, buttonText, onSubmit) {
  const wrapper = document.createElement('div');
  wrapper.className = 'inline-form';

  const textarea = document.createElement('textarea');
  textarea.placeholder = placeholder;
  textarea.rows = 3;

  const button = document.createElement('button');
  button.type = 'button';
  button.className = 'inline-action';
  button.textContent = buttonText;

  const feedback = document.createElement('div');
  feedback.className = 'inline-feedback';

  button.addEventListener('click', async () => {
    button.disabled = true;
    feedback.textContent = '';
    feedback.className = 'inline-feedback';

    try {
      await onSubmit(textarea.value, feedback);
      textarea.value = '';
    } finally {
      button.disabled = false;
    }
  });

  wrapper.appendChild(textarea);
  wrapper.appendChild(button);
  wrapper.appendChild(feedback);
  return wrapper;
}

function appendReplyBlock(parent, text, username, createdAt, legacy = false) {
  const threadItem = document.createElement('div');
  threadItem.className = `thread-item ${legacy ? 'thread-item-legacy' : ''}`;

  const bubble = document.createElement('div');
  bubble.className = 'thread-bubble';

  const reply = document.createElement('div');
  reply.className = 'doubt-reply';
  reply.innerHTML = `<strong>${legacy ? 'Reply' : 'Thread Reply'}:</strong> ${text}`;
  bubble.appendChild(reply);

  const replyMeta = document.createElement('div');
  replyMeta.className = 'doubt-meta';
  const when = createdAt ? new Date(createdAt).toLocaleString() : '';
  replyMeta.textContent = `Answered by ${username || 'Someone'}${when ? ` on ${when}` : ''}`;
  bubble.appendChild(replyMeta);

  threadItem.appendChild(bubble);
  parent.appendChild(threadItem);
}

function renderReplies(li, doubt) {
  const replies = doubt.replies || [];
  const thread = document.createElement('div');
  thread.className = 'thread-list';

  if (doubt.response && replies.length === 0) {
    appendReplyBlock(thread, doubt.response, doubt.respondedBy?.username, doubt.respondedAt, true);
  }

  replies.forEach(reply => {
    appendReplyBlock(thread, reply.replyText, reply.user?.username, reply.createdAt);
  });

  if (thread.childElementCount > 0) {
    li.appendChild(thread);
  }
}

function renderEmptyState() {
  const li = document.createElement('li');
  li.className = 'doubt-card empty-thread';

  const title = document.createElement('div');
  title.className = 'doubt-text';
  title.textContent = 'No doubts yet';
  li.appendChild(title);

  const message = document.createElement('div');
  message.className = 'doubt-meta';
  message.textContent = 'Start the first thread and let the community help out.';
  li.appendChild(message);

  return li;
}

function renderDoubt(doubt) {
  const li = document.createElement('li');
  li.className = 'doubt-card';

  const header = document.createElement('div');
  header.className = 'doubt-header';

  const title = document.createElement('div');
  title.className = 'doubt-text';
  title.textContent = doubt.doubtText;
  header.appendChild(title);

  const hasReplies = Boolean(doubt.response) || ((doubt.replies || []).length > 0);
  const status = document.createElement('div');
  status.className = `doubt-status ${doubt.closed ? 'closed' : hasReplies ? 'answered' : 'pending'}`;
  status.textContent = doubt.closed ? 'Closed' : hasReplies ? 'Active Thread' : 'Awaiting Replies';
  header.appendChild(status);

  li.appendChild(header);

  const meta = document.createElement('div');
  meta.className = 'doubt-meta';
  meta.textContent = `Asked by ${doubt.user?.username || 'Unknown'} on ${new Date(doubt.createdAt).toLocaleString()}`;
  li.appendChild(meta);

  renderReplies(li, doubt);

  if (doubt.closed) {
    const closeReason = document.createElement('div');
    closeReason.className = 'doubt-close-reason';
    closeReason.innerHTML = `<strong>Closed because:</strong> ${doubt.closeReason || 'No reason provided'}`;
    li.appendChild(closeReason);

    const closeMeta = document.createElement('div');
    closeMeta.className = 'doubt-meta';
    const closedBy = doubt.closedBy?.username || 'Unknown';
    const closedAt = doubt.closedAt ? new Date(doubt.closedAt).toLocaleString() : '';
    closeMeta.textContent = `Closed by ${closedBy}${closedAt ? ` on ${closedAt}` : ''}`;
    li.appendChild(closeMeta);
  }

  if (!doubt.closed) {
    const actions = document.createElement('div');
    actions.className = 'doubt-actions';

    const replyContainer = document.createElement('div');
    replyContainer.hidden = true;
    replyContainer.appendChild(createInlineForm(
      'Write your reply',
      'Submit Reply',
      async (value, feedback) => {
        const res = await fetch(`/api/doubts/${doubt.id}/respond`, {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ response: value })
        });
        const data = await res.json();
        if (!res.ok) {
          feedback.className = 'inline-feedback error';
          feedback.textContent = data.error || 'Could not submit reply.';
          return;
        }
        feedback.className = 'inline-feedback success';
        feedback.textContent = data.message;
        await refresh();
      }
    ));

    actions.appendChild(createActionButton('Reply to Thread', 'inline-action secondary-action', () => {
      replyContainer.hidden = !replyContainer.hidden;
    }));
    actions.appendChild(replyContainer);

    if (canCloseDoubt(doubt)) {
      const closeContainer = document.createElement('div');
      closeContainer.hidden = true;
      closeContainer.appendChild(createInlineForm(
        'Why are you closing this doubt?',
        'Close Thread',
        async (value, feedback) => {
          const res = await fetch(`/api/doubts/${doubt.id}/close`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ reason: value })
          });
          const data = await res.json();
          if (!res.ok) {
            feedback.className = 'inline-feedback error';
            feedback.textContent = data.error || 'Could not close doubt.';
            return;
          }
          feedback.className = 'inline-feedback success';
          feedback.textContent = data.message;
          await refresh();
        }
      ));

      actions.appendChild(createActionButton('Close Thread', 'inline-action close-action', () => {
        closeContainer.hidden = !closeContainer.hidden;
      }));
      actions.appendChild(closeContainer);
    }

    li.appendChild(actions);
  }

  return li;
}

async function refresh() {
  const res = await fetch('/api/doubts');
  const data = await res.json();
  const ul = document.getElementById('list');
  ul.innerHTML = '';
  if (data.length === 0) {
    ul.appendChild(renderEmptyState());
    return;
  }
  data.forEach(doubt => {
    ul.appendChild(renderDoubt(doubt));
  });
}

document.getElementById('post').addEventListener('click', async () => {
  const text = document.getElementById('doubt').value;
  const res = await fetch('/api/doubts', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ doubt: text })
  });
  const data = await res.json();

  if (res.ok) {
    document.getElementById('doubt').value = '';
    showPageMessage('success', data.message);
    refresh();
  } else {
    showPageMessage('error', data.error || 'Could not post doubt.');
  }
});

(async function init() {
  try {
    await loadCurrentUser();
    await refresh();
  } catch (error) {
    showPageMessage('error', 'Unable to load doubts right now.');
  }
})();
