async function loadPendingResources() {
  try {
    const res = await fetch('/api/admin/pending-resources');
    if (res.status === 403) {
      document.getElementById('pending-resources').innerHTML = '<p style="color: red;">Admin access required</p>';
      return;
    }
    
    if (!res.ok) {
      const errorText = await res.text();
      document.getElementById('pending-resources').innerHTML = `<p style="color: red;">Error loading resources: ${res.status} - ${errorText}</p>`;
      return;
    }
    
    const resources = await res.json();
    const container = document.getElementById('pending-resources');
    
    if (resources.length === 0) {
      container.innerHTML = '<p>No pending resources</p>';
      return;
    }
    
    container.innerHTML = '';
    resources.forEach(resource => {
      const div = document.createElement('div');
      div.style.cssText = 'border: 1px solid #ddd; padding: 15px; margin: 10px 0; border-radius: 8px;';
      div.innerHTML = `
        <h4>${resource.topic}</h4>
        <p><strong>Uploader:</strong> ${resource.uploader?.username || 'Unknown'}</p>
        <p><strong>Semester:</strong> ${resource.semester}</p>
        <p><strong>Subject:</strong> ${resource.subject}</p>
        <p><strong>File:</strong> ${resource.filename}</p>
        <p><strong>Uploaded:</strong> ${new Date(resource.createdAt).toLocaleString()}</p>
        <button onclick="approveResource(${resource.id})" style="background: #28a745; color: white; border: none; padding: 8px 16px; border-radius: 4px; cursor: pointer;">
          Approve
        </button>
        <a href="/api/resources/download/${resource.id}" style="margin-left: 10px; text-decoration: none;">
          <button style="background: #007bff; color: white; border: none; padding: 8px 16px; border-radius: 4px; cursor: pointer;">
            Download
          </button>
        </a>
      `;
      container.appendChild(div);
    });
  } catch (error) {
    console.error('Error loading resources:', error);
    document.getElementById('pending-resources').innerHTML = `<p style="color: red;">Error loading resources: ${error.message}</p>`;
  }
}

async function approveResource(resourceId) {
  try {
    const res = await fetch(`/api/admin/approve-resource/${resourceId}`, {
      method: 'POST'
    });
    const data = await res.json();
    
    if (res.ok) {
      alert('Resource approved successfully!');
      loadPendingResources(); // Reload the list
      if (typeof loadApprovedResources === 'function') {
        loadApprovedResources();
      }
    } else {
      alert('Error: ' + data.error);
    }
  } catch (error) {
    alert('Error approving resource');
  }
}

document.getElementById('make-admin-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const email = document.querySelector('input[name="email"]').value;
  
  try {
    const res = await fetch('/api/admin/make-admin', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json'
      },
      body: JSON.stringify({ email: email })
    });
    const data = await res.json();
    
    const msg = document.getElementById('admin-message');
    if (res.ok) {
      msg.innerHTML = '<div style="background: #d4edda; color: #155724; padding: 10px; border-radius: 4px;">User promoted to admin successfully!</div>';
    } else {
      msg.innerHTML = `<div style="background: #f8d7da; color: #721c24; padding: 10px; border-radius: 4px;">Error: ${data.error}, Admin Access required, try again and I will kill you, jk jk.</div>`;
    }
  } catch (error) {
    document.getElementById('admin-message').innerHTML = '<div style="background: #f8d7da; color: #721c24; padding: 10px; border-radius: 4px;">Error making user admin</div>';
  }
});

async function loadApprovedResources() {
  try {
    const res = await fetch('/api/resources/approved');
    const resources = await res.json();
    const container = document.getElementById('approved-resources');
    if (!Array.isArray(resources) || resources.length === 0) {
      container.innerHTML = '<p>No approved resources yet</p>';
      return;
    }
    container.innerHTML = '';
    resources.forEach(resource => {
      const div = document.createElement('div');
      div.style.cssText = 'border: 1px solid #ddd; padding: 15px; margin: 10px 0; border-radius: 8px;';
      div.innerHTML = `
        <h4>${resource.topic}</h4>
        <p><strong>Semester:</strong> ${resource.semester}</p>
        <p><strong>Subject:</strong> ${resource.subject}</p>
        <p><strong>File:</strong> ${resource.filename}</p>
        <a href="/api/resources/download/${resource.id}">
          <button style="background: #007bff; color: white; border: none; padding: 8px 16px; border-radius: 4px; cursor: pointer;">Download</button>
        </a>
      `;
      container.appendChild(div);
    });
  } catch (e) {
    document.getElementById('approved-resources').innerHTML = '<p style="color:red">Failed to load approved resources</p>';
  }
}

// Load resources on page load
loadPendingResources();
loadApprovedResources();
