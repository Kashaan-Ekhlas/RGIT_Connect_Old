const subjects = {
  "Sem I": ["AM-1", "Applied Physics I", "Applied Chemistry I", "C", "EM"],
  "Sem II": ["DSA", "AM-II", "EG", "Python", "Applied Physics II", "Applied Chemistry II"],
  "Sem III": ["EM III", "DSGT", "FSJP", "COA", "AOA", "ED"],
};

const semSelect = document.querySelector('select[name="semester"]');
const subjSelect = document.querySelector('select[name="subject"]');

function populateSubjects() {
  const list = subjects[semSelect.value] || [];
  subjSelect.innerHTML = '';
  list.forEach(s => {
    const opt = document.createElement('option');
    opt.textContent = s; opt.value = s; subjSelect.appendChild(opt);
  });
}

semSelect.addEventListener('change', populateSubjects);
populateSubjects();

document.getElementById('shareForm').addEventListener('submit', async (e) => {
  e.preventDefault();
  const form = e.target;
  const fd = new FormData();
  fd.append('file', form.file.files[0]);
  fd.append('topic', form.topic.value);
  fd.append('semester', form.semester.value);
  fd.append('subject', form.subject.value);
  const res = await fetch('/api/resources/upload', { method: 'POST', body: fd });
  const data = await res.json();
  document.getElementById('message').textContent = res.ok ? data.message : (data.error || 'Upload failed');
});